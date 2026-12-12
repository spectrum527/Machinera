package com.machinera.mhera.api.crop;

/** Desired plant state after a growth tick and optional propagation to a neighbor. */
public record GrowthResult(
        int age,
        int growthPoints,
        int hydration,
        int nutrients,
        int protection,
        Propagation propagation) {
    /** Preserve every growth and care field. */
    public static GrowthResult unchanged(PlotSnapshot plot) {
        return new GrowthResult(
                plot.age(),
                plot.growthPoints(),
                plot.hydration(),
                plot.nutrients(),
                plot.protection(),
                null);
    }

    /** Relative placement request, subject to host validation and loaded-chunk checks. */
    public record Propagation(int dx, int dy, int dz, String speciesId, CropGenome genome) {}
}
