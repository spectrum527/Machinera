package com.machinera.mhera.industrial;

import static com.machinera.mhera.content.PowerGrid.FE_PER_EU;

import java.util.function.IntUnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Shared contract of the two pre-transaction IEnergyStorage interfaces. */
abstract class LegacyFePort {
    final PowerNode node;
    final Direction face;
    private boolean exchanging;

    LegacyFePort(PowerNode node, Direction face) {
        this.node = node;
        this.face = face;
    }

    public boolean canReceive() {
        return node.fePort(face) != null && node.adapter.toEu();
    }

    public boolean canExtract() {
        return node.fePort(face) != null && !node.adapter.toEu();
    }

    public int getEnergyStored() {
        return node.adapter.storedFe();
    }

    public int getMaxEnergyStored() {
        return node.adapter.capacity * FE_PER_EU;
    }

    public int receiveEnergy(int amount, boolean simulate) {
        return transfer(true, amount, simulate);
    }

    public int extractEnergy(int amount, boolean simulate) {
        return transfer(false, amount, simulate);
    }

    private int transfer(boolean input, int amount, boolean simulate) {
        if (exchanging
                || node.fePort(face) == null
                || !(node.getLevel() instanceof ServerLevel level)) return 0;
        int moved = node.adapter.transferFe(input, amount, level.getGameTime(), simulate);
        if (!simulate && moved > 0) node.setChanged();
        return moved;
    }

    // Block callbacks into this port until the neighbour has reported the actual amount moved.
    final void exchange(int limit, IntUnaryOperator neighbor) {
        if (exchanging) return;
        int moved;
        exchanging = true;
        try {
            moved = neighbor.applyAsInt(limit);
        } finally {
            exchanging = false;
        }
        transfer(node.adapter.toEu(), Math.min(limit, moved), false);
    }
}
