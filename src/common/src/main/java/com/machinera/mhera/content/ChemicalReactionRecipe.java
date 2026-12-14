package com.machinera.mhera.content;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/**
 * Platform-neutral recipe definition for the Chemical Reaction Pool ({@code
 * mhera:chemical_reaction_pool}) and Heated Chemical Reaction Pool ({@code
 * mhera:heated_chemical_reaction_pool}). Supports up to 3 input/output fluids, up to 6 input/output
 * items, optional {@code required_mod}/{@code required_mods} presence guards, and an optional
 * {@link HeatTier} selecting between ambient and heated machines.
 */
public record ChemicalReactionRecipe(
        String id,
        List<FluidAmount> fluidInputs,
        List<ItemIngredient> itemInputs,
        List<FluidAmount> fluidOutputs,
        List<ItemOutput> itemOutputs,
        int duration,
        int energyPerTick,
        List<String> requiredMods,
        HeatTier heatTier) {
    /** Maximum fluid slots supported with the Fluid Tank Expansion Upgrade installed. */
    public static final int MAX_FLUID_SLOTS = 3;

    /** Maximum item slots supported with the Item Tray Upgrade installed. */
    public static final int MAX_ITEM_SLOTS = 6;

    /** Backward-compatible 7-argument constructor with no mod requirements and ambient heat. */
    public ChemicalReactionRecipe(
            String id,
            List<FluidAmount> fluidInputs,
            List<ItemIngredient> itemInputs,
            List<FluidAmount> fluidOutputs,
            List<ItemOutput> itemOutputs,
            int duration,
            int energyPerTick) {
        this(
                id,
                fluidInputs,
                itemInputs,
                fluidOutputs,
                itemOutputs,
                duration,
                energyPerTick,
                List.of(),
                HeatTier.NONE);
    }

    /**
     * Backward-compatible 8-argument constructor with optional mod requirements and ambient heat.
     */
    public ChemicalReactionRecipe(
            String id,
            List<FluidAmount> fluidInputs,
            List<ItemIngredient> itemInputs,
            List<FluidAmount> fluidOutputs,
            List<ItemOutput> itemOutputs,
            int duration,
            int energyPerTick,
            List<String> requiredMods) {
        this(
                id,
                fluidInputs,
                itemInputs,
                fluidOutputs,
                itemOutputs,
                duration,
                energyPerTick,
                requiredMods,
                HeatTier.NONE);
    }

    /** Validates recipe bounds and copies all ingredient/output lists defensively. */
    public ChemicalReactionRecipe {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Chemical reaction recipe id must not be blank");
        }
        fluidInputs = fluidInputs == null ? List.of() : List.copyOf(fluidInputs);
        itemInputs = itemInputs == null ? List.of() : List.copyOf(itemInputs);
        fluidOutputs = fluidOutputs == null ? List.of() : List.copyOf(fluidOutputs);
        itemOutputs = itemOutputs == null ? List.of() : List.copyOf(itemOutputs);
        if (requiredMods == null || requiredMods.isEmpty()) {
            requiredMods = List.of();
        } else {
            var uniqueMods = new LinkedHashSet<String>();
            for (String mod : requiredMods) {
                if (mod != null && !mod.isBlank()) {
                    uniqueMods.add(mod.trim());
                }
            }
            requiredMods = List.copyOf(uniqueMods);
        }
        heatTier = heatTier == null ? HeatTier.NONE : heatTier;
        if (fluidInputs.size() > MAX_FLUID_SLOTS || fluidOutputs.size() > MAX_FLUID_SLOTS) {
            throw new IllegalArgumentException(
                    "Recipe " + id + " exceeds maximum fluid slots (" + MAX_FLUID_SLOTS + ")");
        }
        if (itemInputs.size() > MAX_ITEM_SLOTS || itemOutputs.size() > MAX_ITEM_SLOTS) {
            throw new IllegalArgumentException(
                    "Recipe " + id + " exceeds maximum item slots (" + MAX_ITEM_SLOTS + ")");
        }
        if (fluidInputs.isEmpty() && itemInputs.isEmpty()) {
            throw new IllegalArgumentException("Recipe " + id + " requires at least one input");
        }
        if (fluidOutputs.isEmpty() && itemOutputs.isEmpty()) {
            throw new IllegalArgumentException("Recipe " + id + " requires at least one output");
        }
        if (duration < 1
                || energyPerTick < 0
                || energyPerTick > Integer.MAX_VALUE - heatTier.heatingEnergyPerTick()) {
            throw new IllegalArgumentException("Recipe " + id + " has invalid timing or energy");
        }
    }

    /** Whether this recipe requires the Heated Chemical Reaction Pool. */
    public boolean isHeated() {
        return heatTier.isHeated();
    }

    /** Total per-tick EU draw including the recipe's heat-tier heating load. */
    public int effectiveEnergyPerTick() {
        return energyPerTick + heatTier.heatingEnergyPerTick();
    }

    /** Whether this recipe requires the Fluid Tank Expansion Upgrade (more than 2 fluid lanes). */
    public boolean requiresFluidExpansion() {
        return fluidInputs.size() > ChemicalPoolLogic.BASE_FLUID_SLOTS
                || fluidOutputs.size() > ChemicalPoolLogic.BASE_FLUID_SLOTS;
    }

    /** Whether this recipe requires the Item Tray Upgrade (more than 4 item lanes). */
    public boolean requiresItemTray() {
        return itemInputs.size() > ChemicalPoolLogic.BASE_ITEM_SLOTS
                || itemOutputs.size() > ChemicalPoolLogic.BASE_ITEM_SLOTS;
    }

    /** Total EU required for one un-upgraded execution including heating load. */
    public int totalEnergy() {
        return duration * effectiveEnergyPerTick();
    }

    /** Canonical fluid identifier paired with a positive millibucket amount. */
    public record FluidAmount(String fluidId, int amountMb) {
        /** Validates non-empty fluid ID and positive volume. */
        public FluidAmount {
            Objects.requireNonNull(fluidId, "fluidId");
            if (fluidId.isBlank() || amountMb <= 0) {
                throw new IllegalArgumentException("Invalid fluid amount: " + fluidId);
            }
        }
    }

    /** Item input referencing either an exact qualified item ID or a {@code #tag} identifier. */
    public record ItemIngredient(String idOrTag, int count) {
        /** Validates non-empty item/tag reference and positive count. */
        public ItemIngredient {
            Objects.requireNonNull(idOrTag, "idOrTag");
            if (idOrTag.isBlank() || count <= 0) {
                throw new IllegalArgumentException("Invalid item ingredient: " + idOrTag);
            }
        }

        /** Whether this ingredient matches an item tag rather than a single item ID. */
        public boolean isTag() {
            return idOrTag.startsWith("#");
        }

        /** Tag ID without the leading {@code #}, or empty string if this is a direct item ID. */
        public String tagName() {
            return isTag() ? idOrTag.substring(1) : "";
        }
    }

    /** Concrete qualified item output with positive stack count. */
    public record ItemOutput(String itemId, int count) {
        /** Validates non-empty item ID and positive output count. */
        public ItemOutput {
            Objects.requireNonNull(itemId, "itemId");
            if (itemId.isBlank() || count <= 0) {
                throw new IllegalArgumentException("Invalid item output: " + itemId);
            }
        }
    }
}
