package com.machinera.mhera.compat;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Loader-neutral public API for registering extra JEI / EMI recipe catalysts (workstations) into
 * Machinera's recipe viewer categories without depending on JEI or EMI classes.
 *
 * <p>Valid category IDs include all Machinera categories ({@code macerator}, {@code extractor},
 * {@code compressor}, {@code metal_former_rolling}, {@code metal_former_extruding}, {@code
 * metal_former_cutting}, {@code ore_washer}, {@code centrifuge}, {@code blast_furnace}, {@code
 * alloy_furnace}, {@code block_cutter}, {@code canner_bottle}, {@code canner_enrich}, {@code
 * coke_kiln}, {@code recycler}, {@code fluid_recycler}, {@code electrolyzer}, {@code fermenter},
 * {@code mass_fabricator}, {@code uu_assembly}, {@code chemical_reaction_pool}, {@code
 * heated_chemical_reaction_pool}, {@code semifluid_generator}, {@code fluid_heat_generator}) as
 * well as {@code smelting} for vanilla furnace categories.
 */
public final class MheraRecipeViewerApi {
    private static final ConcurrentHashMap<String, CopyOnWriteArrayList<String>> CATALYSTS =
            new ConcurrentHashMap<>();

    private MheraRecipeViewerApi() {}

    /** Registers an addon catalyst item ID ({@code ns:path}) for the given recipe category ID. */
    public static void registerCatalyst(String categoryId, String itemId) {
        if (categoryId == null || categoryId.isBlank() || itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException(
                    "categoryId and itemId must not be blank: " + categoryId + " -> " + itemId);
        }
        String cat = categoryId.trim();
        String item = itemId.trim();
        var list = CATALYSTS.computeIfAbsent(cat, ignored -> new CopyOnWriteArrayList<>());
        if (!list.contains(item)) {
            if (list.isEmpty())
                ExtensionRegistration.onFailure(
                        () -> {
                            if (list.isEmpty()) CATALYSTS.remove(cat, list);
                        });
            ExtensionRegistration.append(list, item);
        }
    }

    /** Registers multiple catalyst item IDs for the given recipe category ID. */
    public static void registerCatalysts(String categoryId, List<String> itemIds) {
        if (itemIds == null) return;
        for (String itemId : itemIds) {
            if (itemId != null && !itemId.isBlank()) {
                registerCatalyst(categoryId, itemId);
            }
        }
    }

    /**
     * Returns an immutable, deduplicated list of addon catalyst item IDs for {@code categoryId}.
     */
    public static List<String> catalystsFor(String categoryId) {
        if (categoryId == null || categoryId.isBlank()) {
            return List.of();
        }
        var list = CATALYSTS.get(categoryId.trim());
        return list == null || list.isEmpty() ? List.of() : List.copyOf(list);
    }

    /** Returns all category IDs that have at least one addon catalyst registered. */
    public static Set<String> registeredCategories() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(CATALYSTS.keySet()));
    }

    /** Clears addon viewer catalysts; intended strictly for isolated unit tests. */
    public static void clearForTest() {
        CATALYSTS.clear();
    }
}
