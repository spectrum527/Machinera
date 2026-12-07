package com.machinera.mhera.forge.content;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class CraftingTool extends Item {
    CraftingTool(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        if (stack.getDamageValue() + 1 >= stack.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        var remainder = stack.copy();
        remainder.setDamageValue(stack.getDamageValue() + 1);
        return remainder;
    }
}
