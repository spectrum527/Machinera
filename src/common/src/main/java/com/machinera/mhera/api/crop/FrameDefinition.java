package com.machinera.mhera.api.crop;

import java.util.Map;

/** Frame identity, placement and return materials, and client appearance. */
public record FrameDefinition(
        String id,
        Map<String, Object> data,
        String material,
        String second,
        Map<String, Object> appearance) {
    /** Freezes the supplied declaration. */
    public FrameDefinition {
        data = CropData.freeze(data);
        appearance = CropData.freeze(appearance);
    }
}
