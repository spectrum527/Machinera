package com.machinera.mhera.migration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common configs are loaded before world selection. Migrate explicit legacy keys only once. */
public final class LegacyConfig {
    private static final Logger LOG = LoggerFactory.getLogger(LegacyConfig.class);
    private static final String ECOLERA = "ecera-common.toml";
    private static final String LAST_FE = ECOLERA + ".last-fe.bak";

    private LegacyConfig() {}

    /** Keep the original of each changed global setting file before the loader normalizes it. */
    public static void prepare(Path directory) {
        prepare(directory, MigrationHost.mods());
    }

    static void prepare(Path directory, Map<String, String> installed) {
        for (var entry :
                Map.of(
                                "ecera",
                                ECOLERA,
                                "trera",
                                "trera/general.json",
                                "mnera",
                                "mnera/custom_mint_recipes.json")
                        .entrySet()) {
            String version = installed.get(entry.getKey());
            if (version == null || !version.startsWith("4.")) continue;
            var relative = Path.of(entry.getValue());
            Path file = directory.resolve(relative);
            if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) continue;
            try {
                if (!Files.isDirectory(file.getParent(), LinkOption.NOFOLLOW_LINKS)
                        || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    throw new IOException("Unsafe config path " + file);
                var original = AnvilMigration.readBounded(file);
                var updated =
                        entry.getKey().equals("ecera")
                                ? MigrationData.settings(
                                        entry.getValue(), original, previousFe(file, original))
                                : MigrationData.edit(relative, original);
                if (Arrays.equals(original, updated)) continue;
                var backup =
                        Files.createTempFile(
                                file.getParent(), file.getFileName() + ".pre-4-", ".bak");
                Files.write(backup, original, StandardOpenOption.SYNC);
                if (!Arrays.equals(original, Files.readAllBytes(backup)))
                    throw new IOException("Config backup mismatch");
                replace(file, original, updated);
                LOG.info("Converted {} to FE. Original: {}", file, backup);
            } catch (IOException error) {
                throw new UncheckedIOException("Cannot migrate " + file, error);
            }
        }
    }

    /** Remember the effective FE config after the loader fills defaults, even on a new install. */
    public static void rememberEcolera(Path directory) {
        String version = MigrationHost.mods().get("ecera");
        if (version == null || !version.startsWith("4.")) return;
        try {
            snapshot(directory);
        } catch (IOException | IllegalArgumentException error) {
            LOG.warn(
                    "Cannot save the Ecolera FE settings for a later upgrade in {}",
                    directory,
                    error);
        }
    }

    static void snapshot(Path directory) throws IOException {
        var file = directory.resolve(ECOLERA);
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return;
        byte[] loaded = AnvilMigration.readBounded(file);
        if (MigrationData.sharedEcoleraValues(loaded, true).isEmpty()) return;
        var target = directory.resolve(LAST_FE);
        byte[] previous = null;
        if (!Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Unsafe config snapshot " + target);
            previous = AnvilMigration.readBounded(target);
            if (Arrays.equals(previous, loaded)) return;
        }
        replace(target, previous, loaded);
    }

    private static void replace(Path file, byte[] original, byte[] updated) throws IOException {
        var stage = Files.createTempFile(file.getParent(), ".mhera-", ".tmp");
        try {
            Files.write(stage, updated, StandardOpenOption.SYNC);
            boolean unchanged =
                    original == null
                            ? Files.notExists(file, LinkOption.NOFOLLOW_LINKS)
                            : Arrays.equals(original, Files.readAllBytes(file));
            if (!unchanged || !Arrays.equals(updated, Files.readAllBytes(stage)))
                throw new IOException("Config changed during migration: " + file);
            Files.move(
                    stage,
                    file,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(stage);
        }
    }

    private static Set<String> previousFe(Path file, byte[] original) throws IOException {
        var current = MigrationData.sharedEcoleraValues(original, false);
        if (current.isEmpty()) return Set.of();
        var matches = new HashSet<String>();
        Path last = file.resolveSibling(LAST_FE);
        if (Files.isRegularFile(last, LinkOption.NOFOLLOW_LINKS)) {
            collectMatches(current, last, true, matches);
        } else {
            // Upgrades with the original 4.0.0 only have the pre-conversion EU backups.
            try (var backups =
                    Files.newDirectoryStream(file.getParent(), ECOLERA + ".pre-4-*.bak")) {
                for (Path backup : backups) {
                    if (!Files.isRegularFile(backup, LinkOption.NOFOLLOW_LINKS)) continue;
                    collectMatches(current, backup, false, matches);
                    if (matches.size() == current.size()) break;
                }
            }
        }
        if (!matches.isEmpty())
            LOG.info("Keeping {} previously converted FE settings in {}", matches.size(), file);
        return matches;
    }

    private static void collectMatches(
            Map<String, BigDecimal> current, Path backup, boolean fe, Set<String> matches)
            throws IOException {
        var prior = MigrationData.sharedEcoleraValues(AnvilMigration.readBounded(backup), fe);
        for (var entry : prior.entrySet()) {
            var value = current.get(entry.getKey());
            if (value == null) continue;
            var expected =
                    fe
                            ? entry.getValue()
                            : BigDecimal.valueOf(MigrationTags.wholeFe(entry.getValue()));
            if (value.compareTo(expected) == 0) matches.add(entry.getKey());
        }
    }
}
