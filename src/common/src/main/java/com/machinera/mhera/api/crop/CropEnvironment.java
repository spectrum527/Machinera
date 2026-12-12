package com.machinera.mhera.api.crop;

import java.util.function.Predicate;

/**
 * Local conditions at a plot. Soil is immediately below it, substrate one block further down. Tag
 * predicates take full IDs without a '#' prefix and are valid for this operation only.
 */
public record CropEnvironment(
        int light,
        int moisture,
        String soil,
        String substrate,
        String biome,
        String dimension,
        boolean raining,
        Predicate<String> soilTag,
        Predicate<String> substrateTag) {}
