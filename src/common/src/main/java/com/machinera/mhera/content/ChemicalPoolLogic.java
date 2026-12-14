package com.machinera.mhera.content;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Pure Java 17 rule engine and atomic recipe matcher for the Chemical Reaction Pool ({@code
 * mhera:chemical_reaction_pool}).
 */
public final class ChemicalPoolLogic {
    /** Default EU storage buffer for the standard pool before Energy Storage Upgrades. */
    public static final int BASE_CAPACITY_EU = 64_000;

    /** Default voltage tier for the standard pool (LV = 32 EU/t). */
    public static final int BASE_TIER = 1;

    /**
     * Default EU storage buffer for the Heated Chemical Reaction Pool before Energy Storage
     * Upgrades.
     */
    public static final int HEATED_BASE_CAPACITY_EU = 128_000;

    /** Default voltage tier for the Heated Chemical Reaction Pool (MV = 128 EU/t). */
    public static final int HEATED_BASE_TIER = 2;

    /** Default per-tick EU draw when a recipe omits an explicit value. */
    public static final int BASE_ENERGY_PER_TICK = 32;

    /** Default input and output fluid tank counts without Fluid Tank Expansion Upgrade. */
    public static final int BASE_FLUID_SLOTS = 2;

    /** Expanded input and output fluid tank counts with Fluid Tank Expansion Upgrade. */
    public static final int EXPANDED_FLUID_SLOTS = 3;

    /** Capacity of each individual fluid tank in millibuckets. */
    public static final int TANK_CAPACITY_MB = 8_000;

    /** Default input and output item slot counts without Item Tray Upgrade. */
    public static final int BASE_ITEM_SLOTS = 4;

    /** Expanded input and output item slot counts with Item Tray Upgrade. */
    public static final int EXPANDED_ITEM_SLOTS = 6;

    /** Minimum vertical offset below the pool scanned for a powered Magnetizer. */
    public static final int MAGNETIZER_MIN_DEPTH = 1;

    /** Maximum vertical offset below the pool scanned for a powered Magnetizer. */
    public static final int MAGNETIZER_MAX_DEPTH = 5;

    /** Flat EU/t maintenance fee drawn from a powered Magnetizer during magnetic stirring. */
    public static final double MAGNETIZER_MAINTENANCE_EU = 8.0;

    /** Qualified ID of the Fluid Tank Expansion Upgrade (2 -> 3 fluid in/out slots, max 1). */
    public static final String FLUID_TANK_EXPANSION_UPGRADE = "mhera:fluid_tank_expansion_upgrade";

    /** Qualified ID of the Item Tray Upgrade (4 -> 6 item in/out slots, max 1). */
    public static final String ITEM_TRAY_UPGRADE = "mhera:item_tray_upgrade";

    /** Qualified ID of the Rapid Reaction Upgrade (1 -> 2 concurrent channels, max 1). */
    public static final String RAPID_REACTION_UPGRADE = "mhera:rapid_reaction_upgrade";

    /** Qualified ID of the Magnetic Stirring Upgrade (magnetizer-driven wireless power, max 1). */
    public static final String MAGNETIC_STIRRING_UPGRADE = "mhera:magnetic_stirring_upgrade";

    private ChemicalPoolLogic() {}

    /** Base EU buffer capacity before Energy Storage Upgrades. */
    public static int baseCapacity(boolean heated) {
        return heated ? HEATED_BASE_CAPACITY_EU : BASE_CAPACITY_EU;
    }

    /** Base voltage tier before Transformer Upgrades. */
    public static int baseTier(boolean heated) {
        return heated ? HEATED_BASE_TIER : BASE_TIER;
    }

    /**
     * Resolves the highest active {@link HeatTier} across running or selected recipes for the
     * Heated Chemical Reaction Pool (always {@link HeatTier#NONE} for the standard pool).
     */
    public static HeatTier highestHeatTier(boolean heated, HeatTier... tiers) {
        if (!heated || tiers == null) {
            return HeatTier.NONE;
        }
        HeatTier max = HeatTier.NONE;
        for (HeatTier tier : tiers) {
            if (tier != null && tier.level() > max.level()) {
                max = tier;
            }
        }
        return max;
    }

    /** Whether {@code itemId} is one of the four dedicated Chemical Reaction Pool upgrades. */
    public static boolean isDedicatedUpgrade(String itemId) {
        return switch (itemId) {
            case FLUID_TANK_EXPANSION_UPGRADE,
                    ITEM_TRAY_UPGRADE,
                    RAPID_REACTION_UPGRADE,
                    MAGNETIC_STIRRING_UPGRADE ->
                    true;
            default -> false;
        };
    }

    /** Whether {@code itemId} is an accepted general Machinera upgrade in the general bay. */
    public static boolean isGeneralUpgrade(String itemId) {
        return ProcessingUpgrades.accepts(itemId)
                || "mhera:fluid_ejector_upgrade".equals(itemId)
                || "mhera:fluid_pulling_upgrade".equals(itemId);
    }

    /** Active input and output fluid tank count for the current upgrade state. */
    public static int activeFluidSlots(boolean hasFluidExpansion) {
        return hasFluidExpansion ? EXPANDED_FLUID_SLOTS : BASE_FLUID_SLOTS;
    }

    /** Active input and output item slot count for the current upgrade state. */
    public static int activeItemSlots(boolean hasItemTray) {
        return hasItemTray ? EXPANDED_ITEM_SLOTS : BASE_ITEM_SLOTS;
    }

    /** Number of concurrent reaction channels available for the current upgrade state. */
    public static int activeChannels(boolean hasRapidReaction) {
        return hasRapidReaction ? 2 : 1;
    }

    /**
     * Removal safety guard: Fluid Tank Expansion Upgrade may only be removed once both the third
     * input tank and third output tank are completely empty.
     */
    public static boolean canRemoveFluidExpansion(int inputTank2Amount, int outputTank2Amount) {
        return inputTank2Amount <= 0 && outputTank2Amount <= 0;
    }

    /** Snapshot of one fluid tank for pure recipe matching. */
    public record TankView(String fluidId, int amount, int capacity) {}

    /** Snapshot of one item slot for pure recipe matching. */
    public record ItemView(String itemId, int count, int maxStackSize) {
        /** Whether the slot currently contains no item. */
        public boolean isEmpty() {
            return itemId == null || itemId.isEmpty() || count <= 0;
        }
    }

    /** Planned debit against one fluid tank. */
    public record FluidDebit(int tankIndex, int amountMb) {}

    /** Planned credit into one output fluid tank. */
    public record FluidCredit(int tankIndex, String fluidId, int amountMb) {}

    /** Planned debit against one input item slot. */
    public record ItemDebit(int slotIndex, int count) {}

    /** Planned credit into one output item slot. */
    public record ItemCredit(int slotIndex, String itemId, int count) {}

    /** Complete atomic match evaluation for a single recipe execution. */
    public record MatchResult(
            boolean inputsSatisfied,
            boolean outputsFit,
            List<FluidDebit> fluidDebits,
            List<ItemDebit> itemDebits,
            List<FluidCredit> fluidCredits,
            List<ItemCredit> itemCredits) {
        /** Whether both inputs are available and all outputs fit into active output slots/tanks. */
        public boolean ready() {
            return inputsSatisfied && outputsFit;
        }
    }

    /**
     * Checks whether {@code recipe} has all required fluid/item inputs available in active slots
     * and whether all fluid/item outputs fit atomically into active output slots/tanks.
     */
    public static MatchResult match(
            ChemicalReactionRecipe recipe,
            int activeFluidSlots,
            int activeItemSlots,
            List<TankView> inputTanks,
            List<TankView> outputTanks,
            List<ItemView> inputItems,
            List<ItemView> outputItems,
            BiPredicate<String, String> fluidMatches,
            BiPredicate<Integer, String> inputSlotMatchesTag) {
        if (recipe == null) {
            return new MatchResult(false, false, List.of(), List.of(), List.of(), List.of());
        }
        int fluidLimit = Math.min(activeFluidSlots, inputTanks.size());
        int itemLimit = Math.min(activeItemSlots, inputItems.size());
        if (recipe.fluidInputs().size() > fluidLimit
                || recipe.fluidOutputs().size() > Math.min(activeFluidSlots, outputTanks.size())
                || recipe.itemInputs().size() > itemLimit
                || recipe.itemOutputs().size() > Math.min(activeItemSlots, outputItems.size())) {
            return new MatchResult(false, false, List.of(), List.of(), List.of(), List.of());
        }

        // 1. Plan fluid input debits
        int[] remFluidIn = new int[fluidLimit];
        for (int i = 0; i < fluidLimit; i++) remFluidIn[i] = inputTanks.get(i).amount();
        var fluidDebits = new ArrayList<FluidDebit>();
        for (var req : recipe.fluidInputs()) {
            int need = req.amountMb();
            for (int t = 0; t < fluidLimit && need > 0; t++) {
                if (remFluidIn[t] <= 0) continue;
                String tankFluid = inputTanks.get(t).fluidId();
                if (tankFluid.equals(req.fluidId())
                        || (fluidMatches != null && fluidMatches.test(tankFluid, req.fluidId()))) {
                    int take = Math.min(need, remFluidIn[t]);
                    remFluidIn[t] -= take;
                    need -= take;
                    fluidDebits.add(new FluidDebit(t, take));
                }
            }
            if (need > 0) {
                return new MatchResult(false, false, List.of(), List.of(), List.of(), List.of());
            }
        }

        // 2. Plan item input debits
        int[] remItemIn = new int[itemLimit];
        for (int i = 0; i < itemLimit; i++) remItemIn[i] = inputItems.get(i).count();
        var itemDebits = new ArrayList<ItemDebit>();
        for (var req : recipe.itemInputs()) {
            int need = req.count();
            for (int s = 0; s < itemLimit && need > 0; s++) {
                var view = inputItems.get(s);
                if (view.isEmpty() || remItemIn[s] <= 0) continue;
                boolean matches =
                        req.isTag()
                                ? inputSlotMatchesTag != null
                                        && inputSlotMatchesTag.test(s, req.tagName())
                                : req.idOrTag().equals(view.itemId());
                if (matches) {
                    int take = Math.min(need, remItemIn[s]);
                    remItemIn[s] -= take;
                    need -= take;
                    itemDebits.add(new ItemDebit(s, take));
                }
            }
            if (need > 0) {
                return new MatchResult(false, false, List.of(), List.of(), List.of(), List.of());
            }
        }

        // 3. Plan fluid output credits
        int outFluidLimit = Math.min(activeFluidSlots, outputTanks.size());
        String[] simOutFluidId = new String[outFluidLimit];
        int[] simOutFluidAmt = new int[outFluidLimit];
        int[] simOutFluidCap = new int[outFluidLimit];
        for (int i = 0; i < outFluidLimit; i++) {
            var tv = outputTanks.get(i);
            simOutFluidId[i] = tv.amount() > 0 ? tv.fluidId() : "";
            simOutFluidAmt[i] = tv.amount();
            simOutFluidCap[i] = tv.capacity();
        }
        var fluidCredits = new ArrayList<FluidCredit>();
        for (var out : recipe.fluidOutputs()) {
            int chosen = -1;
            for (int t = 0; t < outFluidLimit; t++) {
                if (simOutFluidAmt[t] > 0
                        && simOutFluidId[t].equals(out.fluidId())
                        && simOutFluidCap[t] - simOutFluidAmt[t] >= out.amountMb()) {
                    chosen = t;
                    break;
                }
            }
            if (chosen < 0) {
                for (int t = 0; t < outFluidLimit; t++) {
                    if (simOutFluidAmt[t] == 0 && simOutFluidCap[t] >= out.amountMb()) {
                        chosen = t;
                        break;
                    }
                }
            }
            if (chosen < 0) {
                return new MatchResult(
                        true,
                        false,
                        List.copyOf(fluidDebits),
                        List.copyOf(itemDebits),
                        List.of(),
                        List.of());
            }
            simOutFluidId[chosen] = out.fluidId();
            simOutFluidAmt[chosen] += out.amountMb();
            fluidCredits.add(new FluidCredit(chosen, out.fluidId(), out.amountMb()));
        }

        // 4. Plan item output credits
        int outItemLimit = Math.min(activeItemSlots, outputItems.size());
        String[] simOutItemId = new String[outItemLimit];
        int[] simOutItemCnt = new int[outItemLimit];
        int[] simOutItemMax = new int[outItemLimit];
        for (int i = 0; i < outItemLimit; i++) {
            var iv = outputItems.get(i);
            simOutItemId[i] = iv.isEmpty() ? "" : iv.itemId();
            simOutItemCnt[i] = iv.isEmpty() ? 0 : iv.count();
            simOutItemMax[i] = iv.maxStackSize() > 0 ? iv.maxStackSize() : 64;
        }
        var itemCredits = new ArrayList<ItemCredit>();
        for (var out : recipe.itemOutputs()) {
            int rem = out.count();
            // Stack into matching non-empty slots first
            for (int s = 0; s < outItemLimit && rem > 0; s++) {
                if (!simOutItemId[s].isEmpty() && simOutItemId[s].equals(out.itemId())) {
                    int space = simOutItemMax[s] - simOutItemCnt[s];
                    if (space > 0) {
                        int add = Math.min(rem, space);
                        simOutItemCnt[s] += add;
                        rem -= add;
                        itemCredits.add(new ItemCredit(s, out.itemId(), add));
                    }
                }
            }
            // Then place into empty slots
            for (int s = 0; s < outItemLimit && rem > 0; s++) {
                if (simOutItemId[s].isEmpty()) {
                    int add = Math.min(rem, 64);
                    simOutItemId[s] = out.itemId();
                    simOutItemCnt[s] = add;
                    simOutItemMax[s] = 64;
                    rem -= add;
                    itemCredits.add(new ItemCredit(s, out.itemId(), add));
                }
            }
            if (rem > 0) {
                return new MatchResult(
                        true,
                        false,
                        List.copyOf(fluidDebits),
                        List.copyOf(itemDebits),
                        List.copyOf(fluidCredits),
                        List.of());
            }
        }

        return new MatchResult(
                true,
                true,
                List.copyOf(fluidDebits),
                List.copyOf(itemDebits),
                List.copyOf(fluidCredits),
                List.copyOf(itemCredits));
    }

    /** Returns every recipe from {@code catalog} whose inputs are currently satisfied. */
    public static List<ChemicalReactionRecipe> matchingInputs(
            List<ChemicalReactionRecipe> catalog,
            int activeFluidSlots,
            int activeItemSlots,
            List<TankView> inputTanks,
            List<TankView> outputTanks,
            List<ItemView> inputItems,
            List<ItemView> outputItems,
            BiPredicate<String, String> fluidMatches,
            BiPredicate<Integer, String> inputSlotMatchesTag) {
        var matches = new ArrayList<ChemicalReactionRecipe>();
        for (var recipe : catalog) {
            if (match(
                            recipe,
                            activeFluidSlots,
                            activeItemSlots,
                            inputTanks,
                            outputTanks,
                            inputItems,
                            outputItems,
                            fluidMatches,
                            inputSlotMatchesTag)
                    .inputsSatisfied()) {
                matches.add(recipe);
            }
        }
        return matches;
    }
}
