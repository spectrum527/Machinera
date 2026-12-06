package com.machinera.mhera.content;

import java.util.function.ToIntFunction;

/** Processing speed, capacity and packet tier after fitting the four upgrade slots. */
public record ProcessingUpgrades(int overclockers, int transformers, int storage) {
    /** An empty upgrade inventory. */
    public static final ProcessingUpgrades NONE = new ProcessingUpgrades(0, 0, 0);

    /** Bounds upgrade counts to the capacity of four full item stacks. */
    public ProcessingUpgrades {
        overclockers = clamp(overclockers, 256);
        transformers = clamp(transformers, 256 - overclockers);
        storage = clamp(storage, 256 - overclockers - transformers);
    }

    /** Reads upgrade counts from a host inventory by qualified item ID. */
    public static ProcessingUpgrades count(ToIntFunction<String> total) {
        int overclockers = total.applyAsInt(UpgradeIds.OVERCLOCKER);
        int transformers = total.applyAsInt(UpgradeIds.TRANSFORMER);
        int storage = total.applyAsInt(UpgradeIds.ENERGY_STORAGE);
        for (var spec : UpgradeRegistry.all()) {
            if (spec.overclockerEquivalent() == 0
                    && spec.transformerEquivalent() == 0
                    && spec.storageEquivalent() == 0) {
                continue;
            }
            int installed = Math.max(0, total.applyAsInt(spec.itemId()));
            if (installed > 0) {
                overclockers = saturatedAdd(overclockers, installed, spec.overclockerEquivalent());
                transformers = saturatedAdd(transformers, installed, spec.transformerEquivalent());
                storage = saturatedAdd(storage, installed, spec.storageEquivalent());
            }
        }
        return new ProcessingUpgrades(overclockers, transformers, storage);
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

    /** Uses the specified machine's original duration, drain and buffer reserve. */
    public Stats stats(int baseDuration, int baseEnergy, int reserve, int tier) {
        double precise = baseDuration * Math.pow(0.7, overclockers);
        int operations = Math.max(1, (int) Math.min(Integer.MAX_VALUE, Math.ceil(1 / precise)));
        int duration = Math.max(1, (int) Math.round(precise * operations));
        int energy =
                (int)
                        Math.min(
                                Integer.MAX_VALUE,
                                Math.round(baseEnergy * Math.pow(1.6, overclockers)));
        int capacity =
                (int)
                        Math.min(
                                Integer.MAX_VALUE,
                                reserve + 10_000L * storage + (long) duration * energy);
        return new Stats(duration, energy, capacity, operations, tier + transformers);
    }

    /**
     * Computes operating statistics and applies any registered {@link UpgradeRegistry} custom
     * modifiers present in {@code total}.
     */
    public Stats stats(
            int baseDuration, int baseEnergy, int reserve, int tier, ToIntFunction<String> total) {
        Stats base = stats(baseDuration, baseEnergy, reserve, tier);
        return UpgradeRegistry.applyModifiers(base, total, baseDuration, baseEnergy, reserve, tier);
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

    /** Current operation duration, EU/t, EU buffer, maximum batch size and packet tier. */
    public record Stats(int duration, int energyPerTick, int capacity, int operations, int tier) {}

    private static int clamp(int count, int max) {
        return Math.max(0, Math.min(max, count));
    }
}
