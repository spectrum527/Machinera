package com.machinera.mhera.api.crop;

import java.util.Objects;

/**
 * Read-only state of one plot at the start of an operation. Only an empty plot has a null species
 * ID. An unresolved plant retains its original ID, genome and stage.
 */
public record PlotSnapshot(
        String speciesId,
        String frameId,
        boolean crossed,
        int age,
        int growthPoints,
        int hydration,
        int nutrients,
        int protection,
        int scan,
        CropGenome genome) {
    /** Retains the immutable genome independently of any currently installed definitions. */
    public PlotSnapshot {
        Objects.requireNonNull(genome);
        Objects.requireNonNull(frameId);
    }
}
