package com.machinera.mhera.industrial;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Fixed-volume packaging for the Fluid/Solid Canning Machine and Fluid Bottling Machine only. Never
 * attaches capabilities to foreign items. Install a complete list per owner during setup and after
 * each recipe reload, and pass an empty list to withdraw it.
 */
public final class ContainerFillingProvider {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Map<String, List<Mapping>> OWNERS = new LinkedHashMap<>();
    private static volatile Index active = new Index(List.of(), Map.of(), Map.of());

    private ContainerFillingProvider() {}

    /** One unmodified empty item plus exactly the specified mB makes one unmodified filled item. */
    public record Mapping(
            String empty, String filled, String fluid, int amountMb, boolean reversible) {
        /** Requires exact registry names and a volume within the 8,000 mB workshop tank. */
        public Mapping {
            checkId(empty);
            checkId(filled);
            checkId(fluid);
            if (empty.equals(filled) || amountMb <= 0 || amountMb > 8000) {
                throw new IllegalArgumentException("Invalid packaging for " + filled);
            }
        }

        /** Tests a simulated fill (available liquid) or drain (free space and current fluid). */
        public boolean accepts(boolean filling, String tankFluid, int availableMb) {
            return availableMb >= amountMb
                    && (filling
                            ? fluid.equals(tankFluid)
                            : reversible && (tankFluid.isEmpty() || fluid.equals(tankFluid)));
        }
    }

    private record Index(
            List<Mapping> entries,
            Map<String, Map<String, Mapping>> fills,
            Map<String, Mapping> drains) {}

    private static void checkId(String id) {
        if (id == null
                || !ID.matcher(id).matches()
                || "minecraft:air".equals(id)
                || "minecraft:empty".equals(id)) {
            throw new IllegalArgumentException("Expected a registry identifier, got " + id);
        }
    }

    /**
     * Atomically replaces one owner's mappings, rejecting ambiguous pairs without changing the live
     * table.
     */
    public static synchronized void replace(String owner, List<Mapping> mappings) {
        checkId(owner);
        var next = new LinkedHashMap<>(OWNERS);
        if (mappings.isEmpty()) next.remove(owner);
        else next.put(owner, List.copyOf(mappings));
        var entries = next.values().stream().flatMap(List::stream).toList();
        var fills = new HashMap<String, Map<String, Mapping>>();
        var drains = new HashMap<String, Mapping>();
        for (var mapping : entries) {
            var fluids = fills.computeIfAbsent(mapping.empty(), ignored -> new HashMap<>());
            if (fluids.putIfAbsent(mapping.fluid(), mapping) != null
                    || drains.putIfAbsent(mapping.filled(), mapping) != null) {
                throw new IllegalArgumentException("Ambiguous packaging for " + mapping);
            }
        }
        if (ExtensionRegistration.active()) {
            var previous = OWNERS.getOrDefault(owner, List.of());
            ExtensionRegistration.onFailure(() -> replace(owner, previous));
        }
        OWNERS.clear();
        OWNERS.putAll(next);
        active = new Index(entries, fills, drains);
    }

    /** Returns the immutable recipe list used by machine execution and recipe viewers. */
    public static List<Mapping> mappings() {
        return active.entries();
    }

    /** Whether an item has any filling recipe, even before a tank receives fluid. */
    public static boolean canFill(String item) {
        return active.fills().containsKey(item);
    }

    /**
     * Returns null only for native handling. A matching mapping with insufficient liquid, room or
     * incompatible output fluid must wait instead of attempting a partial native transfer.
     */
    public static Mapping lookup(String item, boolean filling, String tankFluid) {
        var index = active;
        return filling
                ? index.fills().getOrDefault(item, Map.of()).get(tankFluid)
                : index.drains().get(item);
    }
}
