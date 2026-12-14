package com.machinera.mhera.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Thread-safe registry for Semifluid Generator fuels (EU/mB) and Liquid Fuel Firebox / Fluid Heat
 * Generator fuels (HU/t).
 *
 * <p>Entries support both exact fluid IDs ({@code ns:path}) and fluid tags ({@code #ns:path}), with
 * cross-loader {@code c:}/{@code forge:} alias expansion via {@link
 * ProcessingMachine#matchesTagAlias(String, Predicate)}.
 */
public final class FluidFuelRegistry {
    /** Fuel entry for the Semifluid Generator. */
    public record SemifluidFuel(String idOrTag, int euPerMb, int mbPerTick) {
        /** Validates a positive burn rate and energy output per millibucket. */
        public SemifluidFuel {
            if (idOrTag == null || idOrTag.isBlank() || euPerMb <= 0 || mbPerTick <= 0) {
                throw new IllegalArgumentException(
                        "Invalid semifluid fuel: "
                                + idOrTag
                                + " euPerMb="
                                + euPerMb
                                + " mbPerTick="
                                + mbPerTick);
            }
            idOrTag = idOrTag.trim();
        }

        /** Single-millibucket-per-tick fuel entry. */
        public SemifluidFuel(String idOrTag, int euPerMb) {
            this(idOrTag, euPerMb, 1);
        }

        /** Returns whether this entry targets a fluid tag rather than an exact fluid ID. */
        public boolean isTag() {
            return idOrTag.startsWith("#");
        }

        /** Returns EU generated per tick when burning {@link #mbPerTick()} mB. */
        public int euPerTick() {
            return euPerMb * mbPerTick;
        }
    }

    /** Fuel entry for the Liquid Fuel Firebox (Fluid Heat Generator). */
    public record FluidHeatFuel(String idOrTag, int huPerTick, int mbPerTick) {
        /** Validates a positive burn rate and heat output per tick. */
        public FluidHeatFuel {
            if (idOrTag == null || idOrTag.isBlank() || huPerTick <= 0 || mbPerTick <= 0) {
                throw new IllegalArgumentException(
                        "Invalid fluid heat fuel: "
                                + idOrTag
                                + " huPerTick="
                                + huPerTick
                                + " mbPerTick="
                                + mbPerTick);
            }
            idOrTag = idOrTag.trim();
        }

        /** Single-millibucket-per-tick fuel entry. */
        public FluidHeatFuel(String idOrTag, int huPerTick) {
            this(idOrTag, huPerTick, 1);
        }

        /** Returns whether this entry targets a fluid tag rather than an exact fluid ID. */
        public boolean isTag() {
            return idOrTag.startsWith("#");
        }
    }

    private static final List<SemifluidFuel> BUILTIN_SEMIFLUID =
            List.of(
                    new SemifluidFuel("mhera:biogas", 64, 1),
                    new SemifluidFuel("#c:biogas", 64, 1),
                    new SemifluidFuel("mhera:creosote", 32, 1),
                    new SemifluidFuel("#c:creosote", 32, 1));

    private static final List<FluidHeatFuel> BUILTIN_FLUID_HEAT =
            List.of(
                    new FluidHeatFuel("mhera:biogas", 40, 1),
                    new FluidHeatFuel("#c:biogas", 40, 1),
                    new FluidHeatFuel("mhera:creosote", 20, 1),
                    new FluidHeatFuel("#c:creosote", 20, 1),
                    new FluidHeatFuel("minecraft:lava", 20, 1),
                    new FluidHeatFuel("#c:lava", 20, 1),
                    new FluidHeatFuel("#minecraft:lava", 20, 1),
                    new FluidHeatFuel("mhera:pahoehoe_lava", 20, 1),
                    new FluidHeatFuel("#c:pahoehoe_lava", 20, 1));

    private static final List<SemifluidFuel> ADDON_SEMIFLUID = new CopyOnWriteArrayList<>();
    private static final List<FluidHeatFuel> ADDON_FLUID_HEAT = new CopyOnWriteArrayList<>();

    private FluidFuelRegistry() {}

    /** Registers a Semifluid Generator fuel burning 1 mB/t. */
    public static void registerSemifluidFuel(String fluidIdOrTag, int euPerMb) {
        registerSemifluidFuel(fluidIdOrTag, euPerMb, 1);
    }

    /** Registers a Semifluid Generator fuel with explicit millibuckets per tick. */
    public static void registerSemifluidFuel(String fluidIdOrTag, int euPerMb, int mbPerTick) {
        ADDON_SEMIFLUID.add(new SemifluidFuel(fluidIdOrTag, euPerMb, mbPerTick));
    }

    /** Registers a Fluid Heat Generator fuel burning 1 mB/t. */
    public static void registerFluidHeatFuel(String fluidIdOrTag, int huPerTick) {
        registerFluidHeatFuel(fluidIdOrTag, huPerTick, 1);
    }

    /** Registers a Fluid Heat Generator fuel with explicit millibuckets per tick. */
    public static void registerFluidHeatFuel(String fluidIdOrTag, int huPerTick, int mbPerTick) {
        ADDON_FLUID_HEAT.add(new FluidHeatFuel(fluidIdOrTag, huPerTick, mbPerTick));
    }

    /** Resolves a Semifluid Generator fuel for {@code fluidId}, checking exact IDs before tags. */
    public static SemifluidFuel findSemifluid(String fluidId, Predicate<String> matchesFluidTag) {
        if (fluidId == null || fluidId.isEmpty()) {
            return null;
        }
        for (var fuel : ADDON_SEMIFLUID) {
            if (!fuel.isTag() && fuel.idOrTag().equals(fluidId)) return fuel;
        }
        for (var fuel : BUILTIN_SEMIFLUID) {
            if (!fuel.isTag() && fuel.idOrTag().equals(fluidId)) return fuel;
        }
        if (matchesFluidTag != null) {
            for (var fuel : ADDON_SEMIFLUID) {
                if (fuel.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                fuel.idOrTag().substring(1), matchesFluidTag)) {
                    return fuel;
                }
            }
            for (var fuel : BUILTIN_SEMIFLUID) {
                if (fuel.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                fuel.idOrTag().substring(1), matchesFluidTag)) {
                    return fuel;
                }
            }
        }
        return null;
    }

    /** Resolves a Fluid Heat Generator fuel for {@code fluidId}, checking exact IDs before tags. */
    public static FluidHeatFuel findFluidHeat(String fluidId, Predicate<String> matchesFluidTag) {
        if (fluidId == null || fluidId.isEmpty()) {
            return null;
        }
        for (var fuel : ADDON_FLUID_HEAT) {
            if (!fuel.isTag() && fuel.idOrTag().equals(fluidId)) return fuel;
        }
        for (var fuel : BUILTIN_FLUID_HEAT) {
            if (!fuel.isTag() && fuel.idOrTag().equals(fluidId)) return fuel;
        }
        if (matchesFluidTag != null) {
            for (var fuel : ADDON_FLUID_HEAT) {
                if (fuel.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                fuel.idOrTag().substring(1), matchesFluidTag)) {
                    return fuel;
                }
            }
            for (var fuel : BUILTIN_FLUID_HEAT) {
                if (fuel.isTag()
                        && ProcessingMachine.matchesTagAlias(
                                fuel.idOrTag().substring(1), matchesFluidTag)) {
                    return fuel;
                }
            }
        }
        return null;
    }

    /** Returns display-ready Semifluid Generator fuels (built-in exact entries + addon entries). */
    public static List<SemifluidFuel> allSemifluidFuels() {
        Map<String, SemifluidFuel> merged = new LinkedHashMap<>();
        for (var fuel : BUILTIN_SEMIFLUID) {
            if (!fuel.isTag()) merged.put(fuel.idOrTag(), fuel);
        }
        for (var fuel : ADDON_SEMIFLUID) {
            merged.put(fuel.idOrTag(), fuel);
        }
        return List.copyOf(new ArrayList<>(merged.values()));
    }

    /**
     * Returns display-ready Fluid Heat Generator fuels (built-in exact entries + addon entries).
     */
    public static List<FluidHeatFuel> allFluidHeatFuels() {
        Map<String, FluidHeatFuel> merged = new LinkedHashMap<>();
        for (var fuel : BUILTIN_FLUID_HEAT) {
            if (!fuel.isTag()) merged.put(fuel.idOrTag(), fuel);
        }
        for (var fuel : ADDON_FLUID_HEAT) {
            merged.put(fuel.idOrTag(), fuel);
        }
        return List.copyOf(new ArrayList<>(merged.values()));
    }

    /** Clears addon fuel registrations; intended strictly for isolated unit tests. */
    public static void clearAddonsForTest() {
        ADDON_SEMIFLUID.clear();
        ADDON_FLUID_HEAT.clear();
    }
}
