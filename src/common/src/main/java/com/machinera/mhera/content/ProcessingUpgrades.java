package com.machinera.mhera.content;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToIntFunction;

/** Processing speed, capacity and FE throughput after fitting the four upgrade slots. */
public record ProcessingUpgrades(
        int overclockers, int transformers, int storage, Map<String, Integer> modifierCounts) {
    /** Creates an installation containing only built-in Machinera equivalents. */
    public ProcessingUpgrades(int overclockers, int transformers, int storage) {
        this(overclockers, transformers, storage, Map.of());
    }

    /** An empty upgrade inventory. */
    public static final ProcessingUpgrades NONE = new ProcessingUpgrades(0, 0, 0);

    /** Bounds upgrade counts to the capacity of four full item stacks. */
    public ProcessingUpgrades {
        modifierCounts = Map.copyOf(modifierCounts);
        overclockers = clamp(overclockers, 256);
        transformers = clamp(transformers, Math.min(4, 256 - overclockers));
        storage = clamp(storage, 256 - overclockers - transformers);
    }

    /** Reads upgrade counts from a host inventory by qualified item ID. */
    public static ProcessingUpgrades count(ToIntFunction<String> total) {
        int overclockers = total.applyAsInt(UpgradeIds.OVERCLOCKER);
        int transformers = total.applyAsInt(UpgradeIds.TRANSFORMER);
        int storage = total.applyAsInt(UpgradeIds.ENERGY_STORAGE);
        Map<String, Integer> modifiers = null;
        for (var spec : UpgradeRegistry.all()) {
            if (spec.modifier() == null
                    && spec.overclockerEquivalent() == 0
                    && spec.transformerEquivalent() == 0
                    && spec.storageEquivalent() == 0) {
                continue;
            }
            int installed = Math.max(0, total.applyAsInt(spec.itemId()));
            if (installed > 0) {
                if (spec.modifier() != null) {
                    if (modifiers == null) modifiers = new LinkedHashMap<>();
                    modifiers.put(spec.itemId(), installed);
                }
                overclockers = saturatedAdd(overclockers, installed, spec.overclockerEquivalent());
                transformers = saturatedAdd(transformers, installed, spec.transformerEquivalent());
                storage = saturatedAdd(storage, installed, spec.storageEquivalent());
            }
        }
        return new ProcessingUpgrades(
                overclockers, transformers, storage, modifiers == null ? Map.of() : modifiers);
    }

    private static int saturatedAdd(int current, int count, int weight) {
        if (weight <= 0 || count <= 0) {
            return current;
        }
        long sum = (long) current + (long) count * weight;
        return sum > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sum;
    }

    /** Whether a basic single-item electric processor accepts this upgrade type. */
    public static boolean accepts(String id) {
        if (id == null || id.isEmpty()) {
            return false;
        }
        return switch (id) {
            case UpgradeIds.OVERCLOCKER,
                    UpgradeIds.TRANSFORMER,
                    UpgradeIds.ENERGY_STORAGE,
                    UpgradeIds.EJECTOR,
                    UpgradeIds.ADVANCED_EJECTOR,
                    UpgradeIds.PULLING,
                    UpgradeIds.ADVANCED_PULLING ->
                    true;
            default -> UpgradeRegistry.isProcessingUpgrade(id);
        };
    }

    /** Combined per-tick throughput with up to four I/O upgrades. */
    public long throughput(long base) {
        if (base < 0) throw new IllegalArgumentException("Negative FE limit");
        return Math.multiplyExact(base, 1L << (2 * transformers));
    }

    /** Ordinary machine input is sized from the base cost before overclocking. */
    public long inputLimit(long basePower) {
        return throughput(Math.max(4096L, Math.multiplyExact(64L, basePower)));
    }

    /** Uses the specified machine's original duration, drain and buffer reserve. */
    public Stats stats(int baseDuration, int baseEnergy, int reserve, int tier) {
        if (baseEnergy < 0 || baseDuration < 0 || reserve < 0)
            throw new IllegalArgumentException("Invalid processing specification");
        if (overclockers > 92) return stalled(reserve, tier);
        double precise = Math.max(1, baseDuration) * Math.pow(0.7, overclockers);
        double operationCount = Math.max(1, Math.ceil(1 / precise));
        double power = baseEnergy * Math.pow(1.6, overclockers);
        if (operationCount > Integer.MAX_VALUE || power > Integer.MAX_VALUE)
            return stalled(reserve, tier);
        int operations = (int) operationCount;
        int duration = Math.max(1, (int) Math.round(precise * operations));
        int energy = (int) Math.round(power);
        long capacity =
                Math.addExact(
                        Math.addExact((long) reserve, 40_000L * storage),
                        Math.multiplyExact((long) duration, energy));
        if (capacity > Integer.MAX_VALUE) return stalled(reserve, tier);
        return new Stats(duration, energy, (int) capacity, operations, tier + transformers);
    }

    private Stats stalled(int reserve, int tier) {
        // Retain the inventory and paid progress. This host cannot represent that batch.
        return new Stats(1, Integer.MAX_VALUE, Math.max(1, reserve), 0, tier);
    }

    /**
     * Computes operating statistics and applies any registered {@link UpgradeRegistry} custom
     * modifiers present in {@code total}.
     */
    public Stats stats(
            int baseDuration, int baseEnergy, int reserve, int tier, ToIntFunction<String> total) {
        Stats base = stats(baseDuration, baseEnergy, reserve, tier);
        if (!base.operable()) return base;
        return UpgradeRegistry.applyModifiers(base, total, baseDuration, baseEnergy, reserve, tier);
    }

    /**
     * Applies the modifier counts captured by {@link #count}, without keeping the host inventory
     * alive.
     */
    public Stats installedStats(int baseDuration, int baseEnergy, int reserve, int tier) {
        if (modifierCounts.isEmpty()) return stats(baseDuration, baseEnergy, reserve, tier);
        return stats(
                baseDuration, baseEnergy, reserve, tier, id -> modifierCounts.getOrDefault(id, 0));
    }

    /** Convert paid progress from an old operating length to a new operating length. */
    public static int progress(int oldProgress, int oldDuration, int newDuration) {
        if (oldProgress <= 0 || oldDuration <= 0) return 0;
        return Math.min(
                newDuration - 1,
                (int) Math.floor((double) oldProgress / oldDuration * newDuration + 0.1));
    }

    /** Maximum number of items one installed route may transfer on each eligible face. */
    public static int transferLimit(int count) {
        return count <= 0 ? 0 : 1 << (2 * Math.min(4, count - 1));
    }

    /** Current operation duration, EU/t, EU buffer, maximum batch size and FE throughput. */
    public record Stats(int duration, int energyPerTick, int capacity, int operations, int tier) {
        /**
         * An impossible upgrade configuration pauses the machine until the owner removes modules.
         */
        public boolean operable() {
            return operations > 0;
        }
    }

    private static int clamp(int count, int max) {
        return Math.max(0, Math.min(max, count));
    }
}
