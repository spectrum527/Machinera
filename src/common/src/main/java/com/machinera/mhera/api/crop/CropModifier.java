package com.machinera.mhera.api.crop;

import java.util.List;

/**
 * Optional, side-effect-free changes to selected steps of a crop operation. Modifiers compose in
 * ascending registration ID order. Defaults leave the supplied value untouched.
 */
public interface CropModifier {
    /** Adjust the stage threshold for a species. */
    default boolean ripe(PlotSnapshot plot, CropDefinition species, boolean ripe) {
        return ripe;
    }

    /** Adjust light or substrate eligibility during built-in growth. */
    default boolean canGrow(CropContext context, boolean eligible) {
        return eligible;
    }

    /** Adjust the result of a growth tick, including weed propagation. */
    default GrowthResult growth(CropContext context, GrowthResult result) {
        return result;
    }

    /** Filter or replace the eligible parent set before the built-in algorithm draws its pair. */
    default List<PlotSnapshot> parents(CropContext context, List<PlotSnapshot> eligible) {
        return eligible;
    }

    /** Adjust the built-in trigger decision before selecting parents. */
    default boolean trigger(CropContext context, boolean triggered) {
        return triggered;
    }

    /** Change the target species IDs in the built-in tier pool before selection. */
    default List<String> candidates(
            CropContext context, List<PlotSnapshot> parents, List<String> candidates) {
        return candidates;
    }

    /** Adjust the effective genome after inheritance. */
    default CropGenome inheritance(
            CropContext context, List<PlotSnapshot> parents, String offspring, CropGenome genome) {
        return genome;
    }

    /** Modify the final outcome without running a second breeding algorithm. */
    default BreedingResult breeding(CropContext context, BreedingResult result) {
        return result;
    }

    /** Adjust a harvest preview. Physical destruction and picking are distinct actions. */
    default HarvestResult harvest(CropContext context, boolean broken, HarvestResult result) {
        return result;
    }

    /** Adjust or reject a plant, care or scan operation before the host validates payment. */
    default ActionResult action(
            CropContext context, String action, String input, ActionResult result) {
        return result;
    }
}
