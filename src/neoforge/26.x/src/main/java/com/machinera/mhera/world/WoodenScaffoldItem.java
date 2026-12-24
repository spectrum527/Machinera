package com.machinera.mhera.world;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.FuelValues;

final class WoodenScaffoldItem extends BlockItem {
    WoodenScaffoldItem(Block block, Properties properties) {
        super(block, properties.useBlockDescriptionPrefix());
    }

    @Override
    public int getBurnTime(ItemStack stack, RecipeType<?> recipeType, FuelValues fuels) {
        return WorldBlocks.Scaffold.WOOD_BURN_TICKS;
    }
}
