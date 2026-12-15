package com.machinera.mhera.migration;

import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.zip.*;
import net.minecraft.nbt.*;

/** Strict accessors prevent missing or malformed fields from being decoded as zero. */
final class MigrationTags {
    static void require(boolean value, String message) {
        if (!value) throw new IllegalArgumentException(message);
    }

    /** Round once in FE, including exact half units. Do not let a negative value round to zero. */
    static long wholeFe(BigDecimal eu) {
        require(eu.signum() >= 0, "Negative EU value");
        BigDecimal fe = eu.multiply(BigDecimal.valueOf(4));
        if (fe.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) > 0) {
            throw new ArithmeticException("FE exceeds signed long");
        }
        return fe.setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    static CompoundTag compound(Tag tag) {
        if (tag instanceof CompoundTag result) return result;
        throw new IllegalArgumentException("Expected a compound");
    }

    static CompoundTag child(CompoundTag obj, String key) {
        return obj.contains(key) ? compound(obj.get(key)) : new CompoundTag();
    }

    static ListTag list(CompoundTag obj, String key) {
        if (!obj.contains(key)) return new ListTag();
        if (obj.get(key) instanceof ListTag result) return result;
        throw new IllegalArgumentException("Invalid list " + key);
    }

    static String text(CompoundTag obj, String key) {
        return obj.get(key) instanceof StringTag tag ? MigrationHost.string(tag) : "";
    }

    static long integer(CompoundTag obj, String key, long fallback) {
        if (!obj.contains(key)) return fallback;
        if (obj.get(key) instanceof NumericTag n && n.getId() <= Tag.TAG_LONG)
            return MigrationHost.number(n).longValue();
        throw new IllegalArgumentException("Expected integer " + key);
    }

    static CompoundTag read(byte[] bytes, int codec) throws IOException {
        var source = new ByteArrayInputStream(bytes);
        try (InputStream decoded =
                switch (codec) {
                    case 1 -> new GZIPInputStream(source);
                    case 2 -> new InflaterInputStream(source);
                    case 3 -> source;
                    default -> throw new IOException("Unsupported region compression " + codec);
                }) {
            byte[] payload = decoded.readNBytes(AnvilMigration.LIMIT + 1);
            if (payload.length > AnvilMigration.LIMIT) throw new IOException("NBT exceeds 64 MiB");
            var input = new DataInputStream(new ByteArrayInputStream(payload));
            if (input.readUnsignedByte() != Tag.TAG_COMPOUND || !input.readUTF().isEmpty())
                throw new IOException("Expected unnamed compound root");
            input.reset();
            var root = NbtIo.read(input, MigrationHost.budget());
            if (root == null || input.read() != -1)
                throw new IOException("Invalid or trailing NBT data");
            return root;
        }
    }

    static byte[] write(CompoundTag root, int codec) throws IOException {
        var output = new ByteArrayOutputStream();
        try (var stream =
                new DataOutputStream(
                        switch (codec) {
                            case 1 -> new GZIPOutputStream(output);
                            case 2 -> new DeflaterOutputStream(output);
                            case 3 -> output;
                            default ->
                                    throw new IOException(
                                            "Unsupported region compression " + codec);
                        })) {
            NbtIo.write(root, stream);
        }
        var data = output.toByteArray();
        if (!read(data, codec).equals(root))
            throw new IOException("Rewritten NBT did not round-trip");
        return data;
    }
}
