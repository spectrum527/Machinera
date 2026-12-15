package com.machinera.mhera.content;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Measured effects of exposed inventory items in Machinera's fictional radiation system. */
public final class RadiationRules {
    /** Native status duration in game ticks and the in-game effect amplifier. */
    public record Dose(int duration, int amplifier) {}

    private static final Map<String, Dose> EXPOSURES = load();
    private static final Map<String, Dose> ADDON_EXPOSURES = new ConcurrentHashMap<>();

    private RadiationRules() {}

    /**
     * Registers or overrides a radiation exposure dose for {@code itemId} (accepts full {@code
     * ns:path} IDs or bare {@code mhera} paths).
     */
    public static void registerExposure(String itemId, int durationTicks, int amplifier) {
        if (itemId == null || itemId.isBlank() || durationTicks <= 0 || amplifier < 0) {
            throw new IllegalArgumentException(
                    "Invalid radiation exposure: itemId="
                            + itemId
                            + ", durationTicks="
                            + durationTicks
                            + ", amplifier="
                            + amplifier);
        }
        String key = normalizeKey(itemId);
        ExtensionRegistration.put(ADDON_EXPOSURES, key, new Dose(durationTicks, amplifier));
    }

    /** Clears addon radiation exposures; intended strictly for isolated unit tests. */
    public static void clearAddonsForTest() {
        ADDON_EXPOSURES.clear();
    }

    private static String normalizeKey(String id) {
        if (id == null) return "";
        String trimmed = id.trim();
        return trimmed.startsWith("mhera:") ? trimmed.substring("mhera:".length()) : trimmed;
    }

    private static Map<String, Dose> load() {
        Map<String, Dose> result = new HashMap<>();
        for (String row : IndustrialMaterials.rows("radioactive-items.tsv")) {
            var fields = row.split("\t");
            result.put(
                    fields[0], new Dose(Integer.parseInt(fields[1]), Integer.parseInt(fields[2])));
        }
        return Map.copyOf(result);
    }

    /** Effect from one unshielded item, or null for material with no measured exposure. */
    public static Dose exposure(String id) {
        if (id == null || id.isEmpty()) return null;
        String key = normalizeKey(id);
        Dose addon = ADDON_EXPOSURES.get(key);
        return addon != null ? addon : EXPOSURES.get(key);
    }

    /** Whether the item is eligible for the shielding container. */
    public static boolean isRadioactive(String id) {
        return exposure(id) != null;
    }

    /** Damage per successful status pulse; measured low doses cause half a point. */
    public static float damage(int amplifier) {
        return 0.5F + Math.max(0, amplifier) / 100;
    }

    /** The game schedules radiation pulses more often for higher effect levels. */
    public static boolean damageTick(int ticks, int amplifier) {
        return ticks % Math.max(1, 25 >> Math.max(0, Math.min(5, amplifier))) == 0;
    }
}
