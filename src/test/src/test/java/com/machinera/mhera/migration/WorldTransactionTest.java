package com.machinera.mhera.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldTransactionTest {
    @TempDir Path dir;
    private Path world;
    private final Path level = Path.of("level.dat");
    private final Path nested = Path.of("dimensions/a/region/r.0.0.mca");

    @BeforeEach
    void setup() throws Exception {
        world = Files.createDirectory(dir.resolve("test"));
        Files.createDirectories(world.resolve(nested).getParent());
        Files.writeString(world.resolve(level), "old");
        Files.writeString(world.resolve(nested), "raw");
        Files.writeString(world.resolve("session.lock"), "lock");
    }

    @Test
    void verifiedBackupBeforeEditingAndLevelLast() throws Exception {
        var files =
                new WorldTransaction(
                        world,
                        (source, target) -> {
                            assertTrue(Files.exists(world.resolve(WorldTransaction.PENDING)));
                            if (target.equals(world.resolve(level)))
                                assertEquals("converted", Files.readString(world.resolve(nested)));
                            Files.move(
                                    source,
                                    target,
                                    StandardCopyOption.ATOMIC_MOVE,
                                    StandardCopyOption.REPLACE_EXISTING);
                        });
        files.run(
                tx -> {
                    assertEquals("raw", Files.readString(tx.source(nested)));
                    assertEquals("old", Files.readString(tx.source(level)));
                    assertFalse(tx.paths().contains(Path.of("session.lock")));
                    assertTrue(
                            Files.readString(tx.audit().resolve("SHA256SUMS"))
                                    .contains(WorldTransaction.hash(tx.source(level))));
                    tx.stage(level, "4".getBytes());
                    tx.stage(nested, "converted".getBytes());
                    assertEquals("raw", Files.readString(world.resolve(nested)));
                });
        assertEquals("4", Files.readString(world.resolve(level)));
        assertEquals("old", Files.readString(files.source(level)));
        assertEquals("raw", Files.readString(files.source(nested)));
        assertEquals("lock", Files.readString(world.resolve("session.lock")));
        WorldTransaction.checkPending(world);
    }

    @Test
    void refusedOnBackupOrStagingFailure() throws Exception {
        Files.createFile(dir.resolve("mhera-backups"));
        assertThrows(IOException.class, () -> new WorldTransaction(world));
        assertEquals("old", Files.readString(world.resolve(level)));
        Files.delete(dir.resolve("mhera-backups"));
        var files = new WorldTransaction(world);
        assertThrows(
                IOException.class,
                () ->
                        files.run(
                                tx -> {
                                    tx.stage(level, "4".getBytes());
                                    throw new IOException("bad record");
                                }));
        assertEquals("old", Files.readString(world.resolve(level)));
        assertEquals("raw", Files.readString(files.source(nested)));
    }

    @Test
    void anyTamperingBlocksCommit() throws Exception {
        for (String where : new String[] {"stage", "world", "backup"}) {
            var files = new WorldTransaction(world);
            assertThrows(
                    IOException.class,
                    () ->
                            files.run(
                                    tx -> {
                                        tx.stage(level, "4".getBytes());
                                        tx.stage(nested, "ready".getBytes());
                                        Path target =
                                                switch (where) {
                                                    case "stage" -> tx.output(nested);
                                                    case "world" -> world.resolve(nested);
                                                    default -> tx.source(nested);
                                                };
                                        Files.writeString(target, "changed");
                                    }));
            assertEquals("old", Files.readString(world.resolve(level)));
            Files.writeString(world.resolve(nested), "raw");
        }
    }

    @Test
    void failedPublicationRollsBackPreviouslyReplacedFiles() throws Exception {
        var files =
                new WorldTransaction(
                        world,
                        (source, target) -> {
                            if (target.equals(world.resolve(level)))
                                throw new IOException("interrupted commit");
                            Files.move(
                                    source,
                                    target,
                                    StandardCopyOption.ATOMIC_MOVE,
                                    StandardCopyOption.REPLACE_EXISTING);
                        });
        assertThrows(
                IOException.class,
                () ->
                        files.run(
                                tx -> {
                                    tx.stage(level, "4".getBytes());
                                    tx.stage(nested, "converted".getBytes());
                                }));
        assertEquals("raw", Files.readString(world.resolve(nested)));
        assertEquals("old", Files.readString(world.resolve(level)));
        assertEquals("raw", Files.readString(files.source(nested)));
        WorldTransaction.checkPending(world);
    }

    @Test
    void suddenStopLeavesMarkerEvenWhenVersionAlreadyChanged() throws Exception {
        var files =
                new WorldTransaction(
                        world,
                        (source, target) -> {
                            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
                            if (target.equals(world.resolve(level)))
                                throw new AssertionError("simulated process death");
                        });
        assertThrows(AssertionError.class, () -> files.run(tx -> tx.stage(level, "4".getBytes())));
        assertEquals("4", Files.readString(world.resolve(level)));
        assertThrows(IOException.class, () -> new WorldTransaction(world));
        assertEquals(
                files.audit().resolve("world").toString(),
                Files.readString(world.resolve(WorldTransaction.PENDING)));
    }

    @Test
    void externalChunksAndExpandedRecordsRetainSlotCoordinatesAndTimestamps() throws Exception {
        var raw = ByteBuffer.allocate(4 * 4096);
        raw.putInt(513).putInt(769);
        raw.putInt(4096, 1234);
        raw.position(8192).putInt(2).put((byte) 2).put((byte) 7);
        raw.position(12288).putInt(1).put((byte) 129);
        Files.write(world.resolve(nested), raw.array());
        Path external = nested.resolveSibling("c.1.0.mcc");
        Files.write(world.resolve(external), new byte[] {5});
        new WorldTransaction(world)
                .run(
                        tx -> {
                            var anvil =
                                    new AnvilMigration(
                                            tx,
                                            (bytes, codec, x, z) -> {
                                                assertEquals(0, z);
                                                assertEquals(2 - x, codec);
                                                assertEquals(7 - 2 * x, bytes[0]);
                                                return x == 0 ? new byte[5000] : new byte[] {3};
                                            });
                            anvil.region(nested);
                            anvil.checkExternal();
                            tx.stage(level, new byte[] {1});
                        });
        var result = ByteBuffer.wrap(Files.readAllBytes(world.resolve(nested)));
        assertEquals(1026, result.getInt(0));
        assertEquals(769, result.getInt(4));
        assertEquals(1234, result.getInt(4096));
        assertEquals(5001, result.getInt(16384));
        assertArrayEquals(new byte[] {3}, Files.readAllBytes(world.resolve(external)));
    }

    @Test
    void unusedFinalSectorIsPaddedWithoutResurrectingClearedEntries() throws Exception {
        // An entities region can have timestamps and stale bytes but no live locations.
        byte[] raw = new byte[25912];
        ByteBuffer.wrap(raw).putInt(4096 + 992 * 4, 1234).putInt(24576, 1332);
        raw[raw.length - 1] = 71;
        Files.write(world.resolve(nested), raw);
        var files = new WorldTransaction(world);
        files.run(
                tx -> {
                    new AnvilMigration(tx, (data, codec, x, z) -> fail("unindexed chunk"))
                            .region(nested);
                    tx.stage(level, new byte[] {4});
                });
        assertArrayEquals(raw, Files.readAllBytes(files.source(nested)));
        assertArrayEquals(Arrays.copyOf(raw, 7 * 4096), Files.readAllBytes(world.resolve(nested)));
    }

    @Test
    void expandingAChunkDoesNotOverwriteAnUnpaddedFinalRecord() throws Exception {
        var raw = ByteBuffer.allocate(3 * 4096 + 6);
        raw.putInt(513).putInt(769);
        raw.position(8192).putInt(2).put((byte) 2).put((byte) 7);
        raw.position(12288).putInt(2).put((byte) 2).put((byte) 8);
        Files.write(world.resolve(nested), raw.array());
        new WorldTransaction(world)
                .run(
                        tx -> {
                            new AnvilMigration(
                                            tx,
                                            (data, codec, x, z) -> {
                                                assertArrayEquals(
                                                        new byte[] {(byte) (7 + x)}, data);
                                                return x == 0 ? new byte[5000] : null;
                                            })
                                    .region(nested);
                            tx.stage(level, new byte[] {4});
                        });
        var result = ByteBuffer.wrap(Files.readAllBytes(world.resolve(nested)));
        assertEquals(6 * 4096, result.capacity());
        assertEquals(1026, result.getInt(0));
        assertEquals(769, result.getInt(4));
        assertEquals(8, result.get(12293));
        assertEquals(5001, result.getInt(16384));
    }

    @Test
    void paddingCannotSupplyMissingHeadersPayloadOrWholeSectors() throws Exception {
        for (var raw :
                new byte[][] {
                    new byte[8191],
                    ByteBuffer.allocate(8196).putInt(513).putInt(8192, 1).array(),
                    ByteBuffer.allocate(8198).putInt(513).putInt(8192, 3).array(),
                    ByteBuffer.allocate(8198).putInt(514).putInt(8192, 2).array()
                }) {
            Files.write(world.resolve(nested), raw);
            var files = new WorldTransaction(world);
            assertThrows(
                    IOException.class,
                    () ->
                            files.run(
                                    tx -> {
                                        tx.stage(level, new byte[] {4});
                                        new AnvilMigration(
                                                        tx,
                                                        (data, codec, x, z) ->
                                                                fail("truncated chunk"))
                                                .region(nested);
                                    }));
            assertEquals("old", Files.readString(world.resolve(level)));
            assertArrayEquals(raw, Files.readAllBytes(world.resolve(nested)));
            assertArrayEquals(raw, Files.readAllBytes(files.source(nested)));
        }
    }

    @Test
    void overlappingSectorsAbortBeforePublication() throws Exception {
        var raw = ByteBuffer.allocate(12288);
        raw.putInt(513).putInt(513).position(8192).putInt(2).put((byte) 1).put((byte) 2);
        Files.write(world.resolve(nested), raw.array());
        var files = new WorldTransaction(world);
        assertThrows(
                IOException.class,
                () ->
                        files.run(
                                tx -> {
                                    tx.stage(level, new byte[] {4});
                                    new AnvilMigration(tx, (bytes, codec, x, z) -> null)
                                            .region(nested);
                                }));
        assertArrayEquals(raw.array(), Files.readAllBytes(world.resolve(nested)));
        assertEquals("old", Files.readString(world.resolve(level)));
    }
}
