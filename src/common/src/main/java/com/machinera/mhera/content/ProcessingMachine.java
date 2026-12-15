package com.machinera.mhera.content;

import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Tracks a single-input electric machine. The host owns item stacks and commits each finished job.
 */
public final class ProcessingMachine {
    private final int baseDuration;
    private final int baseEnergy;
    private final int reserve;
    private final int baseTier;
    private ProcessingUpgrades upgrades = ProcessingUpgrades.NONE;
    private ProcessingUpgrades.Stats stats;
    private int completedOperations;
    private double energy;
    private int progress;
    private String recipeKey = "";
    private boolean active;
    private boolean blocked;

    /** Constructs a processor for an unqualified Machinera registry path. */
    public ProcessingMachine(String machinePath) {
        switch (machinePath) {
            case "macerator", "compressor", "extractor" -> {
                baseDuration = 300;
                baseEnergy = 8;
                reserve = 2400;
            }
            case "electric_furnace" -> {
                baseDuration = 100;
                baseEnergy = 12;
                reserve = 1200;
            }
            default ->
                    throw new IllegalArgumentException(
                            "Unknown electric processor: " + machinePath);
        }
        baseTier = 1;
        stats = upgrades.stats(baseDuration, baseEnergy, reserve, baseTier);
    }

    /**
     * Constructs a custom electric processor with explicit base operation duration, energy draw per
     * tick, internal reserve capacity, and base voltage tier.
     */
    public ProcessingMachine(int baseDuration, int baseEnergy, int reserve, int baseTier) {
        if (baseDuration < 1 || baseEnergy < 1 || reserve < 1 || baseTier < 1) {
            throw new IllegalArgumentException(
                    "Invalid processing machine parameters: duration="
                            + baseDuration
                            + ", energy="
                            + baseEnergy
                            + ", reserve="
                            + reserve
                            + ", tier="
                            + baseTier);
        }
        this.baseDuration = baseDuration;
        this.baseEnergy = baseEnergy;
        this.reserve = reserve;
        this.baseTier = baseTier;
        this.stats = upgrades.stats(baseDuration, baseEnergy, reserve, baseTier);
    }

    /** Recalculates speed, throughput and FE capacity while retaining the paid progress ratio. */
    public boolean setUpgrades(ProcessingUpgrades installed) {
        if (upgrades.equals(installed) && installed.modifierCounts().isEmpty()) {
            blocked = false;
            return false;
        }
        var next = installed.installedStats(baseDuration, baseEnergy, reserve, baseTier);
        if (!next.operable()) {
            blocked = true;
            return false;
        }
        blocked = false;
        if (upgrades.equals(installed) && stats.equals(next)) return false;
        int oldDuration = stats.duration();
        upgrades = installed;
        stats = next;
        progress = ProcessingUpgrades.progress(progress, oldDuration, stats.duration());
        return true;
    }

    /** Combined input allowance in FE/t across all accessible sides. */
    public long inputLimit() {
        return upgrades.inputLimit(baseEnergy);
    }

    /** Supplies the current operation parameters to the inventory and EU host. */
    public ProcessingUpgrades.Stats stats() {
        return stats;
    }

    /** Number of operations authorized by the current successful tick. */
    public int completedOperations() {
        return completedOperations;
    }

    /** One weighted output stack count entry for probabilistic processing recipes (e.g. ores). */
    public record WeightedCount(int count, int weight) {
        /** Requires a positive stack count and positive selection weight. */
        public WeightedCount {
            if (count < 1 || weight < 1) {
                throw new IllegalArgumentException("Invalid weighted count");
            }
        }
    }

    /** One recipe. The host supplies the current smelting recipe for an electric furnace. */
    public record Recipe(
            String input,
            int inputCount,
            String output,
            int outputCount,
            java.util.List<WeightedCount> weightedCounts) {
        /** Requires an identifiable input and output with positive stack counts. */
        public Recipe {
            Objects.requireNonNull(input);
            Objects.requireNonNull(output);
            weightedCounts =
                    weightedCounts == null
                            ? java.util.List.of()
                            : java.util.List.copyOf(weightedCounts);
            if (input.isEmpty() || output.isEmpty() || inputCount < 1 || outputCount < 1) {
                throw new IllegalArgumentException("Invalid processing recipe");
            }
        }

        /** Deterministic single-output recipe without weighted count distribution. */
        public Recipe(String input, int inputCount, String output, int outputCount) {
            this(input, inputCount, output, outputCount, java.util.List.of());
        }

        /** Maximum output count one operation can produce (used for safe output-slot checks). */
        public int maxOutputCount() {
            int max = outputCount;
            for (var entry : weightedCounts) {
                if (entry.count() > max) {
                    max = entry.count();
                }
            }
            return max;
        }

        /** Rolls total items produced across {@code operations} completed runs. */
        public int rollOutputCount(int operations, java.util.function.IntUnaryOperator nextInt) {
            if (weightedCounts.isEmpty()) {
                return outputCount * operations;
            }
            int totalWeight = 0;
            for (var entry : weightedCounts) {
                totalWeight += entry.weight();
            }
            int produced = 0;
            for (int op = 0; op < operations; op++) {
                int roll = nextInt.applyAsInt(totalWeight);
                int chosen = outputCount;
                for (var entry : weightedCounts) {
                    roll -= entry.weight();
                    if (roll < 0) {
                        chosen = entry.count();
                        break;
                    }
                }
                produced += chosen;
            }
            return produced;
        }

        private String identity() {
            return input + "/" + inputCount + ">" + output + "/" + outputCount;
        }
    }

    /** Finds an intrinsic recipe, or returns null if the input has no recipe on this machine. */
    public static Recipe recipe(String machinePath, String fullInputId) {
        return ProcessingRecipes.BUILTIN.find(machinePath, fullInputId, null);
    }

    /**
     * Resolves tag ingredients against the host's current datapack when a predicate is supplied.
     */
    public static Recipe recipe(
            String machinePath, String fullInputId, Predicate<String> matchesTag) {
        return ProcessingRecipes.BUILTIN.find(machinePath, fullInputId, matchesTag);
    }

    /**
     * Returns all active recipes registered for {@code machinePath} (built-in, addon, and
     * filtered).
     */
    public static java.util.List<Recipe> allRecipes(String machinePath) {
        return ProcessingRecipes.BUILTIN.all(machinePath);
    }

    /**
     * Registers a static addon recipe for {@code machinePath} (visible to execution and JEI/EMI).
     */
    public static void registerAddon(String machinePath, Recipe recipe) {
        ProcessingRecipes.BUILTIN.registerAddon(machinePath, recipe);
    }

    /** Registers static addon recipes for {@code machinePath}. */
    public static void registerAddon(String machinePath, List<Recipe> recipes) {
        if (recipes == null) return;
        for (var recipe : recipes) {
            if (recipe != null) {
                ProcessingRecipes.BUILTIN.registerAddon(machinePath, recipe);
            }
        }
    }

    /**
     * Replaces all dynamic recipes owned by {@code ownerId} for {@code machinePath} (e.g. on
     * datapack reload) without disturbing other addons or static registrations.
     */
    public static void replaceDynamicRecipes(
            String ownerId, String machinePath, List<Recipe> recipes) {
        ProcessingRecipes.BUILTIN.replaceDynamic(ownerId, machinePath, recipes);
    }

    /** Clears all dynamic recipes previously registered under {@code ownerId}. */
    public static void clearDynamicRecipes(String ownerId) {
        ProcessingRecipes.BUILTIN.clearDynamic(ownerId);
    }

    /**
     * Registers a global recipe filter evaluated for both execution and recipe viewers. Return
     * {@code true} to keep/allow the recipe or {@code false} to suppress it.
     */
    public static void registerRecipeFilter(BiPredicate<String, Recipe> filter) {
        ProcessingRecipes.BUILTIN.registerFilter(filter);
    }

    /** Clears addon recipe and filter registrations; intended strictly for isolated unit tests. */
    public static void clearAddonRegistrationsForTest() {
        ProcessingRecipes.BUILTIN.clearAddonsForTest();
    }

    /**
     * Evaluates {@code matchesTag} against {@code tag} and standard cross-loader tag aliases
     * ({@code c:}/{@code forge:}, multi-way wrench/shears tags, all vanilla ore tags, and 1.21+
     * common tag renames).
     */
    public static boolean matchesTagAlias(String tag, Predicate<String> matchesTag) {
        return ProcessingRecipes.matchesTagAlias(tag, matchesTag);
    }

    /**
     * Returns the ordered candidate tag IDs expanded from {@code tag} for cross-loader matching.
     */
    public static java.util.List<String> tagAliasCandidates(String tag) {
        return ProcessingRecipes.tagAliasCandidates(tag);
    }

    /**
     * Advances from the live input and space. A completion authorizes one atomic inventory
     * transaction containing {@link #completedOperations()} operations.
     */
    public boolean tick(Recipe recipe, int availableInput, int outputSpace) {
        active = false;
        completedOperations = 0;
        if (blocked) return false;
        int operations =
                recipe == null
                        ? 0
                        : Math.min(
                                stats.operations(),
                                Math.min(
                                        availableInput / recipe.inputCount(),
                                        outputSpace / recipe.maxOutputCount()));
        if (operations <= 0) {
            progress = 0;
            recipeKey = "";
            return false;
        }
        String nextKey = recipe.identity();
        if (!nextKey.equals(recipeKey)) {
            recipeKey = nextKey;
            progress = 0;
        }
        int cost = stats.energyPerTick();
        if (energy < cost) return false;
        energy -= cost;
        active = true;
        if (++progress < stats.duration()) return false;
        completedOperations = operations;
        progress = 0;
        recipeKey = "";
        active =
                energy >= cost
                        && availableInput - operations * recipe.inputCount() >= recipe.inputCount()
                        && outputSpace - operations * recipe.maxOutputCount()
                                >= recipe.maxOutputCount();
        return true;
    }

    /** Accepts up to the remaining capacity and returns the EU actually stored. */
    public double receive(double eu) {
        if (!Double.isFinite(eu) || eu <= 0) {
            return 0;
        }
        double accepted = Math.min(eu, Math.max(0, stats.capacity() - energy));
        energy += accepted;
        return accepted;
    }

    /** Current buffer in EU. */
    public double energy() {
        return energy;
    }

    /** Number of paid working ticks on the current input. */
    public int progress() {
        return progress;
    }

    /** Whether the machine is running after the latest tick. */
    public boolean active() {
        return active;
    }

    /** Paid working ticks per operation. */
    public int duration() {
        return stats.duration();
    }

    /** Maximum buffer in EU. */
    public double capacity() {
        return Math.max(energy, stats.capacity());
    }

    /** Identity of the input and result for which the current progress was earned. */
    public String recipeKey() {
        return recipeKey;
    }

    /** Restores an in-flight operation written before persisted upgrade timings were added. */
    public void restore(double stored, int ticks, String key) {
        restore(stored, ticks, key, baseDuration);
    }

    /** Restores the saved ratio under the currently installed upgrades. */
    public void restore(double stored, int ticks, String key, int savedDuration) {
        int duration = savedDuration > 0 ? savedDuration : baseDuration;
        if (!Double.isFinite(stored)
                || stored < 0
                || ticks < 0
                || ticks >= duration
                || (ticks > 0 && (key == null || key.isEmpty()))) {
            throw new IllegalArgumentException("Invalid saved processor state");
        }
        energy = stored;
        progress = ProcessingUpgrades.progress(ticks, duration, stats.duration());
        recipeKey = ticks == 0 ? "" : key;
        completedOperations = 0;
        active = false;
    }
}
