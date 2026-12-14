package com.machinera.mhera.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** The old NeoForge capability surface used by the native world fixture. */
final class NativeTransferAccess {
    private NativeTransferAccess() {}

    static java.util.function.IntSupplier feProbe(ServerLevel level, BlockPos pos, Direction side) {
        var handler = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side);
        return () -> handler.extractEnergy(4, true);
    }

    // -1 distinguishes a missing capability from a port that refused a transfer.
    static int fe(
            ServerLevel level,
            BlockPos pos,
            Direction side,
            boolean insert,
            int amount,
            boolean simulate) {
        var handler = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side);
        if (handler == null) return -1;
        return insert
                ? handler.receiveEnergy(amount, simulate)
                : handler.extractEnergy(amount, simulate);
    }

    static ItemStack cargo(ServerLevel level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side).getStackInSlot(0);
    }

    static int insert(
            ServerLevel level, BlockPos pos, Direction side, ItemStack stack, boolean simulate) {
        return stack.getCount()
                - level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side)
                        .insertItem(0, stack, simulate)
                        .getCount();
    }

    static int extract(
            ServerLevel level, BlockPos pos, Direction side, int amount, boolean simulate) {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side)
                .extractItem(0, amount, simulate)
                .getCount();
    }

    static int cellVolume(ItemStack stack) {
        return FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY).getAmount();
    }

    static int volume(ServerLevel level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side)
                .getFluidInTank(0)
                .getAmount();
    }

    static int fill(
            ServerLevel level, BlockPos pos, Direction side, FluidStack stack, boolean simulate) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side)
                .fill(stack, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
    }

    static int drain(
            ServerLevel level, BlockPos pos, Direction side, int amount, boolean simulate) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side)
                .drain(amount, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE)
                .getAmount();
    }

    static ItemStack filledCell(ItemStack stack, FluidStack fluid) {
        var single = stack.copyWithCount(1);
        var handler = single.getCapability(Capabilities.FluidHandler.ITEM);
        if (handler == null || handler.fill(fluid, FluidAction.EXECUTE) != fluid.getAmount()) {
            throw new AssertionError("Could not fill native 1.21.1 cell");
        }
        return handler.getContainer().copy();
    }

    static int itemFluidVolume(ItemStack stack) {
        var handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        return handler == null ? 0 : handler.getFluidInTank(0).getAmount();
    }

    static int fillAny(
            ServerLevel level, BlockPos pos, Direction side, FluidStack stack, boolean simulate) {
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        if (handler == null) return 0;
        return handler.fill(stack, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
    }

    static int drainFluid(
            ServerLevel level, BlockPos pos, Direction side, FluidStack stack, boolean simulate) {
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        if (handler == null) return 0;
        return handler.drain(stack, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE)
                .getAmount();
    }

    static int fluidAmount(
            ServerLevel level,
            BlockPos pos,
            Direction side,
            net.minecraft.world.level.material.Fluid fluid) {
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        if (handler == null) return 0;
        int total = 0;
        for (int t = 0; t < handler.getTanks(); t++) {
            var stored = handler.getFluidInTank(t);
            if (!stored.isEmpty() && stored.getFluid() == fluid) {
                total += stored.getAmount();
            }
        }
        return total;
    }

    static int insertAny(
            ServerLevel level, BlockPos pos, Direction side, ItemStack stack, boolean simulate) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (handler == null) return 0;
        var rem = stack.copy();
        for (int s = 0; s < handler.getSlots() && !rem.isEmpty(); s++) {
            rem = handler.insertItem(s, rem, simulate);
        }
        return stack.getCount() - rem.getCount();
    }

    static int countItem(
            ServerLevel level, BlockPos pos, Direction side, net.minecraft.world.item.Item item) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (handler == null) return 0;
        int total = 0;
        for (int s = 0; s < handler.getSlots(); s++) {
            var stored = handler.getStackInSlot(s);
            if (!stored.isEmpty() && stored.is(item)) {
                total += stored.getCount();
            }
        }
        return total;
    }
}
