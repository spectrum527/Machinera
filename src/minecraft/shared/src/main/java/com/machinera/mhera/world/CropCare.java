package com.machinera.mhera.world;

import com.machinera.mhera.api.crop.CropCareRecipes.Recipe;
import com.machinera.mhera.api.crop.CropEngine;
import com.machinera.mhera.api.crop.minecraft.CropAccess.Action;
import com.machinera.mhera.content.CropMatronLogic;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.logistics.CellPlatform;
import com.machinera.mhera.logistics.TransportPlatform;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Resolves registered materials and legacy containers into a single validated care operation. */
final class CropCare {
    private CropCare() {}

    static Recipe recipe(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return CropData.catalog()
                .care()
                .item(WorldNative.itemId(stack), tag -> WorkshopPlatform.tagged(stack, tag));
    }

    static Recipe fluidRecipe(String fluid) {
        return CropData.catalog().care().fluids().get(fluid);
    }

    static boolean supply(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String id = WorldNative.itemId(stack);
        return WorldInventory.isFertilizer(stack)
                || WorldInventory.isFertilizerSlurryBucket(stack)
                || WorldInventory.isWaterBucket(stack)
                || WorldInventory.isHerbicideBucket(stack)
                || id.equals("mhera:hydration_cell")
                || id.equals("mhera:fertilizer_slurry_cell")
                || WorldInventory.herbicideKindOf(stack) != CropMatronLogic.HerbicideKind.NONE
                || recipe(stack) != null
                || CellPlatform.isCell(stack)
                        && fluidRecipe(CellPlatform.contents(stack).id()) != null;
    }

    static CropActions.Prepared item(
            ServerLevel level, CropPlot plot, ItemStack stack, boolean automatic) {
        if (!plot.available() || stack.isEmpty()) return null;
        String id = WorldNative.itemId(stack);
        var recipe = recipe(stack);
        if (recipe != null) {
            if (stack.getCount() < recipe.quantity()) return null;
            var returns = CropActions.produce(recipe.remainders());
            if (returns == null) return null;
            return custom(level, plot, recipe, id, stack, recipe.quantity(), returns, automatic);
        }
        if (WorldInventory.isFertilizer(stack)) {
            if (plot.nutrients > 100) return null;
            return apply(
                    level,
                    plot,
                    id,
                    stack,
                    1,
                    List.of(),
                    CropMatronLogic.ACTION_ENERGY_EU,
                    plot.nutrients + 100,
                    plot.hydration,
                    plot.protection,
                    false,
                    false);
        }
        if (automatic) return null;
        if (CellPlatform.isCell(stack)) {
            var cell = CellPlatform.contents(stack);
            var care = fluidRecipe(cell.id());
            if (care != null) {
                if (cell.amount() < care.quantity()) return null;
                int left = cell.amount() - care.quantity();
                var remainder =
                        left == 0
                                ? CellPlatform.emptyRemainder(stack)
                                : CellPlatform.withContents(stack, cell.id(), left);
                return custom(level, plot, care, cell.id(), stack, 1, List.of(remainder), false);
            }
        }
        boolean bucket =
                WorldInventory.isWaterBucket(stack)
                        || WorldInventory.isFertilizerSlurryBucket(stack)
                        || WorldInventory.isHerbicideBucket(stack);
        int nutrients = plot.nutrients, hydration = plot.hydration, protection = plot.protection;
        boolean clear = false, irrigate = false;
        if (WorldInventory.isFertilizerSlurryBucket(stack)
                || id.equals("mhera:fertilizer_slurry_cell")) {
            if (nutrients > 100) return null;
            nutrients += 100;
        } else if (WorldInventory.isWaterBucket(stack) || id.equals("mhera:hydration_cell")) {
            hydration = 200;
            irrigate = true;
        } else if (WorldInventory.herbicideKindOf(stack) != CropMatronLogic.HerbicideKind.NONE) {
            clear = weed(plot);
            if (!clear && protection > 0) return null;
            protection = CropMatronLogic.APPLIED_PROTECTION;
        } else {
            return null;
        }
        var remainder =
                bucket ? new ItemStack(Items.BUCKET) : TransportPlatform.emptyUniversalCell(stack);
        return apply(
                level,
                plot,
                id,
                stack,
                1,
                List.of(remainder),
                CropMatronLogic.ACTION_ENERGY_EU,
                nutrients,
                hydration,
                protection,
                clear,
                irrigate);
    }

    static CropActions.Prepared fluid(ServerLevel level, CropPlot plot, String id) {
        var recipe = fluidRecipe(id);
        if (recipe != null)
            return custom(level, plot, recipe, id, ItemStack.EMPTY, 0, List.of(), true);
        boolean hydrate = id.equals(CropMatronLogic.WATER_ID);
        boolean nourish = id.equals(CropMatronLogic.FERTILIZER_SLURRY_ID);
        boolean protect =
                CropMatronLogic.HerbicideKind.byFluidId(id) != CropMatronLogic.HerbicideKind.NONE;
        if (!hydrate && !nourish && !protect) return null;
        if (protect && !CropMatronLogic.shouldApplyHerbicide(weed(plot), plot.protection))
            return null;
        return apply(
                level,
                plot,
                id,
                ItemStack.EMPTY,
                0,
                List.of(),
                CropMatronLogic.ACTION_ENERGY_EU,
                nourish ? Math.min(plot.nutrients + 100, 200) : plot.nutrients,
                hydrate ? 200 : plot.hydration,
                protect ? CropMatronLogic.APPLIED_PROTECTION : plot.protection,
                protect && weed(plot),
                false);
    }

    private static CropActions.Prepared custom(
            ServerLevel level,
            CropPlot plot,
            Recipe recipe,
            String id,
            ItemStack input,
            int count,
            List<ItemStack> returns,
            boolean automatic) {
        boolean weed = weed(plot);
        boolean nourish = !automatic || CropMatronLogic.shouldNourish(plot.species() != null, weed);
        boolean food =
                nourish
                        && recipe.nutrients() > 0
                        && (!automatic || plot.nutrients < CropMatronLogic.NUTRIENT_THRESHOLD);
        boolean water =
                nourish
                        && recipe.hydration() > 0
                        && (!automatic || plot.hydration < CropMatronLogic.HYDRATION_THRESHOLD);
        boolean protect =
                recipe.protection() > 0
                        && (!automatic
                                || CropMatronLogic.shouldApplyHerbicide(weed, plot.protection));
        return apply(
                level,
                plot,
                id,
                input,
                count,
                returns,
                recipe.cost(),
                food ? Math.min(200, plot.nutrients + recipe.nutrients()) : plot.nutrients,
                water ? Math.min(200, plot.hydration + recipe.hydration()) : plot.hydration,
                protect ? Math.min(200, plot.protection + recipe.protection()) : plot.protection,
                protect && weed,
                water && !automatic);
    }

    private static boolean weed(CropPlot plot) {
        return plot.species() != null && plot.species().weed();
    }

    private static CropActions.Prepared apply(
            ServerLevel level,
            CropPlot plot,
            String id,
            ItemStack input,
            int count,
            List<ItemStack> returns,
            int cost,
            int nutrients,
            int hydration,
            int protection,
            boolean clear,
            boolean irrigate) {
        if (!plot.available()) return null;
        var context = plot.context(level);
        var choice =
                CropEngine.action(
                        context,
                        "care",
                        id,
                        Map.of(
                                "nutrients",
                                nutrients,
                                "hydration",
                                hydration,
                                "protection",
                                protection,
                                "cost",
                                cost,
                                "clear_weed",
                                clear ? 1 : 0));
        if (!choice.allowed()) return null;
        int food = choice.values().getOrDefault("nutrients", nutrients);
        int water = choice.values().getOrDefault("hydration", hydration);
        int ward = choice.values().getOrDefault("protection", protection);
        int eu = choice.values().getOrDefault("cost", cost);
        boolean remove =
                choice.values().getOrDefault("clear_weed", clear ? 1 : 0) != 0 && weed(plot);
        if (food < 0 || food > 200 || water < 0 || water > 200 || ward < 0 || ward > 200 || eu < 0)
            return null;
        if (!remove && plot.nutrients == food && plot.hydration == water && plot.protection == ward)
            return null;
        return new CropActions.Prepared(
                level,
                plot,
                context,
                Action.CARE,
                input,
                count,
                eu,
                returns,
                () -> {
                    var pos = plot.getBlockPos();
                    CropPlot target = plot;
                    if (remove) {
                        if (!plot.clearWeed(level)
                                || !(level.getBlockEntity(pos) instanceof CropPlot next))
                            return false;
                        target = next;
                    }
                    target.nutrients = food;
                    target.hydration = water;
                    target.protection = ward;
                    target.setChanged();
                    if (irrigate) {
                        var field = level.getBlockState(pos.below());
                        if (field.hasProperty(BlockStateProperties.MOISTURE))
                            level.setBlockAndUpdate(
                                    pos.below(), field.setValue(BlockStateProperties.MOISTURE, 7));
                    }
                    return true;
                });
    }
}
