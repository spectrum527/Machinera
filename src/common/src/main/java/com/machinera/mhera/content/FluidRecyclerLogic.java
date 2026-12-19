package com.machinera.mhera.content;

/**
 * Pure-Java domain rules for the Fluid Recycler ({@code mhera:fluid_recycler}): base electrical
 * ratings matching Recycler power draw, overclocker throughput scaling, proportional FE consumption
 * with brownout handling, output backpressure, and exact Scrap accumulation per {@code 360,000 mB}
 * of fluid actually destroyed (1,440 FE per Scrap, matching the Recycler's expected FE per Scrap).
 */
public final class FluidRecyclerLogic {
    /** Base FE consumption per tick at full destruction rate, matching the Recycler. */
    public static final int BASE_ENERGY_PER_TICK = 4;

    /** Base internal FE buffer capacity covering one full Scrap cycle (360 ticks * 4 FE/t). */
    public static final int BASE_ENERGY_CAPACITY = 1_440;

    /** Base voltage tier (LV), matching the Recycler. */
    public static final int BASE_ENERGY_TIER = 1;

    /**
     * Base cycle length in ticks for one Scrap at {@link #BASE_DESTROY_MB_PER_TICK}, matching the
     * Recycler's expected 8 * 45 = 360 ticks per Scrap.
     */
    public static final int BASE_CYCLE_TICKS = 360;

    /** Base maximum fluid destroyed per tick in millibuckets (1 B/t). */
    public static final int BASE_DESTROY_MB_PER_TICK = 1_000;

    /** Cumulative fluid actually destroyed required to produce one Scrap (360 B, 1,440 FE base). */
    public static final int FLUID_PER_SCRAP_MB = 360_000;

    /** Internal intake-only fluid tank capacity in millibuckets (32 B). */
    public static final int TANK_CAPACITY_MB = 32_000;

    /** Qualified item ID emitted every {@link #FLUID_PER_SCRAP_MB} destroyed. */
    public static final String OUTPUT_ITEM_ID = "mhera:scrap";

    /** Persistent NBT key storing carried destroyed fluid progress in millibuckets. */
    public static final String NBT_DESTROYED_FLUID_MB = "mhera_destroyed_fluid_mb";

    /** Immutable result of advancing one server tick of the Fluid Recycler. */
    public record TickOutcome(
            boolean active,
            int destroyedMb,
            int energySpent,
            int scrapProduced,
            int nextDestroyedFluidMb) {
        /** Returns an idle outcome preserving the carried progress with zero fluid or FE spent. */
        public static TickOutcome idle(int destroyedFluidMb) {
            return new TickOutcome(false, 0, 0, 0, Math.max(0, destroyedFluidMb));
        }
    }

    private FluidRecyclerLogic() {}

    /**
     * Clamps a saved {@code destroyedFluidMb} value loaded from NBT into the valid progress range
     * {@code [0, FLUID_PER_SCRAP_MB - 1]}.
     */
    public static int clampDestroyedFluidMb(int saved) {
        if (saved <= 0) {
            return 0;
        }
        return Math.min(saved, FLUID_PER_SCRAP_MB - 1);
    }

    /**
     * Computes the maximum millibuckets that may be destroyed in a single tick under the installed
     * upgrades, capped at {@link #TANK_CAPACITY_MB}.
     */
    public static int maxDestroyPerTickMb(
            ProcessingUpgrades upgrades, ProcessingUpgrades.Stats stats) {
        if (upgrades == null || stats == null || !stats.operable()) {
            return 0;
        }
        double scaled;
        if (upgrades.modifierCounts().isEmpty()) {
            int overclockers = upgrades.overclockers();
            if (overclockers <= 0) {
                return BASE_DESTROY_MB_PER_TICK;
            }
            scaled = BASE_DESTROY_MB_PER_TICK / Math.pow(0.7, overclockers);
        } else {
            scaled =
                    (double) FLUID_PER_SCRAP_MB
                            * stats.operations()
                            / Math.max(1, stats.duration());
        }
        if (!Double.isFinite(scaled) || scaled >= TANK_CAPACITY_MB) {
            return TANK_CAPACITY_MB;
        }
        return (int) Math.max(1L, Math.min(TANK_CAPACITY_MB, Math.round(scaled)));
    }

    /**
     * Computes the proportional FE cost for destroying {@code destroyMb} out of {@code maxRateMb}
     * at a full-tick draw of {@code fullTickFe}, rounding up with a minimum of {@code 1 FE} when
     * positive fluid is destroyed.
     */
    public static int requiredEnergy(int destroyMb, int maxRateMb, int fullTickFe) {
        if (destroyMb <= 0 || maxRateMb <= 0 || fullTickFe <= 0) {
            return 0;
        }
        int clampedMb = Math.min(destroyMb, maxRateMb);
        long ceil = ((long) fullTickFe * clampedMb + maxRateMb - 1L) / maxRateMb;
        return (int) Math.max(1L, Math.min(fullTickFe, ceil));
    }

    /**
     * Computes how many millibuckets up to {@code targetMb} can be destroyed given {@code
     * storedFe}, scaling down cleanly under brownout without ever spending more FE than stored.
     */
    public static int affordableDestroyMb(
            double storedFe, int targetMb, int maxRateMb, int fullTickFe) {
        long availableFe = (long) Math.floor(storedFe);
        if (availableFe <= 0L || targetMb <= 0 || maxRateMb <= 0 || fullTickFe <= 0) {
            return 0;
        }
        int needed = requiredEnergy(targetMb, maxRateMb, fullTickFe);
        if (availableFe >= needed) {
            return targetMb;
        }
        long affordable = (availableFe * maxRateMb) / fullTickFe;
        int candidate = (int) Math.min(targetMb, affordable);
        while (candidate > 0 && requiredEnergy(candidate, maxRateMb, fullTickFe) > availableFe) {
            candidate--;
        }
        return candidate;
    }

    /**
     * Advances the Fluid Recycler state machine by one server tick.
     *
     * @param tankAmountMb fluid currently held in the intake tank (mB)
     * @param storedFe energy currently stored in the internal FE buffer
     * @param destroyedFluidMb carried destroyed fluid accumulator toward the next Scrap (mB)
     * @param freeScrapRoom how many additional Scrap items fit in the output slot
     * @param upgrades installed processing upgrade counts
     * @param stats operating stats derived from {@code upgrades}
     * @return immutable tick outcome describing fluid destroyed, FE spent, and Scrap produced
     */
    public static TickOutcome tick(
            int tankAmountMb,
            double storedFe,
            int destroyedFluidMb,
            int freeScrapRoom,
            ProcessingUpgrades upgrades,
            ProcessingUpgrades.Stats stats) {
        int carried = Math.max(0, destroyedFluidMb);
        if (upgrades == null
                || stats == null
                || !stats.operable()
                || freeScrapRoom <= 0
                || tankAmountMb <= 0
                || storedFe < 1.0) {
            return TickOutcome.idle(carried);
        }
        int maxRate = maxDestroyPerTickMb(upgrades, stats);
        int fullTickFe = stats.energyPerTick();
        if (maxRate <= 0 || fullTickFe <= 0) {
            return TickOutcome.idle(carried);
        }
        long maxAllowedToFillOutput = (long) freeScrapRoom * FLUID_PER_SCRAP_MB - carried;
        if (maxAllowedToFillOutput <= 0L) {
            return TickOutcome.idle(carried);
        }
        int targetMb = (int) Math.min(tankAmountMb, Math.min(maxRate, maxAllowedToFillOutput));
        if (targetMb <= 0) {
            return TickOutcome.idle(carried);
        }
        int actualMb = affordableDestroyMb(storedFe, targetMb, maxRate, fullTickFe);
        if (actualMb <= 0) {
            return TickOutcome.idle(carried);
        }
        int actualFe = requiredEnergy(actualMb, maxRate, fullTickFe);
        long total = (long) carried + actualMb;
        int scrap = (int) (total / FLUID_PER_SCRAP_MB);
        int remainder = (int) (total % FLUID_PER_SCRAP_MB);
        return new TickOutcome(true, actualMb, actualFe, scrap, remainder);
    }
}
