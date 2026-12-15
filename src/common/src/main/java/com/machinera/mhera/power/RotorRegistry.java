package com.machinera.mhera.power;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe registry of wind and water kinetic rotors shared by kinetic generation, wear
 * calculations, sweep clearance, tooltips, and client rotor renderers.
 */
public final class RotorRegistry {
    private static final int BUILTIN_MAX_NETWORK_ID = 5;
    private static final Map<String, RotorSpec> BUILTIN_BY_ITEM = new LinkedHashMap<>();
    private static final Map<Integer, RotorSpec> BUILTIN_BY_NET_ID = new LinkedHashMap<>();
    private static final Map<String, Integer> BUILTIN_NET_IDS = new LinkedHashMap<>();

    private static final ConcurrentHashMap<String, RotorSpec> ADDON_BY_ITEM =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, RotorSpec> ADDON_BY_NET_ID =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Integer> ADDON_NET_IDS =
            new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_NET_ID = new AtomicInteger(BUILTIN_MAX_NETWORK_ID + 1);

    static {
        registerBuiltin(
                1,
                new RotorSpec(
                        "mhera:wooden_rotor",
                        70,
                        5,
                        4,
                        9,
                        10_800,
                        60,
                        false,
                        "mhera:textures/items/rotor/wood_rotor_model.png"));
        registerBuiltin(
                2,
                new RotorSpec(
                        "mhera:bronze_rotor",
                        100,
                        7,
                        4,
                        10,
                        86_400,
                        75,
                        true,
                        "mhera:textures/items/rotor/bronze_rotor_model.png"));
        registerBuiltin(
                3,
                new RotorSpec(
                        "mhera:iron_rotor",
                        100,
                        7,
                        4,
                        10,
                        86_400,
                        75,
                        true,
                        "mhera:textures/items/rotor/iron_rotor_model.png"));
        registerBuiltin(
                4,
                new RotorSpec(
                        "mhera:steel_rotor",
                        120,
                        9,
                        6,
                        11,
                        172_800,
                        90,
                        true,
                        "mhera:textures/items/rotor/steel_rotor_model.png"));
        registerBuiltin(
                5,
                new RotorSpec(
                        "mhera:carbon_rotor",
                        150,
                        11,
                        8,
                        12,
                        604_800,
                        110,
                        true,
                        "mhera:textures/items/rotor/carbon_rotor_model.png"));
    }

    private RotorRegistry() {}

    private static void registerBuiltin(int networkId, RotorSpec spec) {
        BUILTIN_BY_ITEM.put(spec.itemId(), spec);
        BUILTIN_BY_NET_ID.put(networkId, spec);
        BUILTIN_NET_IDS.put(spec.itemId(), networkId);
    }

    private static String normalizeId(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return "";
        }
        return itemId.contains(":") ? itemId : "mhera:" + itemId;
    }

    /**
     * Registers an addon kinetic rotor specification and returns its assigned positive network ID.
     * Re-registering the same item ID updates its specification while preserving its network ID.
     */
    public static synchronized int register(RotorSpec spec) {
        Objects.requireNonNull(spec, "spec");
        String id = spec.itemId();
        Integer builtinId = BUILTIN_NET_IDS.get(id);
        if (builtinId != null) {
            throw new IllegalArgumentException("Cannot override built-in rotor: " + id);
        }
        Integer existing = ADDON_NET_IDS.get(id);
        int netId = existing != null ? existing : NEXT_NET_ID.getAndIncrement();
        if (existing == null) {
            ExtensionRegistration.onFailure(() -> NEXT_NET_ID.compareAndSet(netId + 1, netId));
            ExtensionRegistration.put(ADDON_NET_IDS, id, netId);
        }
        ExtensionRegistration.put(ADDON_BY_ITEM, id, spec);
        ExtensionRegistration.put(ADDON_BY_NET_ID, netId, spec);
        return netId;
    }

    /** Looks up a rotor specification by item ID (full {@code ns:path} or bare {@code mhera}). */
    public static RotorSpec get(String itemId) {
        String key = normalizeId(itemId);
        if (key.isEmpty()) {
            return null;
        }
        RotorSpec builtin = BUILTIN_BY_ITEM.get(key);
        return builtin != null ? builtin : ADDON_BY_ITEM.get(key);
    }

    /** Looks up a rotor specification by its compact network sync ID, or {@code null}. */
    public static RotorSpec byNetworkId(int networkId) {
        if (networkId <= 0) {
            return null;
        }
        RotorSpec builtin = BUILTIN_BY_NET_ID.get(networkId);
        return builtin != null ? builtin : ADDON_BY_NET_ID.get(networkId);
    }

    /** Returns the positive network sync ID for an item ID, or 0 if not a registered rotor. */
    public static int networkId(String itemId) {
        String key = normalizeId(itemId);
        if (key.isEmpty()) {
            return 0;
        }
        Integer builtin = BUILTIN_NET_IDS.get(key);
        if (builtin != null) {
            return builtin;
        }
        return ADDON_NET_IDS.getOrDefault(key, 0);
    }

    /**
     * Resolves an update on this side. Only built-in numeric IDs are stable across installations.
     */
    public static int resolveVisual(String itemId, int legacyId) {
        if (itemId != null && !itemId.isEmpty()) return networkId(itemId);
        return BUILTIN_BY_NET_ID.containsKey(legacyId) ? legacyId : 0;
    }

    /** Whether the given item ID is a registered wind/water rotor. */
    public static boolean isRegistered(String itemId) {
        return get(itemId) != null;
    }

    /** Whether the given item ID is a registered rotor allowed in Water Kinetic Generators. */
    public static boolean isWaterAllowed(String itemId) {
        RotorSpec spec = get(itemId);
        return spec != null && spec.waterAllowed();
    }

    /** Returns an immutable snapshot of all built-in and addon rotor specifications. */
    public static Collection<RotorSpec> all() {
        var result = new LinkedHashMap<String, RotorSpec>(BUILTIN_BY_ITEM);
        result.putAll(ADDON_BY_ITEM);
        return List.copyOf(result.values());
    }

    /** Returns a map of every registered rotor item ID to its rating percentage. */
    public static Map<String, Integer> ratings() {
        var map = new LinkedHashMap<String, Integer>();
        for (var entry : BUILTIN_BY_ITEM.entrySet()) {
            map.put(entry.getKey(), entry.getValue().rating());
        }
        for (var entry : ADDON_BY_ITEM.entrySet()) {
            map.put(entry.getKey(), entry.getValue().rating());
        }
        return Map.copyOf(map);
    }

    /** Clears addon rotor registrations; intended strictly for isolated unit tests. */
    public static void clearAddonsForTest() {
        ADDON_BY_ITEM.clear();
        ADDON_BY_NET_ID.clear();
        ADDON_NET_IDS.clear();
        NEXT_NET_ID.set(BUILTIN_MAX_NETWORK_ID + 1);
    }
}
