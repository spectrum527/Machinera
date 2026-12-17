package com.machinera.mhera.content;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Pure UU-Matter scanner valuations and UU Assembly Bench templates with common-tag fallback.
 *
 * <p>Exact canonical IDs are checked first; when an item from another mod is not listed directly,
 * ordered common-tag equivalents (specific metal/ore/gem tags before broad stone/log tags) supply
 * the equivalent microliter cost or assembly recipe.
 */
public final class UuValues {
    /** One UU Assembly Bench recipe mapping a template item and UU cost to an output stack. */
    public record AssemblyRecipe(String templateId, int uuCost, String outputId, int outputCount) {}

    private record TagCost(String tag, int microliters) {}

    private record TagAssembly(String tag, int uuCost, int outputCount) {}

    private record Catalog(
            Map<String, Integer> scanCosts,
            Map<String, AssemblyRecipe> assembly,
            Predicate<String> available) {
        boolean accepts(AssemblyRecipe recipe) {
            return available.test(recipe.templateId()) && available.test(recipe.outputId());
        }
    }

    private static final Catalog BUILTIN = loadCatalog();
    private static volatile Catalog active = selectCatalog(null);

    private static final List<TagCost> TAG_SCAN_COSTS =
            List.of(
                    new TagCost("c:ores/iridium", 120_000),
                    new TagCost("c:nuggets/iridium", 15_000),
                    new TagCost("c:gems/diamond", 40_000),
                    new TagCost("c:gems/emerald", 25_000),
                    new TagCost("c:ores/uranium", 15_000),
                    new TagCost("c:raw_materials/uranium", 15_000),
                    new TagCost("c:ingots/uranium", 15_000),
                    new TagCost("c:ores/gold", 8_000),
                    new TagCost("c:raw_materials/gold", 8_000),
                    new TagCost("c:ingots/gold", 8_000),
                    new TagCost("c:ores/silver", 6_000),
                    new TagCost("c:raw_materials/silver", 6_000),
                    new TagCost("c:dusts/silver", 6_000),
                    new TagCost("c:ingots/silver", 6_000),
                    new TagCost("c:ores/lead", 3_000),
                    new TagCost("c:raw_materials/lead", 3_000),
                    new TagCost("c:ingots/lead", 3_000),
                    new TagCost("c:ores/iron", 2_500),
                    new TagCost("c:raw_materials/iron", 2_500),
                    new TagCost("c:ingots/iron", 2_500),
                    new TagCost("c:ores/tin", 2_000),
                    new TagCost("c:raw_materials/tin", 2_000),
                    new TagCost("c:ingots/tin", 2_000),
                    new TagCost("c:ores/copper", 1_500),
                    new TagCost("c:raw_materials/copper", 1_500),
                    new TagCost("c:ingots/copper", 1_500),
                    new TagCost("c:dusts/glowstone", 1_500),
                    new TagCost("c:gems/lapis", 1_500),
                    new TagCost("c:gems/quartz", 1_500),
                    new TagCost("c:obsidians", 1_200),
                    new TagCost("c:dusts/redstone", 1_000),
                    new TagCost("c:rubbers", 1_000),
                    new TagCost("minecraft:logs", 50),
                    new TagCost("c:sands", 20),
                    new TagCost("c:gravels", 20),
                    new TagCost("c:stones", 20),
                    new TagCost("c:cobblestones", 10));

    private static final List<TagAssembly> TAG_ASSEMBLY =
            List.of(
                    new TagAssembly("c:gems/diamond", 9, 1),
                    new TagAssembly("c:ores/iridium", 7, 1),
                    new TagAssembly("c:ores/uranium", 5, 1),
                    new TagAssembly("c:ores/gold", 3, 2),
                    new TagAssembly("c:ores/copper", 2, 5),
                    new TagAssembly("c:ores/tin", 2, 5),
                    new TagAssembly("c:ores/iron", 2, 2),
                    new TagAssembly("c:ores/lead", 2, 2),
                    new TagAssembly("c:obsidians", 2, 12),
                    new TagAssembly("c:dusts/glowstone", 2, 8),
                    new TagAssembly("c:dusts/redstone", 1, 24),
                    new TagAssembly("c:gems/lapis", 1, 9),
                    new TagAssembly("c:glass_blocks", 1, 32),
                    new TagAssembly("minecraft:logs", 1, 8),
                    new TagAssembly("c:stones", 1, 16),
                    new TagAssembly("c:cobblestones", 1, 16));

    private static final Map<String, Integer> ADDON_EXACT_SCAN_COSTS = new ConcurrentHashMap<>();
    private static final List<TagCost> ADDON_TAG_SCAN_COSTS = new CopyOnWriteArrayList<>();
    private static final Map<String, AssemblyRecipe> ADDON_EXACT_ASSEMBLY =
            new ConcurrentHashMap<>();
    private static final List<String> ADDON_ASSEMBLY_ORDER = new CopyOnWriteArrayList<>();
    private static final List<TagAssembly> ADDON_TAG_ASSEMBLY = new CopyOnWriteArrayList<>();

    private UuValues() {}

    /**
     * Registers or updates a UU-Matter scan/replication cost in microliters for an exact item ID.
     */
    public static void registerScanCost(String itemId, int microliters) {
        if (itemId == null || itemId.isBlank() || microliters <= 0) {
            throw new IllegalArgumentException(
                    "Invalid UU scan cost: itemId=" + itemId + ", microliters=" + microliters);
        }
        ExtensionRegistration.put(ADDON_EXACT_SCAN_COSTS, itemId.trim(), microliters);
    }

    /** Registers a fallback UU-Matter scan/replication cost in microliters for an item tag. */
    public static void registerTagScanCost(String tag, int microliters) {
        String normalized = normalizeTag(tag);
        if (normalized.isEmpty() || microliters <= 0) {
            throw new IllegalArgumentException(
                    "Invalid UU tag scan cost: tag=" + tag + ", microliters=" + microliters);
        }
        ExtensionRegistration.append(ADDON_TAG_SCAN_COSTS, new TagCost(normalized, microliters));
    }

    /** Registers a UU Assembly Bench recipe mapping a template item and UU cost to an output. */
    public static void registerAssemblyRecipe(
            String templateId, int uuCost, String outputId, int outputCount) {
        registerAssemblyRecipe(new AssemblyRecipe(templateId, uuCost, outputId, outputCount));
    }

    /** Registers a UU Assembly Bench recipe. */
    public static void registerAssemblyRecipe(AssemblyRecipe recipe) {
        Objects.requireNonNull(recipe, "recipe");
        if (recipe.templateId() == null
                || recipe.templateId().isBlank()
                || recipe.outputId() == null
                || recipe.outputId().isBlank()
                || recipe.uuCost() <= 0
                || recipe.outputCount() <= 0) {
            throw new IllegalArgumentException("Invalid UU assembly recipe: " + recipe);
        }
        if (!ADDON_EXACT_ASSEMBLY.containsKey(recipe.templateId())) {
            ExtensionRegistration.append(ADDON_ASSEMBLY_ORDER, recipe.templateId());
        }
        ExtensionRegistration.put(ADDON_EXACT_ASSEMBLY, recipe.templateId(), recipe);
    }

    /**
     * Registers a tag-based UU Assembly Bench fallback producing the placed template item itself.
     */
    public static void registerTagAssembly(String tag, int uuCost, int outputCount) {
        String normalized = normalizeTag(tag);
        if (normalized.isEmpty() || uuCost <= 0 || outputCount <= 0) {
            throw new IllegalArgumentException(
                    "Invalid UU tag assembly: tag="
                            + tag
                            + ", uuCost="
                            + uuCost
                            + ", outputCount="
                            + outputCount);
        }
        ExtensionRegistration.append(
                ADDON_TAG_ASSEMBLY, new TagAssembly(normalized, uuCost, outputCount));
    }

    private static String normalizeTag(String tag) {
        if (tag == null) return "";
        String trimmed = tag.trim();
        return trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
    }

    /** Clears addon UU scan/assembly entries; intended strictly for isolated unit tests. */
    public static void clearAddonsForTest() {
        ADDON_EXACT_SCAN_COSTS.clear();
        ADDON_TAG_SCAN_COSTS.clear();
        ADDON_EXACT_ASSEMBLY.clear();
        ADDON_ASSEMBLY_ORDER.clear();
        ADDON_TAG_ASSEMBLY.clear();
    }

    /**
     * Resolves the UU-Matter scan/replication cost in microliters for {@code itemId}, checking
     * addon and built-in exact items first and falling back to common-tag equivalence when {@code
     * matchesTag} is supplied.
     */
    public static int scanCostMicroliters(String itemId, Predicate<String> matchesTag) {
        if (itemId == null || itemId.isEmpty()) {
            return 0;
        }
        var catalog = active;
        Integer addonExact = ADDON_EXACT_SCAN_COSTS.get(itemId);
        if (addonExact != null && catalog.available().test(itemId)) {
            return addonExact;
        }
        Integer exact = catalog.scanCosts().get(itemId);
        if (exact != null) {
            return exact;
        }
        if (matchesTag != null && catalog.available().test(itemId)) {
            for (var entry : ADDON_TAG_SCAN_COSTS) {
                if (ProcessingMachine.matchesTagAlias(entry.tag(), matchesTag)) {
                    return entry.microliters();
                }
            }
            for (var entry : TAG_SCAN_COSTS) {
                if (ProcessingMachine.matchesTagAlias(entry.tag(), matchesTag)) {
                    return entry.microliters();
                }
            }
        }
        return 0;
    }

    /**
     * Resolves the UU Assembly Bench recipe for a template item, checking addon and built-in exact
     * templates first and falling back to common-tag equivalents (producing the placed template
     * item itself).
     */
    public static AssemblyRecipe assemblyRecipe(String templateId, Predicate<String> matchesTag) {
        if (templateId == null || templateId.isEmpty()) {
            return null;
        }
        var catalog = active;
        var addonExact = ADDON_EXACT_ASSEMBLY.get(templateId);
        if (addonExact != null && catalog.accepts(addonExact)) {
            return addonExact;
        }
        var exact = catalog.assembly().get(templateId);
        if (exact != null) {
            return exact;
        }
        if (matchesTag != null && catalog.available().test(templateId)) {
            for (var entry : ADDON_TAG_ASSEMBLY) {
                if (ProcessingMachine.matchesTagAlias(entry.tag(), matchesTag)) {
                    return new AssemblyRecipe(
                            templateId, entry.uuCost(), templateId, entry.outputCount());
                }
            }
            for (var entry : TAG_ASSEMBLY) {
                if (ProcessingMachine.matchesTagAlias(entry.tag(), matchesTag)) {
                    return new AssemblyRecipe(
                            templateId, entry.uuCost(), templateId, entry.outputCount());
                }
            }
        }
        return null;
    }

    /** Returns all canonical and addon UU Assembly Bench recipes in display order. */
    public static List<AssemblyRecipe> allAssemblyRecipes() {
        var catalog = active;
        var merged = new LinkedHashMap<>(catalog.assembly());
        for (String id : ADDON_ASSEMBLY_ORDER) {
            var recipe = ADDON_EXACT_ASSEMBLY.get(id);
            if (recipe != null && catalog.accepts(recipe)) {
                merged.put(id, recipe);
            }
        }
        return List.copyOf(merged.values());
    }

    /** Exact per-item price and the smallest equivalent batch for viewers limited to whole mB. */
    public record ReplicationRecipe(String itemId, int microliters, int batchMb, int batchCount) {}

    /** Lists the exact scan prices after applying optional item checks and addon overrides. */
    public static List<ReplicationRecipe> allReplicationRecipes() {
        var catalog = active;
        var merged = new LinkedHashMap<>(catalog.scanCosts());
        ADDON_EXACT_SCAN_COSTS.forEach(
                (id, cost) -> {
                    if (catalog.available().test(id)) merged.put(id, cost);
                });
        var result = new ArrayList<ReplicationRecipe>(merged.size());
        merged.forEach(
                (id, cost) -> {
                    int divisor = 1000;
                    int remainder = cost % divisor;
                    while (remainder != 0) {
                        int next = divisor % remainder;
                        divisor = remainder;
                        remainder = next;
                    }
                    result.add(new ReplicationRecipe(id, cost, cost / divisor, 1000 / divisor));
                });
        return List.copyOf(result);
    }

    /**
     * Replaces both UU catalogs on load or reload. Until the registry is bound (null), only
     * Minecraft and Machinera entries are available.
     */
    public static void setPresenceFilter(RecipePresenceFilter filter) {
        active = selectCatalog(filter);
    }

    private static Catalog selectCatalog(RecipePresenceFilter filter) {
        if (filter == RecipePresenceFilter.ALLOW_ALL) return BUILTIN;
        Predicate<String> available = id -> isAvailable(id, filter);
        var costs = new LinkedHashMap<>(BUILTIN.scanCosts());
        costs.keySet().removeIf(available.negate());
        var assembly = new LinkedHashMap<>(BUILTIN.assembly());
        var catalog = new Catalog(costs, assembly, available);
        assembly.values().removeIf(recipe -> !catalog.accepts(recipe));
        return catalog;
    }

    // The same checks apply to tag matches and addon overrides, including cross-mod outputs.
    private static boolean isAvailable(String id, RecipePresenceFilter filter) {
        int colon = id.indexOf(':');
        if (colon <= 0) return false;
        String owner = id.substring(0, colon);
        boolean base = owner.equals("minecraft") || owner.equals("mhera");
        if (filter == null) return base;
        if (!base && !filter.isModLoaded(owner)) return false;
        String bridge =
                switch (owner) {
                    case "twilightforest", "aether", "cataclysm", "iceandfire" -> "avera";
                    case "farmersdelight", "kaleidoscope_cookery", "kaleidoscope_tavern" -> "cvera";
                    default -> null;
                };
        return (bridge == null || filter.isModLoaded(bridge)) && filter.itemExists(id);
    }

    private static Catalog loadCatalog() {
        var costs = new LinkedHashMap<String, Integer>();
        var assembly = new LinkedHashMap<String, AssemblyRecipe>();
        // The original starter template is the only one which produces a different item.
        String uu = "mhera:uu_matter";
        assembly.put(uu, new AssemblyRecipe(uu, 1, "minecraft:oak_log", 8));
        for (String row : IndustrialMaterials.rows("uu-values.tsv")) {
            String[] fields = row.split("\t", -1);
            String id = fields[0];
            if (fields.length != 4
                    || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")
                    || costs.containsKey(id)
                    || assembly.containsKey(id)) {
                throw new IllegalStateException("Malformed or duplicate UU entry: " + row);
            }
            int solid = Integer.parseInt(fields[1]);
            int count = Integer.parseInt(fields[2]);
            int microliters = Integer.parseInt(fields[3]);
            if (solid < 0
                    || solid > 64
                    || count < 0
                    || count > 64
                    || (solid == 0) != (count == 0)
                    || microliters < 0
                    || microliters > 16_000_000
                    || (solid == 0 && microliters == 0)) {
                throw new IllegalStateException("Invalid UU price or stack size: " + row);
            }
            if (solid > 0) {
                assembly.put(id, new AssemblyRecipe(id, solid, id, count));
            }
            if (microliters > 0) {
                costs.put(id, microliters);
            }
        }
        return new Catalog(costs, assembly, id -> true);
    }
}
