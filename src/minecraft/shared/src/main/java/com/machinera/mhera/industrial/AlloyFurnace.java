package com.machinera.mhera.industrial;

import com.machinera.mhera.industrial.WorkshopPlans.Input;
import com.machinera.mhera.industrial.WorkshopPlans.Job;
import com.machinera.mhera.industrial.WorkshopRecipes.Recipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** One slot per ingredient. A partial batch must still be completable in the remaining slots. */
final class AlloyFurnace {
    private static final int SLOTS = WorkshopKind.ALLOY_FURNACE.inputs(0);

    private AlloyFurnace() {}

    static boolean accepts(Container inventory, int slot, ItemStack incoming) {
        if (incoming.isEmpty()) return false;
        var batch = new ItemStack[SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            batch[i] = i == slot ? incoming : inventory.getItem(i);
        }
        for (var recipe : WorkshopRecipes.forType(WorkshopRecipeRegistry.ALLOY_FURNACE)) {
            if (match(batch, recipe, 0, 0, null)) return true;
        }
        return false;
    }

    static Job plan(Container inventory) {
        int occupied = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!inventory.getItem(slot).isEmpty()) occupied++;
        }
        if (occupied < 2) return null;
        var batch = new ItemStack[SLOTS];
        for (int i = 0; i < SLOTS; i++) batch[i] = inventory.getItem(i);
        var consumed = new ArrayList<Input>(occupied);
        for (var recipe : WorkshopRecipes.forType(WorkshopRecipeRegistry.ALLOY_FURNACE)) {
            if (recipe.inputs().size() == occupied && match(batch, recipe, 0, 0, consumed)) {
                return WorkshopPlans.job(WorkshopKind.ALLOY_FURNACE, recipe, List.copyOf(consumed));
            }
        }
        return null;
    }

    // Try each unused ingredient so overlapping tags cannot make slot order significant.
    // Insertion ignores counts. A job records payment only after the whole batch matches.
    private static boolean match(
            ItemStack[] batch, Recipe recipe, int slot, int used, List<Input> consumed) {
        if (slot == SLOTS) return true;
        var stack = batch[slot];
        if (stack.isEmpty()) return match(batch, recipe, slot + 1, used, consumed);
        for (int i = 0; i < recipe.inputs().size(); i++) {
            if ((used & (1 << i)) != 0) continue;
            var ingredient = recipe.inputs().get(i);
            if (consumed != null && stack.getCount() < ingredient.count()) continue;
            if (!WorkshopPlans.matches(stack, ingredient)) continue;
            if (match(batch, recipe, slot + 1, used | (1 << i), consumed)) {
                if (consumed != null) consumed.add(new Input(slot, ingredient.count()));
                return true;
            }
        }
        return false;
    }
}
