package com.machinera.mhera.api.crop;

import java.util.List;

/** Harvest preview, including all output items and a separate request for a genetic seed bag. */
public record HarvestResult(List<Output> outputs, int regrowStage, boolean dropSeed) {
    /** No produce or seed bag. */
    public static final HarvestResult NONE = new HarvestResult(List.of(), 0, false);

    /** Copies the entire batch to prevent mutation between planning and commit. */
    public HarvestResult {
        outputs = List.copyOf(outputs);
    }

    /** Item and positive amount, to be split into legal stacks by the host. */
    public record Output(String item, int count) {
        /** Rejects invalid item IDs and unbounded output requests. */
        public Output {
            CropData.id(item);
            if (count < 1 || count > 4096)
                throw new IllegalArgumentException("Invalid harvest count " + count);
        }
    }
}
