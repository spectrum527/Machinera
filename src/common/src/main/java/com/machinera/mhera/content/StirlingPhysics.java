package com.machinera.mhera.content;

import java.util.function.IntUnaryOperator;

/** Exact accounting for the two Stirling machines. Only the electrical generator banks FE. */
public final class StirlingPhysics {
    /** Maximum heat requested by the ordinary generator per tick. */
    public static final int MAX_HU = 100;

    private static final int TENTHS_PER_HU = 17;

    /** Base output of the ordinary generator in FE/t. */
    public static final int MAX_FE = MAX_HU * TENTHS_PER_HU / 10;

    /** Heat consumed by one water-cooled kinetic cycle. */
    public static final int KINETIC_HU = 6;

    /** Indivisible output of one water-cooled kinetic cycle. */
    public static final int KINETIC_KU = 12;

    private StirlingPhysics() {}

    /** Whole FE to add to the main buffer now and the unposted balance in tenths of an FE. */
    public record Generation(int storedFe, int pendingTenths) {}

    /** A partial delivery can leave strictly less than one full tick of generation pending. */
    public static int restorePending(int saved) {
        return saved >= 0 && saved < MAX_FE * 10 ? saved : 0;
    }

    /**
     * Pay the existing balance first. A fluid heater burns a full fuel unit even on a small
     * request, so take a complete heat delivery and keep any excess on the electrical side. The
     * heat supplier is never called when the balance alone can fill the available space.
     */
    public static Generation generate(int roomFe, int pendingTenths, IntUnaryOperator pullHeat) {
        int room = Math.max(0, roomFe);
        int balance = restorePending(pendingTenths);
        if (room > balance / 10) {
            int heat = Math.max(0, Math.min(MAX_HU, pullHeat.applyAsInt(MAX_HU)));
            balance += heat * TENTHS_PER_HU;
        }
        int stored = Math.min(room, balance / 10);
        return new Generation(stored, balance - stored * 10);
    }
}
