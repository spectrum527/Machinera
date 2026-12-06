package com.machinera.mhera.logistics;

import com.machinera.mhera.industrial.WorkshopPlatform;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidStack;

/**
 * Cross-platform public facade for inspecting, transforming, and attaching capabilities to built-in
 * and addon-registered Machinera fluid cells (Forge 1.19.2).
 */
public final class CellPlatform {
    private CellPlatform() {}

    /** Returns whether {@code stack} belongs to any registered {@link CellFamily}. */
    public static boolean isCell(ItemStack stack) {
        return TransportPlatform.isCell(stack);
    }

    /** Reads the liquid contents of {@code stack}, including named cell defaults and NBT data. */
    public static CellFamily.Contents contents(ItemStack stack) {
        return TransportPlatform.cellContents(stack);
    }

    /** Returns whether {@code stack} currently holds a positive amount of fluid. */
    public static boolean containsFluid(ItemStack stack) {
        return TransportPlatform.cellContainsFluid(stack);
    }

    /** Returns whether {@code stack} carries explicit NBT fluid data (should stack to 1). */
    public static boolean hasEncodedFluid(ItemStack stack) {
        return CellItem.hasEncodedFluid(stack);
    }

    /**
     * Returns a copy of {@code stack} updated to hold {@code amount} mB of {@code fluidId},
     * automatically retyping to a matching named cell and stripping redundant fluid NBT when full
     * so clean named cells stack to 64.
     */
    public static ItemStack withContents(ItemStack stack, String fluidId, int amount) {
        if (stack.isEmpty() || !isCell(stack)) {
            return stack.copy();
        }
        var single = stack.copy();
        single.setCount(1);
        if (fluidId == null || fluidId.isBlank() || amount <= 0) {
            return CellItem.withContents(single, FluidStack.EMPTY);
        }
        var fluid = WorkshopPlatform.fluid(CellFamily.normalizeId(fluidId), amount);
        return CellItem.withContents(single, fluid);
    }

    /** Returns whether {@code stack}'s {@link CellFamily} admits {@code fluidId}. */
    public static boolean admits(ItemStack stack, String fluidId) {
        if (stack.isEmpty()) {
            return false;
        }
        var family = CellFamily.of(CellFamily.itemPath(TransportPlatform.itemId(stack)));
        return family != null && family.admits(fluidId);
    }

    /** Returns one empty shell of {@code stack}'s family, preserving non-fluid item data. */
    public static ItemStack emptyRemainder(ItemStack stack) {
        return TransportPlatform.emptyCellRemainder(stack);
    }

    /**
     * Retypes {@code stack} (count 1) to {@code targetItemId}, supporting both full {@code ns:path}
     * identifiers and bare {@code mhera} paths while preserving item data.
     */
    public static ItemStack retype(ItemStack stack, String targetItemId) {
        return CellItem.retype(stack, targetItemId);
    }

    /**
     * Creates the native Forge {@link ICapabilityProvider} fluid handler for any cell item stack.
     */
    public static ICapabilityProvider createFluidCapability(ItemStack stack) {
        return CellItem.createFluidCapability(stack);
    }
}
