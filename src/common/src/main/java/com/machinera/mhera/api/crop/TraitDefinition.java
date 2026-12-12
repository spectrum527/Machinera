package com.machinera.mhera.api.crop;

import java.util.Map;

/** One typed genetic trait. Values are saved as canonical strings even if a provider is removed. */
public record TraitDefinition(
        String id,
        Map<String, Object> data,
        String type,
        String defaultValue,
        String nameKey,
        int visibleAt) {
    /** Freezes the supplied declaration. */
    public TraitDefinition {
        data = CropData.freeze(data);
    }
}
