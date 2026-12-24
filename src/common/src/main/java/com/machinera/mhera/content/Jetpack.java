package com.machinera.mhera.content;

/**
 * Flight costs in the native unit of each reservoir. Gas uses heat units, so 1 mB of biogas pays
 * for one hover tick and weaker gases keep the unused heat from the last whole mB.
 */
public enum Jetpack {
    AIR("compressed_gas_jetpack", 8_000, 4, 2, 0),
    GAS("jetpack", 30_000, 128, 64, 384),
    ELECTRIC(PortableEquipment.ELECTRIC_JETPACK, 32, 28, 0),
    HIGH_VOLTAGE(PortableEquipment.HIGH_VOLTAGE_ELECTRIC_JETPACK, 128, 96, 384);

    /** Pilot selection, independent of whether the engine is enabled. */
    public enum Mode {
        NORMAL,
        HOVER,
        HIGH_SPEED
    }

    /** Number of hover payments held for the last equipped pack's emergency descent. */
    public static final int RESERVE_TICKS = 100;

    /** Item registry path, also used by the two fluid tanks. */
    public final String path;

    /** Nameplate capacity, in mB or FE. */
    public final int capacity;

    private final int thrust, hover, boost;

    Jetpack(PortableEquipment device, int thrust, int hover, int boost) {
        this(device.path, device.capacity, thrust, hover, boost);
    }

    Jetpack(String path, int capacity, int thrust, int hover, int boost) {
        this.path = path;
        this.capacity = capacity;
        this.thrust = thrust;
        this.hover = hover;
        this.boost = boost;
    }

    /** Cost for one active tick, zero for an unsupported mode. */
    public int cost(Mode mode) {
        return switch (mode) {
            case NORMAL -> thrust;
            case HOVER -> hover;
            case HIGH_SPEED -> boost;
        };
    }

    /** Cycles through only the modes supported by this unit. */
    public Mode next(Mode mode) {
        return switch (mode) {
            case NORMAL -> Mode.HOVER;
            case HOVER -> boost > 0 ? Mode.HIGH_SPEED : Mode.NORMAL;
            case HIGH_SPEED -> Mode.NORMAL;
        };
    }

    /** A replacement that cannot sustain high-speed flight falls back to hover. */
    public Mode supported(Mode mode) {
        return cost(mode) > 0 ? mode : Mode.HOVER;
    }

    /** Amount of stored energy set aside for a controlled descent. */
    public int reserve() {
        return RESERVE_TICKS * hover;
    }

    /** Charge still available after withdrawing whole mB. */
    public record Debit(int millibuckets, int credit) {}

    /** One tank observation. Invalid fuel has no usable heat. */
    public record Fuel(int volume, int heat, int credit) {
        /** Zero usable energy for a malformed or empty tank. */
        public int available() {
            return heat <= 0 || volume <= 0 ? 0 : volume * heat + Math.max(0, Math.min(63, credit));
        }

        /** Rounds the withdrawal up, then retains the extra heat for the next tick. */
        public Debit pay(int cost) {
            if (cost <= 0 || cost > available()) return null;
            int needed = cost - Math.max(0, Math.min(63, credit));
            int amount = Math.max(0, (needed + heat - 1) / heat);
            return new Debit(amount, amount * heat - needed);
        }
    }
}
