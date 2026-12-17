package com.machinera.mhera.industrial;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Multiple shell ports share the controller's transaction journal and tank contents. */
final class LavaInlet extends SnapshotJournal<int[]> implements ResourceHandler<FluidResource> {
    private final PowerNode node;

    LavaInlet(PowerNode node) {
        this.node = node;
    }

    @Override
    protected int[] createSnapshot() {
        return new int[] {
            node.liquid,
            node.coolant,
            node.hotCoolant,
            node.moderator.kind(),
            node.moderator.amount(false),
            node.moderator.amount(true),
            node.moderator.credit()
        };
    }

    @Override
    protected void revertToSnapshot(int[] before) {
        node.liquid = before[0];
        node.coolant = before[1];
        node.hotCoolant = before[2];
        node.moderator.restore(before[3], before[4], before[5], before[6]);
    }

    @Override
    protected void onRootCommit(int[] before) {
        node.setChanged();
    }

    private boolean geo() {
        return node.kind == PowerKind.GEO_GENERATOR;
    }

    private PowerNode tank() {
        return geo() ? node : node.moderatorCore();
    }

    private FluidResource resource(int slot) {
        var t = tank();
        if (t == null) return FluidResource.EMPTY;
        String id =
                geo()
                        ? "minecraft:lava"
                        : slot < 2
                                ? (slot == 0 ? "mhera:coolant" : "mhera:hot_coolant")
                                : t.moderator.fluid(slot == 3);
        return FluidResource.of(WorkshopPlatform.fluid(id, 1));
    }

    @Override
    public int size() {
        return geo() ? 1 : 4;
    }

    @Override
    public FluidResource getResource(int slot) {
        return getAmountAsLong(slot) > 0 ? resource(slot) : FluidResource.EMPTY;
    }

    @Override
    public long getAmountAsLong(int slot) {
        var t = tank();
        if (t == null || slot < 0 || slot >= size()) return 0;
        if (geo()) return t.liquid;
        if (slot >= 2) return t.moderator.amount(slot == 3);
        return t.fluidMode ? t.coolantAmount(slot == 1) : 0;
    }

    @Override
    public long getCapacityAsLong(int slot, FluidResource value) {
        if (slot < 0 || slot >= size()) return 0;
        if (geo()) return 8000;
        var t = tank();
        return t == null || slot < 2 && !t.fluidMode ? 0 : ReactorVessel.TANK_CAPACITY;
    }

    @Override
    public boolean isValid(int slot, FluidResource value) {
        if (value.isEmpty() || getCapacityAsLong(slot, value) == 0) return false;
        String id = WorkshopPlatform.worldFluidId(value.getFluid());
        if (slot == 2) return tank().moderator.accepts(id);
        if (slot == 0) return geo() ? WorkshopThermal.isLava(id) : WorkshopThermal.isCoolant(id);
        return resource(slot).equals(value);
    }

    @Override
    public int insert(int slot, FluidResource value, int amount, TransactionContext tx) {
        if ((slot != 0 && slot != 2) || amount <= 0 || !isValid(slot, value)) return 0;
        var t = tank();
        if (t == null) return 0;
        int n = (int) Math.min(amount, getCapacityAsLong(slot, value) - getAmountAsLong(slot));
        if (n > 0) {
            t.inlet.updateSnapshots(tx);
            if (slot == 2)
                return t.moderator.fill(WorkshopPlatform.worldFluidId(value.getFluid()), n, false);
            if (geo()) t.liquid += n;
            else t.coolant += n;
        }
        return n;
    }

    @Override
    public int extract(int slot, FluidResource value, int amount, TransactionContext tx) {
        if (geo() || (slot != 1 && slot != 3) || amount <= 0 || !isValid(slot, value)) return 0;
        var t = tank();
        if (t == null) return 0;
        int n = (int) Math.min(amount, getAmountAsLong(slot));
        if (n > 0) {
            t.inlet.updateSnapshots(tx);
            if (slot == 3) return t.moderator.drain(true, n, false);
            t.hotCoolant -= n;
        }
        return n;
    }
}
