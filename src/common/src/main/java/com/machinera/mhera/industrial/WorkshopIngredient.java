package com.machinera.mhera.industrial;

/**
 * Immutable input entry (exact item/fluid ID or {@code #tag} with positive count) for a {@link
 * WorkshopRecipe}.
 */
public record WorkshopIngredient(String id, int count) {
    /** Requires a non-blank item/fluid/tag identifier and a positive count. */
    public WorkshopIngredient {
        if (id == null || id.isBlank() || count <= 0) {
            throw new IllegalArgumentException(
                    "Invalid workshop ingredient: id=" + id + ", count=" + count);
        }
        id = id.trim();
    }
}
