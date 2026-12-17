package com.machinera.mhera.power;

/** Whole FE accounting. A simulated transfer must be side-effect free. */
public interface FeBuffer {
    /** Stored FE. */
    long feStored();

    /** Current capacity, including applicable upgrades. */
    long feCapacity();

    /** Total input limit per tick, across all sides. */
    long maxReceive();

    /** Output limit per tick for external faces and ordinary charging slots. */
    long maxExtract();

    /** Accepts at most the offered FE and returns the accepted count. */
    long receiveFe(long amount, boolean simulate);

    /** Debits at most the requested FE and returns the amount provided. */
    long extractFe(long amount, boolean simulate);
}
