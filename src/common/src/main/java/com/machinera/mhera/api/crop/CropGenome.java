package com.machinera.mhera.api.crop;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Immutable hereditary values keyed by full trait ID. Values use their codec's canonical text.
 * Unknown values survive a missing definition. Scan progress belongs to the seed or plot.
 */
public record CropGenome(Map<String, String> values) {
    /** No inherited traits. */
    public static final CropGenome EMPTY = new CropGenome(Map.of());

    /** Orders traits by ID so equivalent bags encode identically. */
    public CropGenome {
        var copy = new TreeMap<String, String>();
        values.forEach(
                (key, value) -> {
                    CropData.id(key);
                    if (value == null)
                        throw new IllegalArgumentException("Missing trait value " + key);
                    copy.put(key, value);
                });
        values = Collections.unmodifiableMap(copy);
    }

    /** Returns a numeric value or the supplied fallback for an absent or non-integer trait. */
    public int integer(String id, int fallback) {
        String text = values.get(id);
        if (text == null) return fallback;
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException invalid) {
            return fallback;
        }
    }
}
