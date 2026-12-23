package com.machinera.mhera.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

/** Only called behind the Curios presence guard. Cosmetic stacks never grant gameplay effects. */
final class VisibleCurios {
    private VisibleCurios() {}

    static List<ItemStack> select(ICurioStacksHandler handler, IntPredicate active) {
        if (handler == null) return List.of();
        var worn = handler.getStacks();
        var cosmetic = handler.getCosmeticStacks();
        var renders = handler.getRenders();
        var result = new ArrayList<ItemStack>();
        for (int i = 0; i < worn.getSlots(); i++) {
            if (!active.test(i)) continue;
            var stack = i < cosmetic.getSlots() ? cosmetic.getStackInSlot(i) : ItemStack.EMPTY;
            if (stack.isEmpty() && i < renders.size() && renders.get(i))
                stack = worn.getStackInSlot(i);
            if (!stack.isEmpty()) result.add(stack);
        }
        return result;
    }
}
