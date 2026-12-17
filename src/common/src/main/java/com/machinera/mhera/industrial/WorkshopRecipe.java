package com.machinera.mhera.industrial;

import java.util.List;
import java.util.Map;

/**
 * Public immutable recipe DTO for Machinera workshop machines ({@code metal_former_extruding},
 * {@code metal_former_rolling}, {@code metal_former_cutting}, {@code ore_washer}, {@code
 * centrifuge}, {@code blast_furnace}, {@code alloy_furnace}, {@code block_cutter}, {@code
 * canner_bottle}, {@code canner_enrich}).
 */
public record WorkshopRecipe(
        String id,
        List<WorkshopIngredient> inputs,
        List<WorkshopOutput> outputs,
        Map<String, Integer> requirements) {
    /**
     * Opt-in bit mask for solid canning recipes. Bit 0 requires a default container stack, bit 1 a
     * default ingredient stack. Set both for fixed items that cannot preserve extra NBT,
     * capabilities or components when converted. Counts are checked independently.
     */
    public static final String DEFAULT_CANNING_INPUTS = "defaultCanningInputs";

    /** Defensively copies collections and validates recipe identity. */
    public WorkshopRecipe {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Workshop recipe id must not be blank");
        }
        id = id.trim();
        inputs = inputs == null ? List.of() : List.copyOf(inputs);
        outputs = outputs == null ? List.of() : List.copyOf(outputs);
        requirements = requirements == null ? Map.of() : Map.copyOf(requirements);
    }

    /** Convenience constructor for a recipe without extra requirement parameters. */
    public WorkshopRecipe(
            String id, List<WorkshopIngredient> inputs, List<WorkshopOutput> outputs) {
        this(id, inputs, outputs, Map.of());
    }

    /**
     * Returns an integer requirement parameter (e.g. {@code minHeat}, {@code hardness}), or {@code
     * 0}.
     */
    public int requirement(String key) {
        return requirement(key, 0);
    }

    /** Returns an integer requirement parameter, or {@code defaultValue} if absent. */
    public int requirement(String key, int defaultValue) {
        return requirements.getOrDefault(key, defaultValue);
    }
}
