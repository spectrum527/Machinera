package com.machinera.mhera.content;

import com.machinera.mhera.content.PortableSprayRegistry.ChemicalSprayAgent;
import com.machinera.mhera.content.PortableSprayRegistry.SprayMedium;
import java.util.function.BooleanSupplier;

/**
 * Pure-Java domain rules for the Fluid Spreader ({@code mhera:fluid_spreader}): Gas Mode and
 * Atomization Mode phase matching, reduced continuous fluid consumption, per-mode EU draw, redstone
 * gating, and dispersion cloud geometry.
 */
public final class FluidSpreaderLogic {
    /** Operating mode 0: disperses gaseous chemical agents into the air. */
    public static final int MODE_GAS = 0;

    /** Operating mode 1: atomizes liquid chemical agents into suspended mist clouds. */
    public static final int MODE_ATOMIZE = 1;

    /** Total number of Fluid Spreader operating modes. */
    public static final int MODE_COUNT = 2;

    /** Internal fluid tank capacity in millibuckets. */
    public static final int TANK_CAPACITY_MB = 8_000;

    /** Base internal EU buffer capacity. */
    public static final int ENERGY_CAPACITY_EU = 40_000;

    /** Base voltage tier (LV, 32 EU/t max packet). */
    public static final int ENERGY_TIER = 1;

    /** Continuous EU draw per tick while dispersing gases in Gas Mode. */
    public static final int GAS_EU_PER_TICK = 16;

    /** Continuous EU draw per tick while atomizing liquids in Atomization Mode. */
    public static final int ATOMIZE_EU_PER_TICK = 32;

    /** Maximum forward reach scanned from the nozzle face, in blocks. */
    public static final double MAX_SPREAD_RANGE = 6.5;

    /**
     * Minimum clear air distance in front of the nozzle required to disperse without obstruction.
     */
    public static final double MIN_CLEARANCE_BLOCKS = 0.5;

    /** Server-tick interval between lingering chemical cloud spawn/refresh pulses. */
    public static final int CLOUD_REFRESH_INTERVAL_TICKS = 6;

    /** Server-tick interval between soft dispersion sound cues while active. */
    public static final int SOUND_INTERVAL_TICKS = 14;

    /** Fallback cloud lifetime (ticks) if a custom addon agent declares zero cloud duration. */
    public static final int FALLBACK_CLOUD_DURATION_TICKS = 30;

    /** Fallback cloud radius (blocks) if a custom addon agent declares zero cloud radius. */
    public static final double FALLBACK_CLOUD_RADIUS = 2.5;

    /** Synchronized runtime state displayed in the Fluid Spreader GUI. */
    public enum Status {
        IDLE(0, "waiting"),
        RUNNING(1, "running"),
        EMPTY(2, "spreader_empty"),
        MODE_MISMATCH(3, "spreader_mode_mismatch"),
        LOW_POWER(4, "spreader_low_power"),
        REDSTONE_PAUSED(5, "spreader_redstone_paused"),
        NOZZLE_BLOCKED(6, "spreader_nozzle_blocked");

        private final int code;
        private final String translationSuffix;

        Status(int code, String translationSuffix) {
            this.code = code;
            this.translationSuffix = translationSuffix;
        }

        /** Numeric code synchronized through {@code ContainerData}. */
        public int code() {
            return code;
        }

        /** Translation suffix under {@code gui.mhera.workshop.*}. */
        public String translationSuffix() {
            return translationSuffix;
        }

        /** Resolves a synchronized code back into a {@link Status}, defaulting to {@link #IDLE}. */
        public static Status byCode(int code) {
            for (var status : values()) {
                if (status.code == code) {
                    return status;
                }
            }
            return IDLE;
        }
    }

    private FluidSpreaderLogic() {}

    /** Returns the per-tick EU cost for {@code mode}. */
    public static int energyPerTick(int mode) {
        return mode == MODE_ATOMIZE ? ATOMIZE_EU_PER_TICK : GAS_EU_PER_TICK;
    }

    /**
     * Computes the reduced continuous fluid consumption per tick for the Fluid Spreader from a
     * {@link ChemicalSprayAgent}'s handheld consumption rate (roughly one quarter, minimum 1 mB/t).
     */
    public static int fluidMbPerTick(ChemicalSprayAgent agent) {
        if (agent == null) {
            return 0;
        }
        return Math.max(1, agent.mbPerTick() / 4);
    }

    /**
     * Determines whether {@code agent} behaves as a gas, honoring explicit {@link SprayMedium}
     * declarations before falling back to {@code runtimeGasHint} for {@link SprayMedium#AUTO}.
     */
    public static boolean isGasAgent(ChemicalSprayAgent agent, BooleanSupplier runtimeGasHint) {
        if (agent == null) {
            return false;
        }
        return switch (agent.medium()) {
            case GAS -> true;
            case LIQUID -> false;
            case AUTO -> runtimeGasHint != null && runtimeGasHint.getAsBoolean();
        };
    }

    /**
     * Reports whether {@code agent} matches the Fluid Spreader's selected operating {@code mode}.
     */
    public static boolean matchesMode(
            int mode, ChemicalSprayAgent agent, BooleanSupplier runtimeGasHint) {
        if (agent == null) {
            return false;
        }
        boolean gas = isGasAgent(agent, runtimeGasHint);
        return mode == MODE_ATOMIZE ? !gas : gas;
    }

    /**
     * Evaluates whether redstone gating pauses the spreader: pauses on signal by default, or pauses
     * without signal when a Redstone Signal Inverter Upgrade is installed.
     */
    public static boolean isPausedByRedstone(boolean redstoneSignal, boolean hasInverterUpgrade) {
        return hasInverterUpgrade ? !redstoneSignal : redstoneSignal;
    }

    /**
     * Computes the forward distance from the nozzle face at which to anchor the lingering cloud,
     * returning {@code 0.0} when obstructed closer than {@link #MIN_CLEARANCE_BLOCKS}.
     */
    public static double cloudDistance(double clearRange, boolean hitWall) {
        if (!Double.isFinite(clearRange) || clearRange < MIN_CLEARANCE_BLOCKS) {
            return 0.0;
        }
        double clamped = Math.min(clearRange, MAX_SPREAD_RANGE);
        if (hitWall) {
            return Math.max(0.25, Math.min(2.8, clamped - 0.4));
        }
        return Math.min(clamped * 0.55, 2.8);
    }

    /** Evaluates the Fluid Spreader's authoritative tick status in deterministic priority order. */
    public static Status evaluateStatus(
            boolean redstonePaused,
            boolean hasAgent,
            int storedMb,
            int requiredMb,
            boolean modeMatches,
            double storedEu,
            int requiredEu,
            double clearRange) {
        if (redstonePaused) {
            return Status.REDSTONE_PAUSED;
        }
        if (!hasAgent || storedMb <= 0) {
            return Status.EMPTY;
        }
        if (!modeMatches) {
            return Status.MODE_MISMATCH;
        }
        if (storedMb < requiredMb) {
            return Status.EMPTY;
        }
        if (storedEu < requiredEu) {
            return Status.LOW_POWER;
        }
        if (!Double.isFinite(clearRange) || clearRange < MIN_CLEARANCE_BLOCKS) {
            return Status.NOZZLE_BLOCKED;
        }
        return Status.RUNNING;
    }
}
