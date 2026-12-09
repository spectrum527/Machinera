package com.machinera.mhera.content;

/**
 * Pure Java 17 rule engine and resource constants for the fluid Crop-Matron ({@code
 * mhera:cropmatron}).
 *
 * <p>Supports dual-mode fertilizing (pre-mixed {@code mhera:fertilizer_slurry} or solid fertilizer
 * combined with water) and dual-fluid weed control ({@code mhera:sodium_chlorate_solution} at half
 * the fluid consumption of {@code mhera:organic_herbicide}), including full protection of empty
 * breeding sticks and post-clearing protection restoration.
 */
public final class CropMatronLogic {
    /** Per-tank fluid capacity in millibuckets (Water, Fertilizer Slurry, Herbicide). */
    public static final int TANK_CAPACITY_MB = 4_000;

    /** Canonical fluid ID for water. */
    public static final String WATER_ID = "minecraft:water";

    /** Canonical fluid ID for Fertilizer Slurry produced in the Chemical Reaction Pool. */
    public static final String FERTILIZER_SLURRY_ID = "mhera:fertilizer_slurry";

    /** Canonical fluid ID for Organic Herbicide produced in the Chemical Reaction Pool. */
    public static final String ORGANIC_HERBICIDE_ID = "mhera:organic_herbicide";

    /**
     * Canonical fluid ID for Sodium Chlorate Solution produced in the Heated Chemical Reaction
     * Pool.
     */
    public static final String SODIUM_CHLORATE_ID = "mhera:sodium_chlorate_solution";

    /** Water consumed per automatic irrigation action (mB). */
    public static final int HYDRATION_WATER_COST_MB = 200;

    /** Water consumed alongside 1 solid Fertilizer when fertilizing in solid+water mode (mB). */
    public static final int SOLID_FERTILIZER_WATER_COST_MB = 200;

    /** Fertilizer Slurry consumed per automatic fertilizing action (mB). */
    public static final int FERTILIZER_SLURRY_COST_MB = 200;

    /** EU consumed per individual care action (fertilize, hydrate, or herbicide). */
    public static final int ACTION_ENERGY_EU = 10;

    /** Nutrient threshold below which automatic fertilizing triggers. */
    public static final int NUTRIENT_THRESHOLD = 20;

    /** Hydration threshold below which automatic irrigation triggers. */
    public static final int HYDRATION_THRESHOLD = 50;

    /** Weed protection threshold below which automatic herbicide triggers. */
    public static final int PROTECTION_THRESHOLD = 20;

    /** Weed protection level applied by herbicide (both preventive and after clearing a weed). */
    public static final int APPLIED_PROTECTION = 100;

    /** Supported herbicide fluid types stored in the Crop-Matron's herbicide tank. */
    public enum HerbicideKind {
        NONE(0, "", 0),
        ORGANIC_HERBICIDE(1, ORGANIC_HERBICIDE_ID, 200),
        SODIUM_CHLORATE(2, SODIUM_CHLORATE_ID, 100);

        private final int code;
        private final String fluidId;
        private final int costMb;

        HerbicideKind(int code, String fluidId, int costMb) {
            this.code = code;
            this.fluidId = fluidId;
            this.costMb = costMb;
        }

        /** Compact persisted/synchronized integer code ({@code 0..2}). */
        public int code() {
            return code;
        }

        /** Canonical fluid ID, or empty string for {@link #NONE}. */
        public String fluidId() {
            return fluidId;
        }

        /** Millibuckets consumed per weed-clearing or weed-protection application. */
        public int costMb() {
            return costMb;
        }

        /** Restores a {@link HerbicideKind} from its synced integer code. */
        public static HerbicideKind byCode(int code) {
            return switch (code) {
                case 1 -> ORGANIC_HERBICIDE;
                case 2 -> SODIUM_CHLORATE;
                default -> NONE;
            };
        }

        /** Matches a canonical fluid ID to a supported herbicide kind, or {@link #NONE}. */
        public static HerbicideKind byFluidId(String fluidId) {
            if (SODIUM_CHLORATE_ID.equals(fluidId)) return SODIUM_CHLORATE;
            if (ORGANIC_HERBICIDE_ID.equals(fluidId)) return ORGANIC_HERBICIDE;
            return NONE;
        }
    }

    /** Chosen automatic fertilizing supply route for one care cycle. */
    public enum FertilizerMode {
        NONE,
        SLURRY,
        SOLID_AND_WATER
    }

    private CropMatronLogic() {}

    /**
     * Whether a crop stick should receive nutrients or irrigation. Empty crop sticks and weeds must
     * never consume fertilizer or water.
     */
    public static boolean shouldNourish(boolean hasSpecies, boolean isWeed) {
        return hasSpecies && !isWeed;
    }

    /**
     * Whether a crop stick should receive herbicide. Applies to empty breeding sticks, planted
     * crops with protection below {@link #PROTECTION_THRESHOLD}, and active weeds regardless of
     * residual protection.
     */
    public static boolean shouldApplyHerbicide(boolean isWeed, int protection) {
        return isWeed || protection < PROTECTION_THRESHOLD;
    }

    /**
     * Chooses the fertilizing path: prefers pre-blended {@code mhera:fertilizer_slurry} when
     * available, falling back to solid fertilizer + water.
     */
    public static FertilizerMode selectFertilizerMode(
            int slurryMb, boolean hasSolidFertilizer, int waterMb) {
        if (slurryMb >= FERTILIZER_SLURRY_COST_MB) {
            return FertilizerMode.SLURRY;
        }
        if (hasSolidFertilizer && waterMb >= SOLID_FERTILIZER_WATER_COST_MB) {
            return FertilizerMode.SOLID_AND_WATER;
        }
        return FertilizerMode.NONE;
    }

    /**
     * Whether the herbicide tank currently holds enough fluid of {@code kind} for one operation.
     */
    public static boolean canApplyHerbicide(HerbicideKind kind, int storedMb) {
        return kind != null && kind != HerbicideKind.NONE && storedMb >= kind.costMb();
    }
}
