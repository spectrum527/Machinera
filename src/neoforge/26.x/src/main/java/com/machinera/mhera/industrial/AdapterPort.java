package com.machinera.mhera.industrial;

import static com.machinera.mhera.content.PowerGrid.FE_PER_EU;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Roll back both the EU balance and the tick allowance when a transfer is cancelled. */
final class AdapterPort extends SnapshotJournal<AdapterBuffer.State> implements EnergyHandler {
    private final PowerNode node;
    final Direction face;

    AdapterPort(PowerNode node, Direction face) {
        this.node = node;
        this.face = face;
    }

    void exchange(ServerLevel level, BlockPos pos, int limit) {
        var other = level.getCapability(Capabilities.Energy.BLOCK, pos, face.getOpposite());
        if (other == null || other == this) return;
        if (node.adapter.toEu()) EnergyHandlerUtil.move(other, this, limit, null);
        else EnergyHandlerUtil.move(this, other, limit, null);
    }

    @Override
    public long getAmountAsLong() {
        return node.adapter.storedFe();
    }

    @Override
    public long getCapacityAsLong() {
        return node.adapter.capacity * FE_PER_EU;
    }

    @Override
    public int insert(int amount, TransactionContext tx) {
        return transfer(true, amount, tx);
    }

    @Override
    public int extract(int amount, TransactionContext tx) {
        return transfer(false, amount, tx);
    }

    private int transfer(boolean input, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonNegative(amount);
        if (node.fePort(face) != this || !(node.getLevel() instanceof ServerLevel level)) return 0;
        long now = level.getGameTime();
        if (node.adapter.transferFe(input, amount, now, true) == 0) return 0;
        updateSnapshots(tx);
        return node.adapter.transferFe(input, amount, now, false);
    }

    @Override
    protected AdapterBuffer.State createSnapshot() {
        return node.adapter.snapshot();
    }

    @Override
    protected void revertToSnapshot(AdapterBuffer.State before) {
        node.adapter.restore(before);
    }

    @Override
    protected void onRootCommit(AdapterBuffer.State before) {
        node.setChanged();
    }
}
