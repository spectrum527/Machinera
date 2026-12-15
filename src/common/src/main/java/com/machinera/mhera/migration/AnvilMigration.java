package com.machinera.mhera.migration;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.*;
import java.util.regex.Pattern;

/** Edits only changed records in a staged region, retaining the codec and timestamp table. */
final class AnvilMigration {
    private static final int SECTOR = 4096;
    private static final Pattern REGION = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");
    private final WorldTransaction files;
    private final ChunkEditor editor;
    private final Set<Path> external = new HashSet<>();

    @FunctionalInterface
    interface ChunkEditor {
        /** Returns null when the original bytes can be retained. */
        byte[] convert(byte[] data, int codec, int x, int z) throws IOException;
    }

    AnvilMigration(WorldTransaction files, ChunkEditor editor) {
        this.files = files;
        this.editor = editor;
    }

    void checkExternal() throws IOException {
        for (Path key : files.paths()) {
            if (key.toString().endsWith(".mcc") && !external.contains(key))
                throw new IOException("Unreferenced external chunk " + key);
        }
    }

    void region(Path key) throws IOException {
        var match = REGION.matcher(key.getFileName().toString());
        if (!match.matches()) throw new IOException("Invalid region name " + key);
        int startX = Math.multiplyExact(Integer.parseInt(match.group(1)), 32);
        int startZ = Math.multiplyExact(Integer.parseInt(match.group(2)), 32);
        Path source = files.source(key);
        if (Files.size(source) == 0) return;
        var used = new BitSet();
        used.set(0, 2);
        Path staged = null;
        try (var input = new RandomAccessFile(source.toFile(), "r")) {
            long size = input.length();
            if (size < 2 * SECTOR) throw new IOException("Truncated region header");
            // RegionFile pads the last sector on close. An unpadded file can still contain
            // complete records. Always validate and read the original, never the padded copy.
            int padding = (int) ((SECTOR - size % SECTOR) % SECTOR);
            if (padding != 0) {
                staged = files.output(key);
                Files.copy(source, staged);
                Files.write(staged, new byte[padding], StandardOpenOption.APPEND);
            }
            for (int slot = 0; slot < 1024; slot++) {
                input.seek(4L * slot);
                int location = input.readInt();
                if (location == 0) continue;
                int offset = location >>> 8, sectors = location & 255;
                int x = startX + slot % 32, z = startZ + slot / 32;
                try {
                    int next = used.nextSetBit(offset);
                    if (sectors == 0
                            || (long) (offset + sectors) * SECTOR > size + padding
                            || (next >= 0 && next < offset + sectors))
                        throw new IOException("Overlapping or out-of-bounds sectors");
                    used.set(offset, offset + sectors);
                    long start = (long) offset * SECTOR;
                    if (start + 5 > size) throw new IOException("Truncated chunk header");
                    input.seek(start);
                    int length = input.readInt();
                    int codec = input.readUnsignedByte();
                    if (length < 1 || length > sectors * SECTOR - 4)
                        throw new IOException("Invalid chunk length");
                    if (start + 4 + length > size) throw new IOException("Truncated chunk data");
                    if ((codec & 128) != 0) {
                        Path extra = key.resolveSibling("c." + x + "." + z + ".mcc");
                        if (length != 1 || !external.add(extra))
                            throw new IOException("Invalid external chunk");
                        byte[] data =
                                editor.convert(readBounded(files.source(extra)), codec & 127, x, z);
                        if (data != null) files.stage(extra, data);
                        continue;
                    }
                    byte[] encoded = new byte[length - 1];
                    input.readFully(encoded);
                    byte[] data = editor.convert(encoded, codec, x, z);
                    if (data == null) continue;
                    if (staged == null) {
                        staged = files.output(key);
                        Files.copy(source, staged);
                    }
                    write(staged, slot, offset, sectors, codec, data);
                } catch (IOException | RuntimeException problem) {
                    throw new IOException(
                            "Chunk (" + x + "," + z + "): " + problem.getMessage(), problem);
                }
            }
        }
        if (staged != null) files.ready(key, WorldTransaction.hash(staged));
    }

    private static void write(
            Path staged, int slot, int offset, int sectors, int codec, byte[] data)
            throws IOException {
        int needed = (data.length + 5 + SECTOR - 1) / SECTOR;
        if (needed > 255) throw new IOException("Rewritten chunk requires external storage");
        try (var file = new RandomAccessFile(staged.toFile(), "rw")) {
            if (needed > sectors) {
                long end = file.length() / SECTOR;
                if (end > 0xffffff) throw new IOException("Region is full");
                offset = (int) end;
                sectors = needed;
                file.seek(4L * slot);
                file.writeInt((offset << 8) | sectors);
            }
            file.seek((long) offset * SECTOR);
            file.writeInt(data.length + 1);
            file.writeByte(codec);
            file.write(data);
            file.write(new byte[sectors * SECTOR - data.length - 5]);
            file.seek(4L * slot);
            if (file.readInt() != ((offset << 8) | sectors))
                throw new IOException("Region index mismatch");
            file.seek((long) offset * SECTOR);
            if (file.readInt() != data.length + 1 || file.readUnsignedByte() != codec)
                throw new IOException("Chunk header mismatch");
            byte[] check = new byte[data.length];
            file.readFully(check);
            if (!Arrays.equals(check, data)) throw new IOException("Chunk write mismatch");
        }
    }

    static final int LIMIT = 64 * 1024 * 1024;

    static byte[] readBounded(Path path) throws IOException {
        if (Files.size(path) > LIMIT) throw new IOException("File exceeds 64 MiB: " + path);
        return Files.readAllBytes(path);
    }
}
