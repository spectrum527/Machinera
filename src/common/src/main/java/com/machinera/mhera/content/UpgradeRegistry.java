package com.machinera.mhera.content;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;

/**
 * Thread-safe upgrade SPI allowing addons to register custom machine upgrades and inject stat
 * modifiers into {@link ProcessingUpgrades}.
 */
public final class UpgradeRegistry {
    /** Custom stat modifier invoked after base {@link ProcessingUpgrades} calculations. */
    @FunctionalInterface
    public interface UpgradeModifier {
        /**
         * Adjusts machine operating statistics for {@code count} installed instances of this
         * upgrade.
         */
        ProcessingUpgrades.Stats apply(
                ProcessingUpgrades.Stats current,
                int count,
                int baseDuration,
                int baseEnergy,
                int reserve,
                int baseTier);
    }

    /**
     * Registration record for an addon upgrade item.
     *
     * @param itemId full namespaced item ID (bare paths default to {@code mhera:})
     * @param processingCompatible whether standard electric processing machines may accept this
     *     upgrade in their upgrade slots
     * @param overclockerEquivalent number of equivalent overclocker upgrades contributed per item
     * @param transformerEquivalent number of equivalent transformer upgrades contributed per item
     * @param storageEquivalent number of equivalent energy storage upgrades contributed per item
     * @param modifier optional custom stat modifier (may be {@code null})
     */
    public record UpgradeSpec(
            String itemId,
            boolean processingCompatible,
            int overclockerEquivalent,
            int transformerEquivalent,
            int storageEquivalent,
            UpgradeModifier modifier) {
        public UpgradeSpec {
            if (itemId == null || itemId.isBlank()) {
                throw new IllegalArgumentException("itemId must not be blank");
            }
            itemId = itemId.contains(":") ? itemId : "mhera:" + itemId;
            if (overclockerEquivalent < 0 || transformerEquivalent < 0 || storageEquivalent < 0) {
                throw new IllegalArgumentException("Upgrade equivalents must be >= 0");
            }
        }
    }

    private static final ConcurrentHashMap<String, UpgradeSpec> ADDONS = new ConcurrentHashMap<>();

    private UpgradeRegistry() {}

    private static String normalizeId(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return "";
        }
        return itemId.contains(":") ? itemId : "mhera:" + itemId;
    }

    /** Registers or updates a custom addon upgrade specification. */
    public static void register(UpgradeSpec spec) {
        Objects.requireNonNull(spec, "spec");
        if (UpgradeIds.ALL_BUILTIN_IDS.contains(spec.itemId())) {
            throw new IllegalArgumentException(
                    "Cannot override built-in upgrade: " + spec.itemId());
        }
        ExtensionRegistration.put(ADDONS, spec.itemId(), spec);
    }

    /** Convenience overload registering a custom upgrade with a stat modifier. */
    public static void register(
            String itemId, boolean processingCompatible, UpgradeModifier modifier) {
        register(new UpgradeSpec(itemId, processingCompatible, 0, 0, 0, modifier));
    }

    /** Looks up a registered addon upgrade specification by item ID, or {@code null}. */
    public static UpgradeSpec get(String itemId) {
        String key = normalizeId(itemId);
        return key.isEmpty() ? null : ADDONS.get(key);
    }

    /** Whether {@code itemId} is a built-in upgrade or registered addon upgrade. */
    public static boolean isRegistered(String itemId) {
        String key = normalizeId(itemId);
        return !key.isEmpty()
                && (UpgradeIds.ALL_BUILTIN_IDS.contains(key) || ADDONS.containsKey(key));
    }

    /** Whether {@code itemId} is an addon upgrade accepted by basic processing machines. */
    public static boolean isProcessingUpgrade(String itemId) {
        UpgradeSpec spec = get(itemId);
        return spec != null && spec.processingCompatible();
    }

    /** Returns an immutable snapshot of all addon upgrade specifications. */
    public static Collection<UpgradeSpec> all() {
        return List.copyOf(ADDONS.values());
    }

    /** Applies all registered addon {@link UpgradeModifier}s whose upgrade count is positive. */
    public static ProcessingUpgrades.Stats applyModifiers(
            ProcessingUpgrades.Stats baseStats,
            ToIntFunction<String> counter,
            int baseDuration,
            int baseEnergy,
            int reserve,
            int baseTier) {
        Objects.requireNonNull(baseStats, "baseStats");
        if (counter == null || ADDONS.isEmpty()) {
            return baseStats;
        }
        ProcessingUpgrades.Stats current = baseStats;
        for (UpgradeSpec spec : ADDONS.values()) {
            UpgradeModifier modifier = spec.modifier();
            if (modifier == null) {
                continue;
            }
            int count = counter.applyAsInt(spec.itemId());
            if (count > 0) {
                ProcessingUpgrades.Stats next =
                        modifier.apply(current, count, baseDuration, baseEnergy, reserve, baseTier);
                if (next != null) {
                    current = sanitize(next);
                }
            }
        }
        return current;
    }

    private static ProcessingUpgrades.Stats sanitize(ProcessingUpgrades.Stats candidate) {
        return new ProcessingUpgrades.Stats(
                Math.max(1, candidate.duration()),
                Math.max(0, candidate.energyPerTick()),
                Math.max(candidate.energyPerTick(), Math.max(0, candidate.capacity())),
                Math.max(1, candidate.operations()),
                Math.max(1, candidate.tier()));
    }

    /** Clears addon upgrade registrations; intended strictly for isolated unit tests. */
    public static void clearAddonsForTest() {
        ADDONS.clear();
    }
}
