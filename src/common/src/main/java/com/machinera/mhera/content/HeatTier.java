package com.machinera.mhera.content;

import java.util.Locale;

/**
 * Thermal operating tiers for Chemical Reaction Pool recipes.
 *
 * <p>{@link #NONE} denotes an ambient reaction executed in the standard Chemical Reaction Pool
 * ({@code mhera:chemical_reaction_pool}). {@link #LOW}, {@link #MEDIUM}, and {@link #HIGH} denote
 * heated reactions executed in the Heated Chemical Reaction Pool ({@code
 * mhera:heated_chemical_reaction_pool}), which automatically selects the tier required by each
 * active recipe and draws the corresponding heating power.
 */
public enum HeatTier {
    /** Ambient temperature reaction (standard Chemical Reaction Pool). */
    NONE("none", 0, 0),
    /** Low-heat reaction tier (e.g. gentle warming / mild solution synthesis). */
    LOW("low", 1, 64),
    /** Medium-heat reaction tier (e.g. hot alkali disproportionation and cracking). */
    MEDIUM("medium", 2, 160),
    /** High-heat reaction tier (e.g. intensive thermal synthesis and catalytic conversion). */
    HIGH("high", 3, 352);

    private final String id;
    private final int level;
    private final int heatingEnergyPerTick;

    HeatTier(String id, int level, int heatingEnergyPerTick) {
        this.id = id;
        this.level = level;
        this.heatingEnergyPerTick = heatingEnergyPerTick;
    }

    /** Lowercase canonical serialization key used in TSV and datapack JSON files. */
    public String id() {
        return id;
    }

    /**
     * Numeric tier index ({@code 0} = none/standby, {@code 1} = low, {@code 2} = medium, {@code 3}
     * = high).
     */
    public int level() {
        return level;
    }

    /** Additional FE/t consumed by the electric heating element at this heat tier. */
    public int heatingEnergyPerTick() {
        return heatingEnergyPerTick;
    }

    /** Whether this tier requires the Heated Chemical Reaction Pool. */
    public boolean isHeated() {
        return this != NONE;
    }

    /**
     * Parses a canonical heat tier identifier ({@code none}, {@code low}, {@code medium}, {@code
     * high}). Blank or null values resolve to {@link #NONE}.
     */
    public static HeatTier byId(String raw) {
        if (raw == null || raw.isBlank()) {
            return NONE;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "none", "ambient" -> NONE;
            case "low" -> LOW;
            case "medium", "med" -> MEDIUM;
            case "high" -> HIGH;
            default -> throw new IllegalArgumentException("Unknown chemical heat tier: " + raw);
        };
    }

    /** Resolves a synced integer level ({@code 0..3}) back to its {@link HeatTier}. */
    public static HeatTier byLevel(int level) {
        return switch (level) {
            case 1 -> LOW;
            case 2 -> MEDIUM;
            case 3 -> HIGH;
            default -> NONE;
        };
    }
}
