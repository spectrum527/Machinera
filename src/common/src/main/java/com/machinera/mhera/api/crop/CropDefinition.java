package com.machinera.mhera.api.crop;

import java.util.List;
import java.util.Map;

/**
 * One resolved logical species. Age starts at zero and includes maxAge. Trait order defines
 * inheritance and display order, independent of the on-disk sort order.
 */
public record CropDefinition(
        String id,
        int maxAge,
        int tier,
        List<String> seeds,
        List<String> traits,
        Map<String, Object> data,
        String nameKey,
        Map<String, Object> appearance,
        boolean weed,
        boolean available,
        int scanLevels) {
    /** Freezes both declarative properties and the resolved arrays. */
    public CropDefinition {
        seeds = List.copyOf(seeds);
        traits = List.copyOf(traits);
        data = CropData.freeze(data);
        appearance = CropData.freeze(appearance);
    }
}
