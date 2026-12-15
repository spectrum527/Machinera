package com.machinera.mhera.migration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.Arrays;
import java.util.Map;
import org.slf4j.LoggerFactory;

/** Common configs are loaded before world selection. Migrate explicit legacy keys only once. */
public final class LegacyConfig {
    private LegacyConfig() {}

    /** Keep the original of each changed global setting file before the loader normalizes it. */
    public static void prepare(Path directory) {
        var installed = MigrationHost.mods();
        for (var entry :
                Map.of(
                                "ecera",
                                "ecera-common.toml",
                                "trera",
                                "trera/general.json",
                                "mnera",
                                "mnera/custom_mint_recipes.json")
                        .entrySet()) {
            if (!"4.0.0".equals(installed.get(entry.getKey()))) continue;
            var relative = Path.of(entry.getValue());
            Path file = directory.resolve(relative);
            if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) continue;
            try {
                if (!Files.isDirectory(file.getParent(), LinkOption.NOFOLLOW_LINKS)
                        || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    throw new IOException("Unsafe config path " + file);
                var original = AnvilMigration.readBounded(file);
                var updated = MigrationData.edit(relative, original);
                if (Arrays.equals(original, updated)) continue;
                var backup =
                        Files.createTempFile(
                                file.getParent(), file.getFileName() + ".pre-4-", ".bak");
                Files.write(backup, original, StandardOpenOption.SYNC);
                if (!Arrays.equals(original, Files.readAllBytes(backup)))
                    throw new IOException("Config backup mismatch");
                var stage = Files.createTempFile(file.getParent(), ".mhera-", ".tmp");
                Files.write(stage, updated, StandardOpenOption.SYNC);
                if (!Arrays.equals(updated, Files.readAllBytes(stage))
                        || !Arrays.equals(original, Files.readAllBytes(file)))
                    throw new IOException("Config changed during migration");
                Files.move(
                        stage,
                        file,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
                LoggerFactory.getLogger(LegacyConfig.class)
                        .info("Converted {} to FE. Original: {}", file, backup);
            } catch (IOException error) {
                throw new UncheckedIOException("Cannot migrate " + file, error);
            }
        }
    }
}
