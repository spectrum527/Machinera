package com.machinera.mhera.content;

import java.util.List;

/**
 * Platform-neutral registry and mod-presence oracle used once at data load/reload time to prune
 * optional cross-mod recipes before they enter Machinera's active machine, GUI, JEI/EMI, and
 * Wikiera catalogs.
 */
public interface RecipePresenceFilter {
    /**
     * Permissive filter accepting all mods, items, fluids, and tags (useful in pure-Java tests).
     */
    RecipePresenceFilter ALLOW_ALL =
            new RecipePresenceFilter() {
                @Override
                public boolean isModLoaded(String modId) {
                    return true;
                }

                @Override
                public boolean itemExists(String itemId) {
                    return true;
                }

                @Override
                public boolean fluidExists(String fluidId) {
                    return true;
                }

                @Override
                public boolean itemTagHasEntries(String tagName) {
                    return true;
                }

                @Override
                public boolean fluidTagHasEntries(String tagName) {
                    return true;
                }
            };

    /** Returns whether the mod identified by {@code modId} is currently loaded. */
    boolean isModLoaded(String modId);

    /** Returns whether an item with qualified ID {@code itemId} is registered (excluding air). */
    boolean itemExists(String itemId);

    /**
     * Returns whether a fluid with qualified ID {@code fluidId} is registered (excluding empty).
     */
    boolean fluidExists(String fluidId);

    /**
     * Returns whether the item tag {@code tagName} (without leading {@code #}) resolves to at least
     * one registered item (or is provisionally accepted before tag binding completes).
     */
    boolean itemTagHasEntries(String tagName);

    /** Concrete item members, empty until the loader has bound its item tags. */
    default List<String> itemTagMembers(String tagName) {
        return List.of();
    }

    /** Native namespace to query first when both conventional tags exist. */
    default String preferredItemTagNamespace() {
        return "c";
    }

    /**
     * Returns whether the fluid tag {@code tagName} (without leading {@code #}) resolves to at
     * least one registered fluid (or is provisionally accepted before tag binding completes).
     */
    boolean fluidTagHasEntries(String tagName);

    /** Returns whether every mod ID in {@code requiredMods} is currently loaded. */
    default boolean allModsLoaded(List<String> requiredMods) {
        if (requiredMods == null || requiredMods.isEmpty()) {
            return true;
        }
        for (String modId : requiredMods) {
            if (modId != null && !modId.isBlank() && !isModLoaded(modId.trim())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns whether an item reference ({@code ns:path} or {@code #ns:path}) resolves under this
     * filter.
     */
    default boolean itemOrTagPresent(String idOrTag) {
        if (idOrTag == null || idOrTag.isBlank()) {
            return false;
        }
        String trimmed = idOrTag.trim();
        if (trimmed.startsWith("#")) {
            return trimmed.length() > 1 && itemTagHasEntries(trimmed.substring(1));
        }
        return itemExists(trimmed);
    }

    /**
     * Returns whether a fluid reference ({@code ns:path} or {@code #ns:path}) resolves under this
     * filter.
     */
    default boolean fluidOrTagPresent(String idOrTag) {
        if (idOrTag == null || idOrTag.isBlank()) {
            return false;
        }
        String trimmed = idOrTag.trim();
        if (trimmed.startsWith("#")) {
            return trimmed.length() > 1 && fluidTagHasEntries(trimmed.substring(1));
        }
        return fluidExists(trimmed);
    }
}
