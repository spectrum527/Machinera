package com.machinera.mhera.migration;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.*;

/** The caller holds Minecraft's session lock from before inspection through publication. */
final class WorldTransaction {
    static final String PENDING = ".mhera-migration-incomplete";
    private static final Path LEVEL = Path.of("level.dat");
    private final Path world;
    private final Path audit;
    private final Path backup;
    private final Path stage;
    private final Publisher publish;

    @FunctionalInterface
    interface Publisher {
        void replace(Path source, Path target) throws IOException;
    }

    private final Map<Path, String> originals = new LinkedHashMap<>();
    private final Map<Path, String> changes = new LinkedHashMap<>();

    interface Converter {
        void convert(WorldTransaction files) throws IOException;
    }

    static void checkPending(Path world) throws IOException {
        if (!Files.notExists(world.resolve(PENDING), NOFOLLOW_LINKS))
            throw new IOException(
                    "Incomplete Machinera migration. Restore the entire backup listed in "
                            + world.resolve(PENDING));
    }

    WorldTransaction(Path world) throws IOException {
        this(world, (source, target) -> Files.move(source, target, ATOMIC_MOVE, REPLACE_EXISTING));
    }

    WorldTransaction(Path world, Publisher publish) throws IOException {
        this.publish = publish;
        this.world = world.toAbsolutePath().normalize();
        if (!Files.isDirectory(this.world, NOFOLLOW_LINKS) || this.world.getParent() == null)
            throw new IOException("Invalid world path " + world);
        checkPending(this.world);
        Path parent = this.world.resolveSibling("mhera-backups");
        if (Files.exists(parent, NOFOLLOW_LINKS) && Files.isSameFile(parent, this.world))
            throw new IOException("World overlaps backup directory");
        if (Files.notExists(parent, NOFOLLOW_LINKS)) Files.createDirectory(parent);
        if (!Files.isDirectory(parent, NOFOLLOW_LINKS))
            throw new IOException("Invalid backup path " + parent);
        String name = this.world.getFileName().toString().replaceAll("[^\\p{L}\\p{N}._-]", "_");
        String prefix =
                name.substring(0, Math.min(40, name.length()))
                        + "-"
                        + Instant.now().toString().replace(':', '-')
                        + "-";
        audit = Files.createTempDirectory(parent, prefix);
        backup = audit.resolve("world");
        stage = Files.createDirectory(audit.resolve("stage.incomplete"));
    }

    Path audit() {
        return audit;
    }

    Set<Path> paths() {
        return Collections.unmodifiableSet(originals.keySet());
    }

    Path source(Path key) {
        if (!originals.containsKey(key))
            throw new IllegalArgumentException("Unknown source " + key);
        return backup.resolve(key);
    }

    static String hash(Path path) throws IOException {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            try (var in =
                    new DigestInputStream(Files.newInputStream(path, NOFOLLOW_LINKS), digest)) {
                in.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static void sync(Path file) throws IOException {
        try (var channel = FileChannel.open(file, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }

    private static void verify(Path file, String expected) throws IOException {
        if (!hash(file).equals(expected)) throw new IOException("Checksum mismatch: " + file);
    }

    private void inventory(boolean copy) throws IOException {
        var seen = new HashSet<Path>();
        Path lock = world.resolve("session.lock");
        Object lockKey =
                Files.isRegularFile(lock, NOFOLLOW_LINKS)
                        ? Files.readAttributes(lock, BasicFileAttributes.class, NOFOLLOW_LINKS)
                                .fileKey()
                        : null;
        Path partial = audit.resolve("world.incomplete");
        Files.walkFileTree(
                world,
                new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
                            throws IOException {
                        if (copy) Files.createDirectory(partial.resolve(world.relativize(dir)));
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                            throws IOException {
                        if (!attrs.isRegularFile())
                            throw new IOException("Unsafe world entry " + file);
                        Path key = world.relativize(file);
                        // Even opening another descriptor for session.lock can drop the JVM's POSIX
                        // lock.
                        if (key.equals(Path.of("session.lock"))) return FileVisitResult.CONTINUE;
                        if (lockKey != null && lockKey.equals(attrs.fileKey()))
                            throw new IOException("Alias of session.lock: " + key);
                        seen.add(key);
                        if (copy) {
                            Path saved = partial.resolve(key);
                            Files.copy(file, saved, NOFOLLOW_LINKS);
                            sync(saved);
                            originals.put(key, hash(saved));
                        }
                        verify(file, originals.get(key));
                        return FileVisitResult.CONTINUE;
                    }
                });
        if (!seen.equals(originals.keySet()) || !seen.contains(LEVEL))
            throw new IOException("World changed during migration: " + world);
    }

    void stage(Path key, byte[] bytes) throws IOException {
        Path target = output(key);
        Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        try {
            String expected =
                    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            ready(key, expected);
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    Path output(Path key) throws IOException {
        source(key);
        Path file = stage.resolve(key);
        Files.createDirectories(file.getParent());
        return file;
    }

    void ready(Path key, String expected) throws IOException {
        Path file = output(key);
        sync(file);
        verify(file, expected);
        if (changes.putIfAbsent(key, expected) != null)
            throw new IOException("Duplicate rewrite " + key);
    }

    void run(Converter converter) throws IOException {
        inventory(true);
        StringBuilder manifest = new StringBuilder();
        originals.forEach(
                (file, sha) -> manifest.append(sha).append("  ").append(file).append('\n'));
        Files.writeString(
                audit.resolve("SHA256SUMS"),
                manifest,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.SYNC);
        Files.move(audit.resolve("world.incomplete"), backup, ATOMIC_MOVE);
        converter.convert(this);
        if (!changes.containsKey(LEVEL))
            throw new IOException("Migration did not update level.dat");
        inventory(false);
        for (var entry : originals.entrySet()) verify(source(entry.getKey()), entry.getValue());
        for (var entry : changes.entrySet())
            verify(stage.resolve(entry.getKey()), entry.getValue());

        // Keep the original directory and live lock. Publish level.dat last, after every other
        // file.
        var order = new ArrayList<>(changes.keySet());
        order.remove(LEVEL);
        order.add(LEVEL);
        Path pending = world.resolve(PENDING);
        Files.writeString(
                pending, backup.toString(), StandardOpenOption.CREATE_NEW, StandardOpenOption.SYNC);
        var installed = new ArrayDeque<Path>();
        try {
            for (Path key : order) {
                publish.replace(stage.resolve(key), world.resolve(key));
                installed.push(key);
                verify(world.resolve(key), changes.get(key));
            }
            Files.delete(pending);
        } catch (IOException | RuntimeException failure) {
            try {
                for (Path key : installed) {
                    Path restore = output(key);
                    Files.copy(source(key), restore);
                    sync(restore);
                    verify(restore, originals.get(key));
                    Files.move(restore, world.resolve(key), ATOMIC_MOVE, REPLACE_EXISTING);
                    verify(world.resolve(key), originals.get(key));
                }
                Files.delete(pending);
            } catch (IOException | RuntimeException rollback) {
                failure.addSuppressed(rollback); // The marker also blocks the next launch.
            }
            throw failure;
        }
    }
}
