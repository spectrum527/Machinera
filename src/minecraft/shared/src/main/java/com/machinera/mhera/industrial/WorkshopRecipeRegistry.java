package com.machinera.mhera.industrial;

import com.machinera.mhera.api.ExtensionRegistration;
import com.machinera.mhera.content.CompatMaterialVisibility;
import com.machinera.mhera.content.RecyclerRules;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiPredicate;
import net.minecraft.world.item.ItemStack;

/**
 * Public thread-safe registry for Machinera workshop recipes, dynamic datapack recipe overlays,
 * recipe filters, recycler exclusions, and block cutter blade hardnesses.
 */
public final class WorkshopRecipeRegistry {
    public static final String METAL_FORMER_EXTRUDING = "metal_former_extruding";
    public static final String METAL_FORMER_ROLLING = "metal_former_rolling";
    public static final String METAL_FORMER_CUTTING = "metal_former_cutting";
    public static final String ORE_WASHER = "ore_washer";
    public static final String CENTRIFUGE = "centrifuge";
    public static final String BLAST_FURNACE = "blast_furnace";

    /** Unordered, two- or three-ingredient alloys with one solid output. */
    public static final String ALLOY_FURNACE = "alloy_furnace";

    public static final String BLOCK_CUTTER = "block_cutter";
    public static final String CANNER_BOTTLE = "canner_bottle";
    public static final String CANNER_ENRICH = "canner_enrich";

    private static final Object LOCK = new Object();
    private static final Map<String, List<WorkshopRecipe>> STATIC_ADDONS = new LinkedHashMap<>();
    private static final Map<String, Map<String, List<WorkshopRecipe>>> DYNAMIC_ADDONS =
            new LinkedHashMap<>();
    private static final List<BiPredicate<String, WorkshopRecipe>> FILTERS =
            new CopyOnWriteArrayList<>();
    private static final AtomicLong REVISION = new AtomicLong(1);
    private static volatile long cachedRevision = -1;
    private static volatile Map<String, List<WorkshopRecipe>> publicCache =
            new ConcurrentHashMap<>();
    private static volatile Map<String, List<WorkshopRecipes.Recipe>> internalCache =
            new ConcurrentHashMap<>();

    private static final Map<String, Integer> BUILTIN_BLADES =
            Map.of(
                    "mhera:iron_cutting_blade", 3,
                    "mhera:steel_cutting_blade", 6,
                    "mhera:diamond_cutting_blade", 9);
    private static final Map<String, Integer> ADDON_BLADES = new ConcurrentHashMap<>();

    private WorkshopRecipeRegistry() {}

    /** Registers a static addon recipe for {@code machineType} (e.g. {@code "centrifuge"}). */
    public static void registerAddon(String machineType, WorkshopRecipe recipe) {
        Objects.requireNonNull(machineType, "machineType");
        Objects.requireNonNull(recipe, "recipe");
        if (machineType.isBlank()) {
            throw new IllegalArgumentException("machineType must not be blank");
        }
        String key = machineType.trim();
        synchronized (LOCK) {
            ExtensionRegistration.beforeChange(
                    LOCK, STATIC_ADDONS, key, ArrayList::new, WorkshopRecipeRegistry::bumpRevision);
            STATIC_ADDONS.computeIfAbsent(key, ignored -> new ArrayList<>()).add(recipe);
            bumpRevision();
        }
    }

    /** Registers multiple static addon recipes for {@code machineType}. */
    public static void registerAddon(String machineType, List<WorkshopRecipe> recipes) {
        if (recipes == null || recipes.isEmpty()) return;
        Objects.requireNonNull(machineType, "machineType");
        if (machineType.isBlank()) {
            throw new IllegalArgumentException("machineType must not be blank");
        }
        String key = machineType.trim();
        synchronized (LOCK) {
            ExtensionRegistration.beforeChange(
                    LOCK, STATIC_ADDONS, key, ArrayList::new, WorkshopRecipeRegistry::bumpRevision);
            var list = STATIC_ADDONS.computeIfAbsent(key, ignored -> new ArrayList<>());
            for (var recipe : recipes) {
                if (recipe != null) list.add(recipe);
            }
            bumpRevision();
        }
    }

    /**
     * Replaces all dynamic recipes owned by {@code ownerId} for {@code machineType} (for example
     * during datapack reload) without disturbing other addons or static registrations.
     */
    public static void replaceDynamicRecipes(
            String ownerId, String machineType, List<WorkshopRecipe> recipes) {
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(machineType, "machineType");
        if (ownerId.isBlank() || machineType.isBlank()) {
            throw new IllegalArgumentException("ownerId and machineType must not be blank");
        }
        String owner = ownerId.trim();
        String machine = machineType.trim();
        var clean = new ArrayList<WorkshopRecipe>();
        if (recipes != null) {
            for (var recipe : recipes) {
                if (recipe != null) clean.add(recipe);
            }
        }
        synchronized (LOCK) {
            ExtensionRegistration.beforeChange(
                    LOCK,
                    DYNAMIC_ADDONS,
                    owner,
                    LinkedHashMap::new,
                    WorkshopRecipeRegistry::bumpRevision);
            if (clean.isEmpty()) {
                var ownerMap = DYNAMIC_ADDONS.get(owner);
                if (ownerMap != null) ownerMap.remove(machine);
            } else {
                DYNAMIC_ADDONS
                        .computeIfAbsent(owner, ignored -> new LinkedHashMap<>())
                        .put(machine, List.copyOf(clean));
            }
            bumpRevision();
        }
    }

    /** Removes all dynamic recipes registered under {@code ownerId}. */
    public static void clearDynamicRecipes(String ownerId) {
        if (ownerId == null || ownerId.isBlank()) return;
        synchronized (LOCK) {
            ExtensionRegistration.beforeChange(
                    LOCK,
                    DYNAMIC_ADDONS,
                    ownerId.trim(),
                    LinkedHashMap::new,
                    WorkshopRecipeRegistry::bumpRevision);
            if (DYNAMIC_ADDONS.remove(ownerId.trim()) != null) {
                bumpRevision();
            }
        }
    }

    /**
     * Registers a filter predicate applied to all workshop recipes (built-in and addon) across both
     * machine execution and JEI/EMI. Return {@code true} to allow/keep the recipe or {@code false}
     * to suppress it.
     */
    public static void registerFilter(BiPredicate<String, WorkshopRecipe> filter) {
        ExtensionRegistration.onFailure(WorkshopRecipeRegistry::bumpRevision);
        ExtensionRegistration.append(FILTERS, Objects.requireNonNull(filter, "filter"));
        bumpRevision();
    }

    /**
     * Invalidates the cached public and internal workshop recipe lists so dynamic condition filters
     * (such as config-driven toggles reloaded via {@code /reload}) take effect immediately across
     * machine execution and JEI/EMI.
     */
    public static void invalidateCache() {
        bumpRevision();
    }

    /**
     * Returns all active recipes for {@code machineType} (built-in + static + dynamic, filtered).
     */
    public static List<WorkshopRecipe> recipesFor(String machineType) {
        if (machineType == null || machineType.isBlank()) {
            return List.of();
        }
        ensureCacheCurrent();
        return publicCache.computeIfAbsent(machineType, WorkshopRecipeRegistry::computePublic);
    }

    static List<WorkshopRecipes.Recipe> internalRecipesFor(String machineType) {
        if (machineType == null || machineType.isBlank()) {
            return List.of();
        }
        ensureCacheCurrent();
        return internalCache.computeIfAbsent(machineType, WorkshopRecipeRegistry::computeInternal);
    }

    /** Returns whether {@code stack} is excluded from generating scrap in the Recycler. */
    public static boolean isExcludedFromRecycling(ItemStack stack) {
        return WorkshopPlatform.excludedFromRecycling(stack);
    }

    /**
     * Registers an item ID or tag ({@code #ns:path}) excluded from producing scrap in the Recycler.
     */
    public static void registerRecyclerBlacklist(String itemId) {
        RecyclerRules.registerBlacklist(itemId);
    }

    /**
     * Registers a Block Cutting Machine blade hardness for {@code itemId} (built-ins are 3/6/9).
     */
    public static void registerBladeHardness(String itemId, int hardness) {
        if (itemId == null || itemId.isBlank() || hardness <= 0) {
            throw new IllegalArgumentException(
                    "Invalid blade hardness: itemId=" + itemId + ", hardness=" + hardness);
        }
        ExtensionRegistration.put(ADDON_BLADES, itemId.trim(), hardness);
    }

    /**
     * Returns the cutting blade hardness for {@code itemId}, or {@code 0} if not a registered
     * blade.
     */
    public static int bladeHardness(String itemId) {
        if (itemId == null || itemId.isEmpty()) return 0;
        Integer addon = ADDON_BLADES.get(itemId);
        if (addon != null) return addon;
        return BUILTIN_BLADES.getOrDefault(itemId, 0);
    }

    /**
     * Returns the cutting blade hardness for {@code stack}, or {@code 0} if not a registered blade.
     */
    public static int bladeHardness(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : bladeHardness(WorkshopPlatform.itemId(stack));
    }

    /** Clears addon workshop recipes, filters, and blades; intended strictly for unit tests. */
    public static void clearAddonsForTest() {
        synchronized (LOCK) {
            STATIC_ADDONS.clear();
            DYNAMIC_ADDONS.clear();
            FILTERS.clear();
            ADDON_BLADES.clear();
            bumpRevision();
        }
    }

    static long revision() {
        return REVISION.get();
    }

    private static void bumpRevision() {
        REVISION.incrementAndGet();
    }

    private static void ensureCacheCurrent() {
        long rev = REVISION.get();
        if (cachedRevision != rev) {
            synchronized (LOCK) {
                long latest = REVISION.get();
                if (cachedRevision != latest) {
                    publicCache = new ConcurrentHashMap<>();
                    internalCache = new ConcurrentHashMap<>();
                    cachedRevision = latest;
                }
            }
        }
    }

    private static List<WorkshopRecipe> computePublic(String machineType) {
        var combined = new ArrayList<WorkshopRecipe>();
        var snapshot = CompatMaterialVisibility.current();
        for (var entry : snapshot.forMachine(machineType).values()) {
            var dto =
                    new WorkshopRecipe(
                            entry.id(),
                            List.of(
                                    new WorkshopIngredient(
                                            entry.input().id(), entry.input().count())),
                            entry.outputs().stream()
                                    .map(out -> new WorkshopOutput(out.id(), out.count()))
                                    .toList(),
                            entry.requirements());
            if (allowed(machineType, dto)) combined.add(dto);
        }
        for (var builtIn : WorkshopRecipes.builtinForType(machineType)) {
            if (builtIn.id().startsWith(machineType + "/compat_")) continue;
            var dto = toPublic(builtIn);
            if (allowed(machineType, dto)) {
                combined.add(dto);
            }
        }
        synchronized (LOCK) {
            var stat = STATIC_ADDONS.get(machineType);
            if (stat != null) {
                for (var recipe : stat) {
                    if (allowed(machineType, recipe)) {
                        combined.add(recipe);
                    }
                }
            }
            for (var ownerMap : DYNAMIC_ADDONS.values()) {
                var dyn = ownerMap.get(machineType);
                if (dyn != null) {
                    for (var recipe : dyn) {
                        if (allowed(machineType, recipe)) {
                            combined.add(recipe);
                        }
                    }
                }
            }
        }
        return List.copyOf(combined);
    }

    private static List<WorkshopRecipes.Recipe> computeInternal(String machineType) {
        var pub = recipesFor(machineType);
        if (pub.isEmpty()) return List.of();
        var list = new ArrayList<WorkshopRecipes.Recipe>(pub.size());
        for (var recipe : pub) {
            list.add(toInternal(recipe));
        }
        return List.copyOf(list);
    }

    private static boolean allowed(String machineType, WorkshopRecipe recipe) {
        if (ALLOY_FURNACE.equals(machineType)
                && (recipe.inputs().size() < 2
                        || recipe.inputs().size() > 3
                        || recipe.outputs().size() != 1)) return false;
        var snapshot = CompatMaterialVisibility.current();
        if (recipe.inputs().stream().anyMatch(in -> !snapshot.visible(in.id()))
                || recipe.outputs().stream().anyMatch(out -> !snapshot.visible(out.id())))
            return false;
        for (var filter : FILTERS) {
            if (!filter.test(machineType, recipe)) {
                return false;
            }
        }
        return true;
    }

    static WorkshopRecipe toPublic(WorkshopRecipes.Recipe recipe) {
        var inputs =
                recipe.inputs().stream()
                        .map(s -> new WorkshopIngredient(s.id(), s.count()))
                        .toList();
        var outputs =
                recipe.outputs().stream().map(s -> new WorkshopOutput(s.id(), s.count())).toList();
        return new WorkshopRecipe(recipe.id(), inputs, outputs, recipe.requirements());
    }

    private static WorkshopRecipes.Recipe toInternal(WorkshopRecipe recipe) {
        var inputs =
                recipe.inputs().stream()
                        .map(i -> new WorkshopRecipes.Stack(i.id(), i.count()))
                        .toList();
        var outputs =
                recipe.outputs().stream()
                        .map(o -> new WorkshopRecipes.Stack(o.id(), o.count()))
                        .toList();
        return new WorkshopRecipes.Recipe(recipe.id(), inputs, outputs, recipe.requirements());
    }
}
