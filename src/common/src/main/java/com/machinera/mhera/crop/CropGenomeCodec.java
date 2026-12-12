package com.machinera.mhera.crop;

import com.machinera.mhera.api.crop.CropGenome;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** The same bounded, deterministic encoding is used by planted crops and their seed bags. */
public final class CropGenomeCodec {
    private static final String VERSION = "v1|";
    private static final int MAX_LENGTH = 24000;
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private CropGenomeCodec() {}

    /** Raw values remain readable even while their defining addon is absent. */
    public record Seed(String speciesId, CropGenome genes, int scan) {
        /** Verify that the envelope is representable independently of the current catalog. */
        public Seed {
            if (!validId(speciesId) || scan < 0 || genes == null)
                throw new IllegalArgumentException("Invalid crop seed");
        }
    }

    /** Tests the structure of a logical identifier without resolving a registry entry. */
    public static boolean validId(String id) {
        return id != null
                && id.length() <= 256
                && ID.matcher(id).matches()
                && !id.contains("..")
                && !id.contains("//")
                && !id.contains(":/")
                && !id.endsWith("/");
    }

    /** Converts the numeric fields used by old plots, including their historical 0–31 limits. */
    public static CropGenome original(int growth, int gain, int resistance) {
        return new CropGenome(
                Map.of(
                        "mhera:growth",
                        stat(growth),
                        "mhera:gain",
                        stat(gain),
                        "mhera:resistance",
                        stat(resistance)));
    }

    private static String stat(int input) {
        return Integer.toString(Math.max(0, Math.min(31, input)));
    }

    /** Encode in trait ID order. Preserve stack compatibility with old bags where lossless. */
    public static String encode(Seed seed) {
        var genes = seed.genes();
        if (seed.speciesId().startsWith("mhera:")
                && seed.scan() <= 4
                && genes.values().size() == 3) {
            int g = genes.integer("mhera:growth", 0);
            int y = genes.integer("mhera:gain", 0);
            int r = genes.integer("mhera:resistance", 0);
            if (original(g, y, r).equals(genes)) {
                return seed.speciesId().substring(6)
                        + ","
                        + g
                        + ","
                        + y
                        + ","
                        + r
                        + ","
                        + seed.scan();
            }
        }
        var text =
                new StringBuilder(VERSION).append(seed.speciesId()).append('|').append(seed.scan());
        for (var entry : genes.values().entrySet()) {
            if (entry.getValue().length() > MAX_LENGTH)
                throw new IllegalArgumentException("Crop trait too large");
            text.append('|')
                    .append(entry.getKey())
                    .append('=')
                    .append(
                            ENCODER.encodeToString(
                                    entry.getValue().getBytes(StandardCharsets.UTF_8)));
            if (text.length() > MAX_LENGTH)
                throw new IllegalArgumentException("Crop seed exceeds " + MAX_LENGTH + " bytes");
        }
        return text.toString();
    }

    /**
     * Decode without dropping unavailable fields. A malformed or unsupported record returns null.
     */
    public static Seed decode(String encoded) {
        if (encoded == null || encoded.isEmpty() || encoded.length() > MAX_LENGTH) return null;
        try {
            if (!encoded.startsWith(VERSION)) {
                String[] old = encoded.split(",", -1);
                if (old.length != 5) return null;
                return new Seed(
                        "mhera:" + old[0],
                        original(
                                Integer.parseInt(old[1]),
                                Integer.parseInt(old[2]),
                                Integer.parseInt(old[3])),
                        Math.max(0, Math.min(4, Integer.parseInt(old[4]))));
            }
            String[] fields = encoded.split("[|]", -1);
            if (fields.length < 3) return null;
            Map<String, String> values = new TreeMap<>();
            for (int i = 3; i < fields.length; i++) {
                int eq = fields[i].indexOf('=');
                if (eq < 1) return null;
                String id = fields[i].substring(0, eq);
                if (!validId(id) || values.containsKey(id)) return null;
                byte[] raw = Base64.getUrlDecoder().decode(fields[i].substring(eq + 1));
                values.put(
                        id,
                        StandardCharsets.UTF_8
                                .newDecoder()
                                .decode(ByteBuffer.wrap(raw))
                                .toString());
            }
            return new Seed(fields[1], new CropGenome(values), Integer.parseInt(fields[2]));
        } catch (IllegalArgumentException | CharacterCodingException malformed) {
            return null;
        }
    }
}
