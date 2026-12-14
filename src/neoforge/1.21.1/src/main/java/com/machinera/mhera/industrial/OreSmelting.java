package com.machinera.mhera.industrial;

import com.machinera.mhera.content.CompatMaterialVisibility;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/** Rebind the reserved furnace recipes after server tags are final, before player sync. */
final class OreSmelting {
    private static volatile WeakReference<RecipeManager> pending = new WeakReference<>(null);

    private OreSmelting() {}

    static void prepare(RecipeManager manager) {
        pending = new WeakReference<>(manager);
    }

    static void bind() {
        var manager = pending.get();
        if (manager == null) return;
        var results = CompatMaterialVisibility.current().smelting();
        var original = manager.getRecipes();
        var result = new ArrayList<RecipeHolder<?>>(original);
        boolean removed =
                result.removeIf(
                        recipe -> {
                            var key = recipe.id();
                            return key.getNamespace().equals("mhera")
                                    && (key.getPath().startsWith("ore_compat/")
                                            || key.getPath().startsWith("blasting/ore_compat/"));
                        });
        if (!removed && results.isEmpty()) return;
        for (var entry : results.entrySet()) {
            var input = WorkshopPlatform.itemStack(entry.getKey(), 1);
            var output = WorkshopPlatform.itemStack(entry.getValue(), 1);
            if (input.isEmpty() || output.isEmpty()) continue;
            var ingredient = Ingredient.of(input);
            String path = "ore_compat/" + entry.getKey().substring(6);
            var id = ResourceLocation.fromNamespaceAndPath("mhera", path);
            result.add(
                    new RecipeHolder<>(
                            id,
                            new SmeltingRecipe(
                                    "", CookingBookCategory.MISC, ingredient, output, 0f, 200)));
            id = ResourceLocation.fromNamespaceAndPath("mhera", "blasting/" + path);
            result.add(
                    new RecipeHolder<>(
                            id,
                            new BlastingRecipe(
                                    "", CookingBookCategory.MISC, ingredient, output, 0f, 100)));
        }
        manager.replaceRecipes(result);
    }
}
