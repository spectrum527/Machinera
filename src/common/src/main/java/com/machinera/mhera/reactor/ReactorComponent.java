package com.machinera.mhera.reactor;

/**
 * Service Provider Interface describing a nuclear reactor component placed in Machinera's 54-slot
 * {@link ElectricReactor} grid.
 *
 * <p>Addons may implement this interface directly or build standard components with the static
 * factory methods and register them via {@link ReactorComponentRegistry#register(String,
 * ReactorComponent)}.
 */
public interface ReactorComponent {
    /** Functional role of a reactor grid component. */
    enum Kind {
        FUEL_ROD,
        REFLECTOR,
        HEAT_VENT,
        COMPONENT_HEAT_VENT,
        COOLANT_CELL,
        CONDENSATOR,
        HEAT_EXCHANGER,
        PLATING,
        BREEDER,
        HEATPACK,
        CUSTOM
    }

    /** Returns the functional role of this component. */
    Kind kind();

    /** Whether this component generates neutrons, heat, and EU as a fuel rod. */
    default boolean isFuelRod() {
        return kind() == Kind.FUEL_ROD;
    }

    /** Whether this component acts as a neutron reflector. */
    default boolean isReflector() {
        return kind() == Kind.REFLECTOR;
    }

    /** Whether this component absorbs neutron pulses to breed or enrich fuel. */
    default boolean isBreeder() {
        return kind() == Kind.BREEDER;
    }

    /** Whether this component reflects neutron pulses for heat generation on adjacent fuel rods. */
    default boolean reflectsHeatPulse() {
        return isFuelRod() || isReflector() || isBreeder();
    }

    /** Whether this component reflects neutron pulses for EU generation on adjacent fuel rods. */
    default boolean reflectsOutputPulse() {
        return isFuelRod() || isReflector();
    }

    /** Number of fuel cells bundled in this rod (e.g. 1, 2, 4). */
    default int fuelCells() {
        return 0;
    }

    /** Intrinsic self-pulses of this fuel rod before counting adjacent rods/reflectors. */
    default int basePulses() {
        int cells = fuelCells();
        return cells == 4 ? 3 : cells;
    }

    /** Base EU/t emitted per cell-pulse before MOX scaling and server multiplier. */
    default double euPerPulse() {
        return 5.0;
    }

    /** Heat multiplier applied to {@code cells * pulses * (pulses + 1)} per cycle. */
    default double heatMultiplier() {
        return 2.0;
    }

    /** Additional hull-heat output scaling factor (4.0 for MOX fuel rods, 0.0 for uranium). */
    default double moxHeatScale() {
        return 0.0;
    }

    /**
     * Maximum wear/progress limit (cycles for fuel rods, pulses for reflectors, enrichment points
     * for breeders). Values {@code <= 0} indicate an indestructible component.
     */
    default int maxDurability() {
        return 0;
    }

    /**
     * Replacement item ID (bare {@code mhera} path or full {@code ns:path}) when exhausted or
     * enriched, or {@code ""} to destroy the item.
     */
    default String depletedResultId() {
        return "";
    }

    /** Maximum heat stored in this component's wear bar ({@code 0} if it does not store heat). */
    default int maxHeat() {
        return 0;
    }

    /**
     * Whether adjacent exchangers, component vents, and heatpacks can transfer heat with this part.
     */
    default boolean acceptsAdjacentThermalTransfer() {
        return maxHeat() > 0 && kind() != Kind.CONDENSATOR;
    }

    /** Additional hull heat capacity granted while installed (plating). */
    default int hullHeatBonus() {
        return 0;
    }

    /** Multiplicative meltdown explosion attenuation factor ({@code 1.0F} = no reduction). */
    default float explosionAttenuation() {
        return 1.0F;
    }

    /** Heat dissipated by this vent per 20-tick cycle. */
    default int selfVent() {
        return 0;
    }

    /** Heat drawn from the reactor hull into this vent per cycle before venting. */
    default int hullDraw() {
        return 0;
    }

    /** Heat removed from each orthogonal neighbor per cycle (component heat vents). */
    default int adjacentVent() {
        return 0;
    }

    /** Maximum heat exchanged per cycle with each orthogonal neighbor (heat exchangers). */
    default int sideExchangeLimit() {
        return 0;
    }

    /** Maximum heat exchanged per cycle with the reactor hull (heat exchangers). */
    default int hullExchangeLimit() {
        return 0;
    }

    /** Whether this component behaves as a stackable heating cell (heatpack). */
    default boolean isHeatpack() {
        return kind() == Kind.HEATPACK;
    }

    /**
     * Whether this breeder caps progress at {@link #maxDurability()} without replacing the item
     * (like Machinera's lithium fuel rod).
     */
    default boolean capsBreederProgressWithoutReplace() {
        return false;
    }

    /** Whether multiple copies can stack in a single reactor slot. */
    default boolean isStackableInReactor() {
        return isHeatpack();
    }

    /** Whether automation pipes may insert this component into reactor slots. */
    default boolean isAutomationFeed() {
        return isFuelRod() || isBreeder();
    }

    /** Creates a standard fuel rod specification. */
    static ReactorComponent fuelRod(
            int cells,
            int maxCycles,
            double euPerPulse,
            double heatMultiplier,
            double moxHeatScale,
            String depletedResultId) {
        if (cells <= 0 || maxCycles < 0 || euPerPulse < 0 || heatMultiplier < 0) {
            throw new IllegalArgumentException("Invalid fuel rod specification");
        }
        String result = depletedResultId == null ? "" : depletedResultId;
        return new Spec(
                Kind.FUEL_ROD,
                cells,
                euPerPulse,
                heatMultiplier,
                moxHeatScale,
                maxCycles,
                result,
                0,
                0,
                1.0F,
                0,
                0,
                0,
                0,
                0,
                false);
    }

    /** Creates a neutron reflector specification ({@code maxPulses <= 0} for indestructible). */
    static ReactorComponent reflector(int maxPulses) {
        return new Spec(
                Kind.REFLECTOR,
                0,
                0,
                0,
                0,
                Math.max(0, maxPulses),
                "",
                0,
                0,
                1.0F,
                0,
                0,
                0,
                0,
                0,
                false);
    }

    /** Creates a standard or hull-drawing heat vent specification. */
    static ReactorComponent heatVent(int maxHeat, int selfVent, int hullDraw) {
        if (maxHeat <= 0 || selfVent < 0 || hullDraw < 0) {
            throw new IllegalArgumentException("Invalid heat vent specification");
        }
        return new Spec(
                Kind.HEAT_VENT,
                0,
                0,
                0,
                0,
                0,
                "",
                maxHeat,
                0,
                1.0F,
                selfVent,
                hullDraw,
                0,
                0,
                0,
                false);
    }

    /** Creates a component heat vent specification cooling adjacent parts. */
    static ReactorComponent componentHeatVent(int adjacentVent) {
        if (adjacentVent <= 0) {
            throw new IllegalArgumentException("Invalid component heat vent specification");
        }
        return new Spec(
                Kind.COMPONENT_HEAT_VENT,
                0,
                0,
                0,
                0,
                0,
                "",
                0,
                0,
                1.0F,
                0,
                0,
                adjacentVent,
                0,
                0,
                false);
    }

    /** Creates a coolant cell specification storing heat up to {@code maxHeat}. */
    static ReactorComponent coolantCell(int maxHeat) {
        if (maxHeat <= 0) {
            throw new IllegalArgumentException("Invalid coolant cell maxHeat: " + maxHeat);
        }
        return new Spec(
                Kind.COOLANT_CELL, 0, 0, 0, 0, 0, "", maxHeat, 0, 1.0F, 0, 0, 0, 0, 0, false);
    }

    /** Creates a condensator specification storing heat without adjacent exchanger transfer. */
    static ReactorComponent condensator(int maxHeat) {
        if (maxHeat <= 0) {
            throw new IllegalArgumentException("Invalid condensator maxHeat: " + maxHeat);
        }
        return new Spec(
                Kind.CONDENSATOR, 0, 0, 0, 0, 0, "", maxHeat, 0, 1.0F, 0, 0, 0, 0, 0, false);
    }

    /** Creates a heat exchanger specification balancing heat between neighbors and/or the hull. */
    static ReactorComponent heatExchanger(int maxHeat, int sideLimit, int hullLimit) {
        if (maxHeat <= 0 || sideLimit < 0 || hullLimit < 0) {
            throw new IllegalArgumentException("Invalid heat exchanger specification");
        }
        return new Spec(
                Kind.HEAT_EXCHANGER,
                0,
                0,
                0,
                0,
                0,
                "",
                maxHeat,
                0,
                1.0F,
                0,
                0,
                0,
                sideLimit,
                hullLimit,
                false);
    }

    /** Creates a reactor plating specification adding hull heat capacity and explosion damping. */
    static ReactorComponent plating(int hullHeatBonus, float explosionAttenuation) {
        if (hullHeatBonus < 0 || explosionAttenuation <= 0F || explosionAttenuation > 1F) {
            throw new IllegalArgumentException("Invalid reactor plating specification");
        }
        return new Spec(
                Kind.PLATING,
                0,
                0,
                0,
                0,
                0,
                "",
                0,
                hullHeatBonus,
                explosionAttenuation,
                0,
                0,
                0,
                0,
                0,
                false);
    }

    /** Creates a breeder / isotope enrichment rod specification. */
    static ReactorComponent breeder(
            int targetProgress, String enrichedResultId, boolean capsWithoutReplace) {
        if (targetProgress <= 0) {
            throw new IllegalArgumentException("Invalid breeder targetProgress: " + targetProgress);
        }
        return new Spec(
                Kind.BREEDER,
                0,
                0,
                0,
                0,
                targetProgress,
                enrichedResultId == null ? "" : enrichedResultId,
                0,
                0,
                1.0F,
                0,
                0,
                0,
                0,
                0,
                capsWithoutReplace);
    }

    /** Creates a stackable heating cell (heatpack) specification. */
    static ReactorComponent heatpack() {
        return new Spec(Kind.HEATPACK, 0, 0, 0, 0, 0, "", 0, 0, 1.0F, 0, 0, 0, 0, 0, false);
    }

    /** Immutable value implementation backing the factory helpers. */
    record Spec(
            Kind kind,
            int fuelCells,
            double euPerPulse,
            double heatMultiplier,
            double moxHeatScale,
            int maxDurability,
            String depletedResultId,
            int maxHeat,
            int hullHeatBonus,
            float explosionAttenuation,
            int selfVent,
            int hullDraw,
            int adjacentVent,
            int sideExchangeLimit,
            int hullExchangeLimit,
            boolean capsBreederProgressWithoutReplace)
            implements ReactorComponent {}
}
