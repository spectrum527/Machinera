package com.machinera.mhera.api.crop;

import java.util.Objects;

/** A single final breeding outcome. An unsuccessful attempt must not call a fallback algorithm. */
public record BreedingResult(String speciesId, CropGenome genome, int age) {
    /** Explicit empty result, distinct from a condition that did not match. */
    public static final BreedingResult NONE = new BreedingResult(null, CropGenome.EMPTY, 0);

    /** The algorithm has decided both the species and its inherited traits. */
    public static BreedingResult offspring(String speciesId, CropGenome genome) {
        return new BreedingResult(
                Objects.requireNonNull(speciesId), Objects.requireNonNull(genome), 0);
    }

    /** Whether the host should validate and place a plant. */
    public boolean produced() {
        return speciesId != null;
    }
}
