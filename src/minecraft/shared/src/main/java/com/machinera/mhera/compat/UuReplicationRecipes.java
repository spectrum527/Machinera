package com.machinera.mhera.compat;

import com.machinera.mhera.compat.MheraRecipeCatalog.FluidAmount;
import com.machinera.mhera.compat.MheraRecipeCatalog.MachineRecipe;
import com.machinera.mhera.content.UuValues;
import com.machinera.mhera.industrial.WorkshopPlatform;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Uses exact ratios for JEI and EMI without rounding fractional UU costs up to 1 mB. */
final class UuReplicationRecipes {
    private UuReplicationRecipes() {}

    static List<MachineRecipe> forDisplay() {
        var result = new ArrayList<MachineRecipe>();
        for (var recipe : UuValues.allReplicationRecipes()) {
            var item = WorkshopPlatform.itemStack(recipe.itemId(), 1);
            if (item.isEmpty()) continue;
            int size = item.getMaxStackSize();
            // The smallest vanilla prices need two stacks (1 mB for 100 cobblestone).
            if (recipe.batchCount() > 2 * size) continue;
            var outputs = new ArrayList<ItemStack>();
            for (int left = recipe.batchCount(); left > 0; left -= size) {
                var stack = item.copy();
                stack.setCount(Math.min(left, size));
                outputs.add(stack);
            }
            result.add(
                    new MachineRecipe(
                            "replicator/" + recipe.itemId().replace(':', '/'),
                            List.of(),
                            List.of(new FluidAmount("mhera:uu_matter", recipe.batchMb())),
                            outputs,
                            List.of(),
                            recipe.microliters() + " µL × " + recipe.batchCount()));
        }
        return result;
    }
}
