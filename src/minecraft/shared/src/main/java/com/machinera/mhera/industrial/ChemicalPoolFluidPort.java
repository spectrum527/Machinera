package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.industrial.WorkshopPlans.Liquid;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Sided fluid port mapping active Chemical Reaction Pool input and output tanks onto native Forge
 * and NeoForge fluid capabilities while enforcing per-face fluid output whitelists.
 */
record ChemicalPoolFluidPort(ChemicalPoolNode node, Direction side) {
    boolean allowsInput() {
        return MachineAccess.permits(node, side, MachineAccess.Channel.FLUID, true);
    }

    boolean allowsOutput() {
        return MachineAccess.permits(node, side, MachineAccess.Channel.FLUID, false);
    }

    int inputCount() {
        return allowsInput() ? node.activeFluidSlots() : 0;
    }

    int outputCount() {
        return allowsOutput() ? node.activeFluidSlots() : 0;
    }

    int size() {
        return inputCount() + outputCount();
    }

    boolean isInputSlot(int slot) {
        return slot >= 0 && slot < inputCount();
    }

    boolean isOutputSlot(int slot) {
        return slot >= inputCount() && slot < size();
    }

    WorkshopNode.Tank tank(int slot) {
        if (slot < 0 || slot >= size()) return null;
        if (slot < inputCount()) {
            return node.inputTanks[slot];
        }
        return node.outputTanks[slot - inputCount()];
    }

    boolean canInsert(int slot, String fluid) {
        if (!isInputSlot(slot) || fluid == null || fluid.isEmpty()) return false;
        int active = node.activeFluidSlots();
        // Prevent splitting the same fluid across multiple distinct input tanks.
        for (int i = 0; i < active; i++) {
            var existing = node.inputTanks[i];
            if (existing.amount > 0 && existing.id.equals(fluid)) {
                return i == slot && existing.amount < existing.capacity;
            }
        }
        var target = node.inputTanks[slot];
        return target.amount == 0 && target.capacity > 0;
    }

    int insert(int slot, String fluid, int requested, boolean simulate) {
        if (!canInsert(slot, fluid) || requested <= 0) return 0;
        boolean dry = simulate || !(node.getLevel() instanceof ServerLevel);
        int accepted = node.inputTanks[slot].fill(fluid, requested, dry);
        if (!dry && accepted > 0) {
            node.setChanged();
        }
        return accepted;
    }

    /** Slotless insert used by Forge 1.19.2 and NeoForge 1.21.1 {@code IFluidHandler.fill}. */
    int insertAny(String fluid, int requested, boolean simulate) {
        if (!allowsInput() || fluid == null || fluid.isEmpty() || requested <= 0) return 0;
        int active = node.activeFluidSlots();
        boolean dry = simulate || !(node.getLevel() instanceof ServerLevel);
        for (int i = 0; i < active; i++) {
            var tank = node.inputTanks[i];
            if (tank.amount > 0 && tank.id.equals(fluid)) {
                int accepted = tank.fill(fluid, requested, dry);
                if (!dry && accepted > 0) node.setChanged();
                return accepted;
            }
        }
        for (int i = 0; i < active; i++) {
            var tank = node.inputTanks[i];
            if (tank.amount == 0) {
                int accepted = tank.fill(fluid, requested, dry);
                if (!dry && accepted > 0) node.setChanged();
                return accepted;
            }
        }
        return 0;
    }

    boolean allowsFluidOutput(String fluidId) {
        return allowsOutput()
                && node.routing.allowsFluidOutput(
                        node.relativeFace(side), fluidId, WorkshopThermal::matchesCanonical);
    }

    int extract(int slot, String fluid, int requested, boolean simulate) {
        if (!isOutputSlot(slot) || fluid == null || fluid.isEmpty() || requested <= 0) return 0;
        var tank = tank(slot);
        if (tank == null || tank.amount <= 0 || !tank.id.equals(fluid)) return 0;
        if (!allowsFluidOutput(tank.id)) return 0;
        boolean dry = simulate || !(node.getLevel() instanceof ServerLevel);
        int taken = tank.drain(requested, dry);
        if (!dry && taken > 0) node.setChanged();
        return taken;
    }

    /** Slotless fluid-specific drain for Forge 1.19.2 and NeoForge 1.21.1 {@code IFluidHandler}. */
    int extractFluid(String fluid, int requested, boolean simulate) {
        if (!allowsOutput() || fluid == null || fluid.isEmpty() || requested <= 0) return 0;
        int active = node.activeFluidSlots();
        boolean dry = simulate || !(node.getLevel() instanceof ServerLevel);
        for (int i = 0; i < active; i++) {
            var tank = node.outputTanks[i];
            if (tank.amount > 0 && tank.id.equals(fluid) && allowsFluidOutput(tank.id)) {
                int taken = tank.drain(requested, dry);
                if (!dry && taken > 0) node.setChanged();
                return taken;
            }
        }
        return 0;
    }

    /** Slotless any-fluid drain for Forge 1.19.2 and NeoForge 1.21.1 {@code IFluidHandler}. */
    Liquid extractAny(int requested, boolean simulate) {
        if (!allowsOutput() || requested <= 0) return Liquid.EMPTY;
        int active = node.activeFluidSlots();
        boolean dry = simulate || !(node.getLevel() instanceof ServerLevel);
        for (int i = 0; i < active; i++) {
            var tank = node.outputTanks[i];
            if (tank.amount > 0 && allowsFluidOutput(tank.id)) {
                String id = tank.id;
                int taken = tank.drain(requested, dry);
                if (!dry && taken > 0) node.setChanged();
                return taken > 0 ? new Liquid(id, taken) : Liquid.EMPTY;
            }
        }
        return Liquid.EMPTY;
    }
}
