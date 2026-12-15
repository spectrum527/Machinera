package com.machinera.mhera.reactor;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry mapping item identifiers (bare {@code mhera} paths or full {@code ns:path}
 * IDs) to {@link ReactorComponent} behavior specs for {@link ElectricReactor}.
 */
public final class ReactorComponentRegistry {
    private static final Map<String, ReactorComponent> BUILTIN = buildBuiltin();
    private static final Map<String, ReactorComponent> ADDONS = new ConcurrentHashMap<>();
    private static final Set<String> DEPLETED_OUTPUTS = ConcurrentHashMap.newKeySet();

    static {
        for (var component : BUILTIN.values()) {
            String result = component.depletedResultId();
            if (result != null && !result.isEmpty()) {
                DEPLETED_OUTPUTS.add(normalizeKey(result));
            }
        }
    }

    private ReactorComponentRegistry() {}

    /**
     * Registers an addon reactor component for {@code itemId}. Both bare {@code mhera} paths and
     * full {@code namespace:path} identifiers are accepted.
     */
    public static void register(String itemId, ReactorComponent component) {
        Objects.requireNonNull(component, "component");
        String key = normalizeKey(itemId);
        if (key.isEmpty()) {
            throw new IllegalArgumentException("Reactor component itemId must not be blank");
        }
        ExtensionRegistration.put(ADDONS, key, component);
        String result = component.depletedResultId();
        if (result != null && !result.isEmpty()) {
            String output = normalizeKey(result);
            if (DEPLETED_OUTPUTS.add(output))
                ExtensionRegistration.onFailure(() -> DEPLETED_OUTPUTS.remove(output));
        }
    }

    /** Returns the registered component for {@code itemId}, or {@code null} if unknown. */
    public static ReactorComponent get(String itemId) {
        String key = normalizeKey(itemId);
        if (key.isEmpty()) return null;
        ReactorComponent addon = ADDONS.get(key);
        return addon != null ? addon : BUILTIN.get(key);
    }

    /** Returns whether {@code itemId} is registered as a valid reactor grid component. */
    public static boolean isRegistered(String itemId) {
        return get(itemId) != null;
    }

    /**
     * Returns whether {@code itemId} is the depleted or enriched output of any registered fuel rod
     * or breeder (used by reactor automation to know which items may be extracted).
     */
    public static boolean isDepletedOutput(String itemId) {
        String key = normalizeKey(itemId);
        return !key.isEmpty() && DEPLETED_OUTPUTS.contains(key);
    }

    /** Returns an unmodifiable snapshot of all built-in and addon reactor components. */
    public static Map<String, ReactorComponent> all() {
        var merged = new LinkedHashMap<String, ReactorComponent>(BUILTIN);
        merged.putAll(ADDONS);
        return Collections.unmodifiableMap(merged);
    }

    /**
     * Normalizes {@code mhera:foo} to {@code foo} while keeping external {@code ns:path} intact.
     */
    public static String normalizeKey(String itemId) {
        if (itemId == null) return "";
        String trimmed = itemId.trim();
        if (trimmed.isEmpty()) return "";
        return trimmed.startsWith("mhera:") ? trimmed.substring("mhera:".length()) : trimmed;
    }

    /** Clears addon reactor components; intended strictly for isolated unit tests. */
    public static void clearAddonsForTest() {
        ADDONS.clear();
        DEPLETED_OUTPUTS.clear();
        for (var component : BUILTIN.values()) {
            String result = component.depletedResultId();
            if (result != null && !result.isEmpty()) {
                DEPLETED_OUTPUTS.add(normalizeKey(result));
            }
        }
    }

    private static Map<String, ReactorComponent> buildBuiltin() {
        var map = new LinkedHashMap<String, ReactorComponent>();
        // Fuel rods
        map.put(
                "uranium_fuel_rod",
                ReactorComponent.fuelRod(1, 20_000, 20.0, 2.0, 0.0, "depleted_uranium_fuel_rod"));
        map.put(
                "dual_uranium_fuel_rod",
                ReactorComponent.fuelRod(
                        2, 20_000, 20.0, 2.0, 0.0, "depleted_dual_uranium_fuel_rod"));
        map.put(
                "quad_uranium_fuel_rod",
                ReactorComponent.fuelRod(
                        4, 20_000, 20.0, 2.0, 0.0, "depleted_quad_uranium_fuel_rod"));
        map.put(
                "mox_fuel_rod",
                ReactorComponent.fuelRod(1, 10_000, 20.0, 2.0, 4.0, "depleted_mox_fuel_rod"));
        map.put(
                "dual_mox_fuel_rod",
                ReactorComponent.fuelRod(2, 10_000, 20.0, 2.0, 4.0, "depleted_dual_mox_fuel_rod"));
        map.put(
                "quad_mox_fuel_rod",
                ReactorComponent.fuelRod(4, 10_000, 20.0, 2.0, 4.0, "depleted_quad_mox_fuel_rod"));

        // Neutron reflectors
        map.put("neutron_reflector", ReactorComponent.reflector(30_000));
        map.put("thick_neutron_reflector", ReactorComponent.reflector(120_000));
        map.put("iridium_neutron_reflector", ReactorComponent.reflector(0));

        // Breeders
        map.put(
                "depleted_isotope_fuel_rod",
                ReactorComponent.breeder(10_000, "re_enriched_uranium", false));
        map.put("lithium_fuel_rod", ReactorComponent.breeder(9_999, "", true));

        // Heat vents
        map.put("heat_vent", ReactorComponent.heatVent(1_000, 6, 0));
        map.put("advanced_heat_vent", ReactorComponent.heatVent(1_000, 12, 0));
        map.put("reactor_heat_vent", ReactorComponent.heatVent(1_000, 5, 5));
        map.put("overclocked_heat_vent", ReactorComponent.heatVent(1_000, 20, 36));
        map.put("component_heat_vent", ReactorComponent.componentHeatVent(4));

        // Coolant cells & condensators
        map.put("reactor_coolant_cell", ReactorComponent.coolantCell(10_000));
        map.put("triple_reactor_coolant_cell", ReactorComponent.coolantCell(30_000));
        map.put("sextuple_reactor_coolant_cell", ReactorComponent.coolantCell(60_000));
        map.put("rsh_condensator", ReactorComponent.condensator(20_000));
        map.put("lzh_condensator", ReactorComponent.condensator(100_000));

        // Heat exchangers
        map.put("heat_exchanger", ReactorComponent.heatExchanger(2_500, 12, 4));
        map.put("advanced_heat_exchanger", ReactorComponent.heatExchanger(10_000, 24, 8));
        map.put("component_heat_exchanger", ReactorComponent.heatExchanger(5_000, 36, 0));
        map.put("reactor_heat_exchanger", ReactorComponent.heatExchanger(5_000, 0, 72));

        // Plating
        map.put("reactor_plating", ReactorComponent.plating(1_000, 0.95F));
        map.put("reactor_heat_plating", ReactorComponent.plating(2_000, 0.99F));
        map.put("containment_reactor_plating", ReactorComponent.plating(500, 0.90F));

        // Heatpack
        map.put("heatpack", ReactorComponent.heatpack());

        return Map.copyOf(map);
    }
}
