package com.machinera.mhera.migration;

import static com.machinera.mhera.migration.MigrationTags.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** One-way conversion of a locked 3.x save before the loader reads its registries. */
public final class WorldMigration {
    private static final Logger LOG = LoggerFactory.getLogger(WorldMigration.class);
    static final Set<String> ERA =
            Set.of("mhera", "ecera", "trera", "mnera", "cvera", "avera", "cpera", "wikiera");
    private static final Set<String> SUPPORTED = Set.of("3.2.5", "3.9.9");
    private static final Map<String, Integer> VERSIONS =
            Map.of("1.19.2", 3120, "1.20.1", 3465, "1.21.1", 3955, "26.1.2", 4790, "26.2", 4903);
    private static final Path LEVEL = Path.of("level.dat");
    private static final Path OLD = Path.of("level.dat_old");
    private static final Path ENDER_STORAGE_LOCK = Path.of("EnderStorage", "lock.dat");
    private final Map<String, String> installed;
    private final LegacyRecords records;
    private final String version;

    private WorldMigration(
            Map<String, String> installed, Map<String, String> mods, String version) {
        this.installed = installed;
        this.version = version;
        records = new LegacyRecords(mods.keySet(), MigrationHost.LOADER.equals("forge"));
    }

    /** Returns with the original lock held on success. Closes it and denies access on failure. */
    public static void prepare(LevelStorageAccess access) throws IOException {
        Path world = access.getLevelPath(LevelResource.ROOT).toAbsolutePath().normalize();
        try {
            open(world, MigrationHost::mods);
        } catch (IOException | RuntimeException problem) {
            try {
                access.close();
            } catch (IOException close) {
                problem.addSuppressed(close);
            }
            LOG.error("Machinera migration failed. Refusing to open world {}", world, problem);
            throw new IOException(
                    "Machinera migration failed for " + world + ": " + problem.getMessage(),
                    problem);
        }
    }

    static void open(Path world, Supplier<Map<String, String>> installed) throws IOException {
        WorldTransaction.checkPending(world);
        Path level = world.resolve(LEVEL);
        if (Files.notExists(level, LinkOption.NOFOLLOW_LINKS)) {
            for (String existing :
                    List.of(
                            "level.dat_old",
                            "region",
                            "dimensions",
                            "playerdata",
                            "serverconfig/mhera-server.toml"))
                require(
                        Files.notExists(world.resolve(existing), LinkOption.NOFOLLOW_LINKS),
                        "Missing level.dat in existing world");
            return;
        }
        require(Files.isRegularFile(level, LinkOption.NOFOLLOW_LINKS), "Invalid level.dat");
        var root = read(AnvilMigration.readBounded(level), 1);
        require(root.get("Data") instanceof CompoundTag, "Missing world data in level.dat");
        var mods = metadata(root);
        require(!root.contains("fml") || mods.containsKey("minecraft"), "Missing FML mod list");
        String version = legacy(mods);
        if (version == null) {
            if (Collections.disjoint(mods.keySet(), ERA)) {
                require(
                        !Files.exists(world.resolve("serverconfig/mhera-server.toml")),
                        "Missing Era mod list");
                Path old = world.resolve(OLD);
                if (Files.isRegularFile(old, LinkOption.NOFOLLOW_LINKS))
                    require(
                            legacy(metadata(read(AnvilMigration.readBounded(old), 1))) == null,
                            "Ambiguous previous Era world");
            }
            return;
        }
        var migration = new WorldMigration(installed.get(), mods, version);
        migration.validate(root, mods);
        var files = new WorldTransaction(world);
        LOG.info("Backing up Machinera {} world {} to {}", version, world, files.audit());
        try {
            files.run(migration::convert);
        } catch (IOException | RuntimeException error) {
            throw new IOException(
                    "Migration stopped. See " + files.audit() + ": " + error.getMessage(), error);
        }
        LOG.info(
                "Machinera migration complete for {}. Backup: {}. {}",
                world,
                files.audit(),
                migration.records.summary());
    }

    private static Map<String, String> metadata(CompoundTag root) {
        Map<String, String> mods = new HashMap<>();
        for (var entry : list(child(root, "fml"), "LoadingModList")) {
            var row = compound(entry);
            String name = text(row, "ModId"), version = text(row, "ModVersion");
            require(
                    !name.isBlank() && !version.isBlank() && mods.put(name, version) == null,
                    "Invalid FML mod list");
        }
        return mods;
    }

    private static String legacy(Map<String, String> mods) {
        Set<String> versions = new HashSet<>();
        for (String id : ERA) if (mods.containsKey(id)) versions.add(mods.get(id));
        if (versions.stream().allMatch(v -> v.startsWith("4."))) return null;
        require(
                versions.size() == 1 && SUPPORTED.containsAll(versions),
                "Unsupported or mixed Era versions " + versions);
        return versions.iterator().next();
    }

    private void validate(CompoundTag root, Map<String, String> mods) {
        String mc = mods.getOrDefault("minecraft", "");
        var data = child(root, "Data");
        require(
                VERSIONS.containsKey(mc)
                        && mc.equals(installed.get("minecraft"))
                        && mc.equals(text(child(data, "Version"), "Name"))
                        && integer(data, "DataVersion", -1) == VERSIONS.get(mc),
                "Minecraft version mismatch: " + mc);
        String loader = MigrationHost.LOADER;
        require(
                mods.containsKey(loader)
                        && mods.get(loader).equals(installed.get(loader))
                        && !mods.containsKey(loader.equals("forge") ? "neoforge" : "forge"),
                "Loader mismatch: " + loader + " " + mods.get(loader));
        for (var entry : mods.entrySet()) {
            String id = entry.getKey();
            String actual = installed.get(id);
            if (ERA.contains(id)) {
                require(
                        actual != null && actual.startsWith("4."),
                        "Expected " + id + " 4.x, found " + actual);
            } else {
                require(
                        entry.getValue().equals(actual),
                        "Expected " + id + " " + entry.getValue() + ", found " + actual);
            }
        }
    }

    private void convert(WorldTransaction files) throws IOException {
        var anvil =
                new AnvilMigration(
                        files,
                        (data, codec, x, z) -> {
                            var tag = read(data, codec);
                            require(
                                    integer(tag, "xPos", x) == x && integer(tag, "zPos", z) == z,
                                    "Wrong chunk coordinates");
                            return records.visit(tag) ? write(tag, codec) : null;
                        });
        LOG.info("Verified Machinera backup. Scanning {} world files", files.paths().size());
        int scanned = 0;
        for (Path key : files.paths()) {
            if (++scanned % 500 == 0)
                LOG.info(
                        "Machinera migration: scanning file {} of {}",
                        scanned,
                        files.paths().size());
            String name = key.getFileName().toString();
            try {
                if (name.endsWith(".mca")) anvil.region(key);
                else if (name.endsWith(".dat")
                        || name.endsWith(".dat_old")
                        || name.endsWith(".nbt")) {
                    byte[] data = AnvilMigration.readBounded(files.source(key));
                    // EnderStorage selects data1.dat or data2.dat with a single byte.
                    // Keep the selector in the backup and migrate both NBT files normally.
                    if (key.equals(ENDER_STORAGE_LOCK)) {
                        if (data.length > 1 || (data.length == 1 && data[0] != 0 && data[0] != 1))
                            throw new IOException("Invalid EnderStorage save selector");
                        continue;
                    }
                    int codec = data.length > 1 && data[0] == 31 && data[1] == (byte) 139 ? 1 : 3;
                    var tag = read(data, codec);
                    boolean level = key.equals(LEVEL) || key.equals(OLD);
                    if (level) rewriteLevel(key, tag);
                    if (records.visit(tag) || level) files.stage(key, write(tag, codec));
                } else if (!name.endsWith(".mcc")) MigrationData.convert(files, key);
            } catch (IOException | RuntimeException problem) {
                throw new IOException(key + ": " + problem.getMessage(), problem);
            }
        }
        anvil.checkExternal();
        Files.writeString(
                files.audit().resolve("migration.txt"),
                version + " -> " + installed.get("mhera") + "\n" + records.summary() + "\n");
    }

    private void rewriteLevel(Path key, CompoundTag tag) {
        var saved = metadata(tag);
        String source = legacy(saved);
        require(key.equals(OLD) || version.equals(source), "World version changed during backup");
        if (source == null) {
            require(Collections.disjoint(saved.keySet(), ERA), "Mixed 3.x and 4.x world metadata");
            return;
        }
        validate(tag, saved);
        var fml = child(tag, "fml");
        for (var entry : list(fml, "LoadingModList")) {
            var row = compound(entry);
            String id = text(row, "ModId");
            if (ERA.contains(id)) row.putString("ModVersion", installed.get(id));
        }
        // Both old and replacement IDs already exist in Forge snapshots.
        for (String reg : List.of("minecraft:block", "minecraft:item")) {
            var ids = list(child(child(fml, "Registries"), reg), "ids");
            ids.removeIf(row -> LegacyPalette.ADAPTERS.containsKey(text(compound(row), "K")));
        }
    }
}
