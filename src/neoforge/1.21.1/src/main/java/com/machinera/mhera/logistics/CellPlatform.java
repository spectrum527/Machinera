package com.machinera.mhera.logistics;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * Cross-platform public facade for inspecting, transforming, and creating fluid capabilities for
 * built-in and addon-registered Machinera fluid cells (NeoForge 1.21.1).
 */
public final class CellPlatform {
    private CellPlatform() {}

    /** Returns whether {@code stack} belongs to any registered {@link CellFamily}. */
    public static boolean isCell(ItemStack stack) {
        return TransportPlatform.isCell(stack);
    }

    /** Reads the liquid contents of {@code stack}, including named cell defaults and components. */
    public static CellFamily.Contents contents(ItemStack stack) {
        return TransportPlatform.cellContents(stack);
    }

    /** Returns whether {@code stack} currently holds a positive amount of fluid. */
    public static boolean containsFluid(ItemStack stack) {
        return TransportPlatform.cellContainsFluid(stack);
    }

    /** Returns whether {@code stack} carries an explicit {@code cell_fluid} component. */
    public static boolean hasEncodedFluid(ItemStack stack) {
        return TransportPlatform.hasEncodedFluid(stack);
    }

    /**
     * Returns a copy of {@code stack} updated to hold {@code amount} mB of {@code fluidId},
     * automatically retyping to a matching named cell and stripping redundant fluid components when
     * full so clean named cells stack to 64.
     */
    public static ItemStack withContents(ItemStack stack, String fluidId, int amount) {
        if (stack.isEmpty() || !isCell(stack)) {
            return stack.copy();
        }
        return TransportPlatform.withCellContents(stack.copyWithCount(1), fluidId, amount);
    }

    /** Returns whether {@code stack}'s {@link CellFamily} admits {@code fluidId}. */
    public static boolean admits(ItemStack stack, String fluidId) {
        return !stack.isEmpty() && TransportPlatform.cellAdmits(stack, fluidId);
    }

    /** Returns one empty shell of {@code stack}'s family, preserving non-fluid item data. */
    public static ItemStack emptyRemainder(ItemStack stack) {
        return TransportPlatform.emptyCellRemainder(stack);
    }

    /**
     * Retypes {@code stack} (count 1) to {@code targetItemId}, supporting both full {@code ns:path}
     * identifiers and bare {@code mhera} paths while preserving item components.
     */
    public static ItemStack retype(ItemStack stack, String targetItemId) {
        return TransportPlatform.retype(stack, targetItemId);
    }

    /**
     * Creates the native NeoForge 1.21.1 {@link IFluidHandlerItem} capability for any cell stack.
     */
    public static IFluidHandlerItem createFluidHandler(ItemStack stack) {
        return CellItem.handler(stack);
    }
}
