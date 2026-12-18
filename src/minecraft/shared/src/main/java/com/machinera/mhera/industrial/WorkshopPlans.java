package com.machinera.mhera.industrial;

import com.machinera.mhera.content.UuValues;
import com.machinera.mhera.industrial.WorkshopRecipes.Recipe;
import com.machinera.mhera.industrial.WorkshopRecipes.Stack;
import com.machinera.mhera.logistics.CellFamily;
import com.machinera.mhera.logistics.TransportPlatform;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

final class WorkshopPlans {
    private WorkshopPlans() {}

    static boolean acceptsUuTemplate(ItemStack item) {
        return !item.isEmpty()
                && UuValues.assemblyRecipe(
                                WorkshopPlatform.itemId(item),
                                tag -> WorkshopPlatform.tagged(item, tag))
                        != null;
    }

    record Input(int slot, int count) {}

    record Liquid(String id, int amount) {
        static final Liquid EMPTY = new Liquid("", 0);
    }

    record Job(
            String key,
            List<Input> input,
            List<ItemStack> products,
            Liquid requested,
            Liquid product,
            int duration,
            int heat,
            Liquid gasPerTick) {}

    static Job plan(WorkshopNode node, ServerLevel level) {
        var kind = node.kind;
        if (kind == WorkshopKind.INDUCTION) {
            return smelting(node, level);
        }
        if (kind == WorkshopKind.RECYCLER) {
            var input = node.inventory.getItem(0);
            if (!input.isEmpty()) {
                return new Job(
                        "recycle/" + WorkshopPlatform.itemId(input),
                        List.of(new Input(0, 1)),
                        WorkshopPlatform.excludedFromRecycling(input)
                                ? List.of()
                                : List.of(WorkshopPlatform.stack("mhera:scrap", 1)),
                        Liquid.EMPTY,
                        Liquid.EMPTY,
                        kind.duration,
                        0,
                        Liquid.EMPTY);
            }
            return null;
        }
        if (kind == WorkshopKind.CANNER && (node.mode == 1 || node.mode == 2)) {
            return container(node, 0, node.mode == 1);
        }
        if (kind == WorkshopKind.UU_ASSEMBLY) {
            var template = node.inventory.getItem(0);
            var supply = node.inventory.getItem(1);
            var recipe =
                    UuValues.assemblyRecipe(
                            WorkshopPlatform.itemId(template),
                            tag -> WorkshopPlatform.tagged(template, tag));
            if (recipe == null
                    || !WorkshopPlatform.itemId(supply).equals("mhera:uu_matter")
                    || supply.getCount() < recipe.uuCost()) {
                return null;
            }
            var product = WorkshopPlatform.stack(recipe.outputId(), recipe.outputCount());
            return product.isEmpty()
                    ? null
                    : new Job(
                            "uu_assembly/" + recipe.outputId(),
                            List.of(new Input(1, recipe.uuCost())),
                            List.of(product),
                            Liquid.EMPTY,
                            Liquid.EMPTY,
                            kind.duration,
                            0,
                            Liquid.EMPTY);
        }
        if (kind == WorkshopKind.CLASSIC_CANNER) {
            var fuel = classicFuel(node);
            if (fuel != null) {
                return fuel;
            }
        }
        if (kind == WorkshopKind.FLUID_BOTTLER) {
            var filling = container(node, 0, true);
            return filling == null ? container(node, 1, false) : filling;
        }
        if (kind == WorkshopKind.BLAST_FURNACE) {
            return blastFurnace(node);
        }
        if (kind == WorkshopKind.ALLOY_FURNACE) {
            return AlloyFurnace.plan(node.inventory);
        }
        if (kind == WorkshopKind.CANNER && node.mode == 3) {
            return cannerEnrich(node);
        }
        for (var recipe : WorkshopRecipes.forType(kind.recipes(node.mode))) {
            var job = parsed(node, recipe);
            if (job != null) {
                return job;
            }
        }
        if ("canner_bottle".equals(kind.recipes(node.mode))) {
            return dynamicFoodCanning(node);
        }
        return null;
    }

    private static Job dynamicFoodCanning(WorkshopNode node) {
        int slots = node.kind.inputs(node.mode);
        if (slots < 2) {
            return null;
        }
        int canSlot = -1;
        int foodSlot = -1;
        for (int slot = 0; slot < slots; slot++) {
            var stack = node.inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            if (canSlot < 0 && WorkshopPlatform.itemId(stack).equals("mhera:tin_can")) {
                canSlot = slot;
            } else if (foodSlot < 0 && cannedServings(stack) > 0) {
                foodSlot = slot;
            }
        }
        if (canSlot < 0 || foodSlot < 0) {
            return null;
        }
        var cans = node.inventory.getItem(canSlot);
        var food = node.inventory.getItem(foodSlot);
        if (hasExplicitTinCanRecipe(
                        WorkshopRecipes.builtinForType(WorkshopRecipeRegistry.CANNER_BOTTLE),
                        ingredient -> matches(food, ingredient))
                || hasExplicitTinCanRecipe(
                        WorkshopRecipes.forType(WorkshopRecipeRegistry.CANNER_BOTTLE),
                        ingredient -> matches(food, ingredient))) {
            return null;
        }
        int servings = cannedServings(food);
        if (servings <= 0 || cans.getCount() < servings) {
            return null;
        }
        var output = WorkshopPlatform.stack("mhera:filled_tin_can", servings);
        return output.isEmpty()
                ? null
                : new Job(
                        "canner_bottle/food/" + WorkshopPlatform.itemId(food),
                        List.of(new Input(canSlot, servings), new Input(foodSlot, 1)),
                        List.of(output),
                        Liquid.EMPTY,
                        Liquid.EMPTY,
                        node.kind.duration,
                        0,
                        Liquid.EMPTY);
    }

    static boolean hasExplicitTinCanRecipe(List<Recipe> recipes, Predicate<Stack> foodMatches) {
        for (var recipe : recipes) {
            if (recipe.inputs().size() < 2) {
                continue;
            }
            boolean usesTinCan = false;
            boolean usesFood = false;
            for (var ingredient : recipe.inputs()) {
                if ("mhera:tin_can".equals(ingredient.id())) {
                    usesTinCan = true;
                } else if (foodMatches.test(ingredient)) {
                    usesFood = true;
                }
            }
            if (usesTinCan && usesFood) {
                return true;
            }
        }
        return false;
    }

    private static boolean excludedFromFoodCanning(ItemStack item) {
        return WorkshopPlatform.tagged(item, "mhera:exclude_from_food_canning");
    }

    static int cannedServings(ItemStack item) {
        if (item.isEmpty()) return 0;
        String id = WorkshopPlatform.itemId(item);
        if (id.equals("mhera:tin_can")
                || id.equals("mhera:filled_tin_can")
                || id.equals("mhera:terra_wart")
                || excludedFromFoodCanning(item)) {
            return 0;
        }
        int nutrition = WorkshopPlatform.foodNutrition(item);
        return nutrition <= 0 ? 0 : Math.min(64, nutrition);
    }

    private static Job classicFuel(WorkshopNode node) {
        int cells = -1;
        int can = -1;
        for (int slot = 0; slot < 2; slot++) {
            var item = node.inventory.getItem(slot);
            String id = WorkshopPlatform.itemId(item);
            if (id.equals("mhera:coalfuel_cell") && item.getCount() >= 6) {
                cells = slot;
            }
            if (id.equals("mhera:empty_fuel_can")) {
                can = slot;
            }
        }
        return cells >= 0 && can >= 0
                ? new Job(
                        "classic_canner/coal_fuel",
                        List.of(new Input(cells, 6), new Input(can, 1)),
                        List.of(WorkshopPlatform.classicFuelCan(15288)),
                        Liquid.EMPTY,
                        Liquid.EMPTY,
                        node.kind.duration,
                        0,
                        Liquid.EMPTY)
                : null;
    }

    static String blastGasId(Recipe recipe) {
        return recipe.inputs().size() >= 2 ? recipe.inputs().get(0).id() : "mhera:air";
    }

    static int blastItemStart(Recipe recipe) {
        return recipe.inputs().size() >= 2 ? 1 : 0;
    }

    static Recipe selectBlastRecipe(
            List<Recipe> recipes,
            Predicate<Stack> itemMatches,
            String tankFluid,
            int tankAmount,
            int progress,
            String lastRecipe,
            BiPredicate<String, String> fluidMatches) {
        if (tankAmount > 0) {
            for (var recipe : recipes) {
                int start = blastItemStart(recipe);
                if (start >= recipe.inputs().size()) {
                    continue;
                }
                if (!fluidMatches.test(tankFluid, blastGasId(recipe))) {
                    continue;
                }
                if (itemMatches.test(recipe.inputs().get(start))) {
                    return recipe;
                }
            }
            return null;
        }
        if (progress > 0 && lastRecipe != null && !lastRecipe.isEmpty()) {
            for (var recipe : recipes) {
                if (!recipe.id().equals(lastRecipe)) {
                    continue;
                }
                int start = blastItemStart(recipe);
                if (start < recipe.inputs().size()
                        && itemMatches.test(recipe.inputs().get(start))) {
                    return recipe;
                }
                return null;
            }
        }
        return null;
    }

    private static Job blastFurnace(WorkshopNode node) {
        var feed = node.inventory.getItem(0);
        if (feed.isEmpty()) {
            return null;
        }
        var recipe =
                selectBlastRecipe(
                        WorkshopRecipes.forType(node.kind.recipes(node.mode)),
                        expected -> feed.getCount() >= expected.count() && matches(feed, expected),
                        node.inlet.id,
                        node.inlet.amount,
                        node.progress,
                        node.lastRecipe,
                        WorkshopThermal::matchesCanonical);
        if (recipe == null) {
            return null;
        }
        var expected = recipe.inputs().get(blastItemStart(recipe));
        var products =
                recipe.outputs().stream()
                        .map(stack -> WorkshopPlatform.stack(stack.id(), stack.count()))
                        .toList();
        int duration = recipe.value("duration");
        int perTick = recipe.value("fluid");
        var gas = perTick > 0 ? new Liquid(blastGasId(recipe), perTick) : Liquid.EMPTY;
        return new Job(
                recipe.id(),
                List.of(new Input(0, expected.count())),
                products,
                Liquid.EMPTY,
                Liquid.EMPTY,
                duration > 0 ? duration : node.kind.duration,
                recipe.value("minHeat"),
                gas);
    }

    static Recipe selectEnrichRecipe(
            List<Recipe> recipes,
            Predicate<Recipe> itemMatches,
            String tankFluid,
            int tankAmount,
            BiPredicate<String, String> fluidMatches) {
        if (tankAmount <= 0 || tankFluid == null || tankFluid.isEmpty()) {
            return null;
        }
        Recipe partialFluidMatch = null;
        for (var recipe : recipes) {
            if (recipe.inputs().size() < 2 || recipe.outputs().isEmpty()) {
                continue;
            }
            var requiredFluid = recipe.inputs().get(0);
            if (!fluidMatches.test(tankFluid, requiredFluid.id())) {
                continue;
            }
            if (!itemMatches.test(recipe)) {
                continue;
            }
            if (tankAmount >= requiredFluid.count()) {
                return recipe;
            }
            if (partialFluidMatch == null) {
                partialFluidMatch = recipe;
            }
        }
        return partialFluidMatch;
    }

    private static Job cannerEnrich(WorkshopNode node) {
        var recipe =
                selectEnrichRecipe(
                        WorkshopRecipes.forType(node.kind.recipes(node.mode)),
                        candidate -> inputs(node, candidate, 1) != null,
                        node.inlet.id,
                        node.inlet.amount,
                        WorkshopThermal::matchesCanonical);
        if (recipe == null) {
            return null;
        }
        var inputs = inputs(node, recipe, 1);
        if (inputs == null || inputs.isEmpty()) {
            return null;
        }
        var requested = liquid(recipe.inputs().get(0));
        var product = liquid(recipe.outputs().get(0));
        if (inputs.size() == 1) {
            var job = enrichContainer(node, recipe, inputs.get(0), requested, product);
            if (job != null) {
                return job;
            }
        }
        int duration = recipe.value("duration");
        return new Job(
                recipe.id(),
                inputs,
                List.of(),
                requested,
                product,
                duration > 0 ? duration : node.kind.duration,
                recipe.value("minHeat"),
                Liquid.EMPTY);
    }

    private static Job parsed(WorkshopNode node, Recipe recipe) {
        if (recipe.value("hardness") > node.bladeHardness()) {
            return null;
        }
        var inputs = inputs(node, recipe, 0);
        return inputs == null ? null : job(node.kind, recipe, inputs);
    }

    static Job job(WorkshopKind kind, Recipe recipe, List<Input> inputs) {
        Liquid requested =
                kind == WorkshopKind.ORE_WASHER
                        ? new Liquid("minecraft:water", recipe.value("amount"))
                        : Liquid.EMPTY;
        List<ItemStack> products =
                recipe.outputs().stream()
                        .map(stack -> WorkshopPlatform.stack(stack.id(), stack.count()))
                        .toList();
        int duration = recipe.value("duration");
        return new Job(
                recipe.id(),
                inputs,
                products,
                requested,
                Liquid.EMPTY,
                duration > 0 ? duration : kind.duration,
                recipe.value("minHeat"),
                Liquid.EMPTY);
    }

    private static Job enrichContainer(
            WorkshopNode node, Recipe recipe, Input additive, Liquid requested, Liquid product) {
        if (additive.slot() == 0) return null;
        var vessel = node.inventory.getItem(0);
        if (!WorkshopPlatform.canSupplyContainer(vessel, true)) return null;
        var tank = new WorkshopNode.Tank(product.amount());
        tank.fill(product.id(), product.amount(), false);
        var filled = WorkshopPlatform.fillContainer(tank, vessel);
        if (filled == null
                || filled.stack().isEmpty()
                || filled.liquid().amount() != product.amount()) return null;
        int duration = recipe.value("duration");
        return new Job(
                recipe.id() + "/container/" + WorkshopPlatform.itemId(vessel),
                List.of(additive, new Input(0, 1)),
                List.of(filled.stack()),
                requested,
                Liquid.EMPTY,
                duration > 0 ? duration : node.kind.duration,
                0,
                Liquid.EMPTY);
    }

    private static List<Input> inputs(WorkshopNode node, Recipe recipe, int start) {
        var result = new ArrayList<Input>();
        int used = 0;
        for (int index = start; index < recipe.inputs().size(); index++) {
            var expected = recipe.inputs().get(index);
            int slot = matchingSlot(node, recipe, index, used);
            if (slot < 0) {
                return null;
            }
            result.add(new Input(slot, expected.count()));
            used |= 1 << slot;
        }
        return List.copyOf(result);
    }

    private static int matchingSlot(WorkshopNode node, Recipe recipe, int ingredient, int used) {
        var expected = recipe.inputs().get(ingredient);
        int slots = node.kind.inputs(node.mode);
        for (int index = 0; index < slots; index++) {
            // Enrichment accepts an old save with its additive in slot 0.
            int slot = node.kind == WorkshopKind.CANNER && node.mode == 3 ? 1 - index : index;
            var item = node.inventory.getItem(slot);
            if ((used & (1 << slot)) == 0 && item.getCount() >= expected.count()) {
                if (matches(item, expected) && acceptsStack(recipe, ingredient, item)) {
                    return slot;
                }
            }
        }
        return -1;
    }

    private static boolean acceptsStack(Recipe recipe, int ingredient, ItemStack item) {
        return (recipe.value(WorkshopRecipe.DEFAULT_CANNING_INPUTS) & (1 << ingredient)) == 0
                || WorkshopContainers.plain(item);
    }

    // Classic manual slots are intentionally unordered (including the coal-fuel path).
    static boolean acceptsClassicPair(ItemStack item, ItemStack other) {
        if (other.isEmpty()) return true;
        // Either slot can hold the tin. A matching explicit recipe still takes precedence.
        boolean guarded =
                (WorkshopPlatform.itemId(other).equals("mhera:tin_can")
                                && excludedFromFoodCanning(item))
                        || (WorkshopPlatform.itemId(item).equals("mhera:tin_can")
                                && excludedFromFoodCanning(other));
        for (var recipe : WorkshopRecipes.forType(WorkshopRecipeRegistry.CANNER_BOTTLE)) {
            if (recipe.inputs().size() != 2) continue;
            for (int index = 0; index < 2; index++) {
                if (!matches(item, recipe.inputs().get(index))
                        || !matches(other, recipe.inputs().get(1 - index))) continue;
                if (acceptsStack(recipe, index, item) && acceptsStack(recipe, 1 - index, other))
                    return true;
                guarded = true;
            }
        }
        return !guarded;
    }

    // The same food may still be a valid input to an unguarded tin-can recipe. Only narrow
    // admission when the other slot selects a guarded pair, regardless of insertion order.
    static boolean acceptsCanningInput(
            WorkshopKind kind, int mode, int slot, ItemStack item, ItemStack other) {
        if (slot < 0 || slot >= kind.inputs(mode) || item.isEmpty()) return false;
        if (kind == WorkshopKind.CANNER) {
            if (mode == 1 || mode == 2)
                return WorkshopContainers.accepts(item, mode == 1, kind.outputVolume());
            if (mode == 3 && slot == 0) return WorkshopPlatform.canSupplyContainer(item, true);
        }
        int ingredient = kind == WorkshopKind.SOLID_CANNER ? 1 - slot : slot;
        boolean canning = WorkshopRecipeRegistry.CANNER_BOTTLE.equals(kind.recipes(mode));
        boolean fallback = canning && ingredient == 1 && cannedServings(item) > 0;
        boolean guarded = false;
        for (var recipe : WorkshopRecipes.forType(kind.recipes(mode))) {
            if (ingredient >= recipe.inputs().size()
                    || !matches(item, recipe.inputs().get(ingredient))) continue;
            boolean valid = acceptsStack(recipe, ingredient, item);
            if (canning
                    && !other.isEmpty()
                    && recipe.inputs().size() == 2
                    && matches(other, recipe.inputs().get(1 - ingredient))) {
                if (valid && acceptsStack(recipe, 1 - ingredient, other)) return true;
                guarded = true;
            }
            fallback |= valid;
        }
        return !guarded && fallback;
    }

    static boolean rejectsFilledEmptyCell(String itemId, String expectedId, boolean containsFluid) {
        return containsFluid
                && (CellFamily.isEmptyShell(itemId) || CellFamily.isEmptyShell(expectedId));
    }

    static boolean matches(ItemStack item, Stack expected) {
        String id = WorkshopPlatform.itemId(item);
        if (rejectsFilledEmptyCell(id, expected.id(), TransportPlatform.cellContainsFluid(item))) {
            return false;
        }
        if (expected.id().startsWith("#")) {
            String tag = expected.id().substring(1);
            return WorkshopPlatform.tagged(item, tag) || WorkshopRecipes.knownMember(tag, id);
        }
        return expected.id().equals(id);
    }

    static boolean validAutomationInput(
            WorkshopNode node, ServerLevel level, int slot, ItemStack item) {
        if (!node.inventory.canPlaceItem(slot, item)) {
            return false;
        }
        return switch (node.kind) {
            case INDUCTION -> !WorkshopPlatform.smelt(level, item).isEmpty();
            case PUMP,
                    ALLOY_FURNACE,
                    FLUID_BOTTLER,
                    FLUID_RECYCLER,
                    FLUID_SPREADER,
                    ELECTROLYZER,
                    RECYCLER,
                    UU_ASSEMBLY,
                    ORE_WASHER,
                    CANNER,
                    SOLID_CANNER,
                    SOLID_HEAT,
                    FLUID_HEAT,
                    SEMIFLUID,
                    RADIOISOTOPE_HEAT,
                    CLASSIC_ELECTROLYZER,
                    MASS_FABRICATOR,
                    CLASSIC_MASS,
                    MATTER_GENERATOR,
                    UU_SCANNER,
                    COKE_KILN,
                    COKE_HATCH ->
                    true;
            case BLAST_FURNACE ->
                    slot == WorkshopInventory.AUX_SLOT || storedInput(node.kind, node.mode, item);
            case CLASSIC_CANNER -> {
                String id = WorkshopPlatform.itemId(item);
                yield (slot == 0
                                ? id.equals("mhera:coalfuel_cell")
                                : id.equals("mhera:empty_fuel_can"))
                        || acceptsCanningInput(
                                node.kind, node.mode, slot, item, node.inventory.getItem(1 - slot));
            }
            default -> storedInput(node.kind, node.mode, item);
        };
    }

    static boolean storedInput(WorkshopKind kind, int mode, ItemStack item) {
        boolean skipLeadingFluid =
                kind == WorkshopKind.BLAST_FURNACE || (kind == WorkshopKind.CANNER && mode == 3);
        return WorkshopRecipes.forType(kind.recipes(mode)).stream()
                .flatMap(
                        recipe ->
                                skipLeadingFluid && recipe.inputs().size() >= 2
                                        ? recipe.inputs().stream().skip(1)
                                        : recipe.inputs().stream())
                .anyMatch(input -> matches(item, input));
    }

    private static Liquid liquid(Stack stack) {
        return new Liquid(stack.id(), stack.count());
    }

    private static Job smelting(WorkshopNode node, ServerLevel level) {
        var inputs = new ArrayList<Input>();
        var products = new ArrayList<ItemStack>();
        var key = new StringBuilder("smelt");
        for (int slot = 0; slot < 2; slot++) {
            var item = node.inventory.getItem(slot);
            var output = WorkshopPlatform.smelt(level, item);
            if (!output.isEmpty() && node.canOutputTo(slot, output)) {
                key.append('/').append(slot).append('/').append(WorkshopPlatform.itemId(item));
                inputs.add(new Input(slot, 1));
                products.add(output);
            }
        }
        return inputs.isEmpty()
                ? null
                : new Job(
                        key.toString(),
                        List.copyOf(inputs),
                        List.copyOf(products),
                        Liquid.EMPTY,
                        Liquid.EMPTY,
                        node.kind.duration,
                        0,
                        Liquid.EMPTY);
    }

    private static Job container(WorkshopNode node, int slot, boolean filling) {
        var item = node.inventory.getItem(slot);
        if (item.isEmpty()) {
            return null;
        }
        var moved = WorkshopContainers.simulate(filling ? node.inlet : node.outlet, item, filling);
        if (moved == null || moved.stack().isEmpty()) {
            return null;
        }
        return new Job(
                "container/"
                        + slot
                        + "/"
                        + filling
                        + "/"
                        + WorkshopPlatform.itemId(item)
                        + "/"
                        + moved.liquid().id(),
                List.of(new Input(slot, 1)),
                List.of(moved.stack()),
                filling ? moved.liquid() : Liquid.EMPTY,
                filling ? Liquid.EMPTY : moved.liquid(),
                node.kind.duration,
                0,
                Liquid.EMPTY);
    }

    record ContainerResult(ItemStack stack, Liquid liquid) {}
}
