package com.machinera.mhera.industrial;

/**
 * Immutable output stack entry (exact item/fluid ID with positive count) for a {@link
 * WorkshopRecipe}.
 */
public record WorkshopOutput(String id, int count) {
    /** Requires a non-blank item/fluid identifier and a positive count. */
    public WorkshopOutput {
        if (id == null || id.isBlank() || count <= 0) {
            throw new IllegalArgumentException(
                    "Invalid workshop output: id=" + id + ", count=" + count);
        }
        id = id.trim();
    }
}
