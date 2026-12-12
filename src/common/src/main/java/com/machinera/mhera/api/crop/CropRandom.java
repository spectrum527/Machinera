package com.machinera.mhera.api.crop;

/** Host-owned random source, injectable for reproducible tests. */
@FunctionalInterface
public interface CropRandom {
    /** Returns a value in [0, bound). */
    int nextInt(int bound);

    /** May be overridden to preserve the host generator's boolean sequence. */
    default boolean nextBoolean() {
        return nextInt(2) != 0;
    }

    /** Returns a fraction in [0, 1). */
    default double nextDouble() {
        return nextInt(1 << 24) / (double) (1 << 24);
    }
}
