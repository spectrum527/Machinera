package com.machinera.mhera.content;

import java.util.function.DoubleUnaryOperator;

/** Rated limits in whole FE shared by all platform networks. */
public final class PowerGrid {
    private PowerGrid() {}

    /** Returns the rated storage block, or throws if the registry path is not storage. */
    public static Storage storage(String path) {
        return switch (path) {
            case "batbox" -> new Storage(160_000, 1);
            case "cesu" -> new Storage(1_200_000, 2);
            case "mfe" -> new Storage(16_000_000, 3);
            case "mfsu" -> new Storage(160_000_000, 4);
            case "uhv_storage" -> new Storage(640_000_000, 5);
            default -> throw new IllegalArgumentException("Unknown storage: " + path);
        };
    }

    /** Storage capacity in FE and index into the nominal rates. */
    public record Storage(long capacity, int tier) {
        /** Combined allowance over every face, separately for input and output. */
        public long rate() {
            return PowerGrid.rate(tier);
        }

        /** A UHV unit can exchange charge directly with a ternary cell above its grid rating. */
        public long itemRate(String itemId) {
            return tier == 5 && "mhera:ternary_lithium_battery".equals(itemId)
                    ? PortableEquipment.TERNARY_LITHIUM_BATTERY.rate
                    : rate();
        }

        /** Remaining energy can always be emptied, including the last FE. */
        public long offer(double stored) {
            return Math.max(0, Math.min((long) stored, rate()));
        }
    }

    /** Rated FE/t for a numbered cable or device. */
    public static long rate(int index) {
        if (index < 1 || index > 6) throw new IllegalArgumentException("Unknown FE rate " + index);
        return 128L << (2 * (index - 1));
    }

    /** Shared master side rate for five independent branches. */
    public static long mainRate(int grade) {
        if (grade < 1 || grade > 4)
            throw new IllegalArgumentException("Unknown splitter grade " + grade);
        return 5 * rate(grade);
    }

    /** Per-tick capacity of one physical cable. */
    public static long cableRating(String id) {
        String path = id.replace("_foam_cable", "_cable");
        return switch (path) {
            case "tin_cable", "insulated_tin_cable" -> 128;
            case "copper_cable", "insulated_copper_cable" -> 512;
            case "gold_cable", "insulated_gold_cable", "double_insulated_gold_cable" -> 2048;
            case "iron_cable",
                    "insulated_iron_cable",
                    "double_insulated_iron_cable",
                    "triple_insulated_iron_cable" ->
                    8192;
            case "glass_fibre_cable", "detector_cable", "splitter_cable" -> 32768;
            case "uhv_cable", "high_speed_detector_cable", "high_speed_splitter_cable" -> 131072;
            default -> throw new IllegalArgumentException("Unknown conductor " + id);
        };
    }

    /** Largest through-flow that does not expose a nearby entity. */
    public static long safeCurrent(String path) {
        if (path.endsWith("_foam_cable")) return Long.MAX_VALUE;
        return switch (path) {
            case "tin_cable", "copper_cable", "gold_cable", "iron_cable" -> 0;
            case "insulated_tin_cable",
                    "insulated_copper_cable",
                    "insulated_gold_cable",
                    "insulated_iron_cable" ->
                    512;
            case "double_insulated_gold_cable", "double_insulated_iron_cable" -> 2048;
            case "triple_insulated_iron_cable" -> 8192;
            default -> Long.MAX_VALUE;
        };
    }

    /** Damage based on the entire committed tick, capped at ten. */
    public static int damage(long excess) {
        return excess <= 0 ? 0 : (int) Math.min(10, 1 + (excess - 1) / 256);
    }

    /** Maximum distance in blocks for committed excess FE. */
    public static int radius(long excess) {
        return excess <= 0 ? 0 : excess <= 128 ? 1 : 2;
    }

    /** Lossless transfer. Retained for source compatibility with the 3.x test fixtures. */
    public static double transfer(
            double offered, double ignored, boolean unused, DoubleUnaryOperator receive) {
        if (!Double.isFinite(offered) || offered < 0)
            throw new IllegalArgumentException("Invalid offer");
        double accepted = receive.applyAsDouble(offered);
        if (!(accepted >= 0 && accepted <= offered))
            throw new IllegalArgumentException("Invalid acceptance");
        return accepted;
    }
}
