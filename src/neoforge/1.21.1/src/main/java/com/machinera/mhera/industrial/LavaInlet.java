package com.machinera.mhera.industrial;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Live native capability for the geothermal inlet or an intact reactor fluid port. */
final class LavaInlet implements IFluidHandler {
    private final PowerNode node;

    LavaInlet(PowerNode node) {
        this.node = node;
    }

    private boolean geothermal() {
        return node.kind == PowerKind.GEO_GENERATOR;
    }

    @Override
    public int getTanks() {
        return geothermal() ? 1 : 4;
    }

    @Override
    public int getTankCapacity(int slot) {
        if (slot < 0 || slot >= getTanks()) return 0;
        if (geothermal()) return 8000;
        var t = node.moderatorCore();
        return t == null || slot < 2 && !t.fluidMode ? 0 : ReactorVessel.TANK_CAPACITY;
    }

    @Override
    public FluidStack getFluidInTank(int slot) {
        if (getTankCapacity(slot) == 0) return FluidStack.EMPTY;
        if (geothermal()) return WorkshopPlatform.fluid("minecraft:lava", node.liquid);
        var t = node.moderatorCore();
        if (t == null) return FluidStack.EMPTY;
        if (slot >= 2)
            return WorkshopPlatform.fluid(
                    t.moderator.fluid(slot == 3), t.moderator.amount(slot == 3));
        return WorkshopPlatform.fluid(
                slot == 0 ? "mhera:coolant" : "mhera:hot_coolant", t.coolantAmount(slot == 1));
    }

    @Override
    public boolean isFluidValid(int slot, FluidStack stack) {
        if (stack.isEmpty() || getTankCapacity(slot) == 0) return false;
        String id = WorkshopPlatform.fluidId(stack);
        if (geothermal()) return WorkshopThermal.isLava(id);
        var t = node.moderatorCore();
        return t != null
                && (slot == 2
                        ? t.moderator.accepts(id)
                        : slot == 0 && t.fluidMode && WorkshopThermal.isCoolant(id));
    }

    @Override
    public int fill(FluidStack stack, FluidAction action) {
        if (stack.isEmpty()) return 0;
        if (geothermal())
            return isFluidValid(0, stack) ? node.fillLava(stack.getAmount(), action.simulate()) : 0;
        var t = node.moderatorCore();
        if (t == null) return 0;
        String id = WorkshopPlatform.fluidId(stack);
        int n;
        if (t.fluidMode && WorkshopThermal.isCoolant(id)) {
            n = Math.min(stack.getAmount(), ReactorVessel.TANK_CAPACITY - t.coolant);
            if (action.execute()) t.coolant += n;
        } else n = t.moderator.fill(id, stack.getAmount(), action.simulate());
        if (n > 0 && action.execute()) t.setChanged();
        return n;
    }

    @Override
    public FluidStack drain(FluidStack stack, FluidAction action) {
        return stack.isEmpty()
                ? FluidStack.EMPTY
                : drain(stack.getAmount(), WorkshopPlatform.fluidId(stack), action);
    }

    @Override
    public FluidStack drain(int max, FluidAction action) {
        return drain(max, "", action);
    }

    private FluidStack drain(int max, String filter, FluidAction action) {
        if (geothermal() || max <= 0) return FluidStack.EMPTY;
        var t = node.moderatorCore();
        if (t == null) return FluidStack.EMPTY;
        boolean coolant =
                t.fluidMode
                        && t.hotCoolant > 0
                        && (filter.isEmpty() || WorkshopThermal.isHotCoolant(filter));
        String id = coolant ? "mhera:hot_coolant" : t.moderator.fluid(true);
        if (!coolant && !filter.isEmpty() && !filter.equals(id)) return FluidStack.EMPTY;
        int n =
                coolant
                        ? Math.min(max, t.hotCoolant)
                        : t.moderator.drain(true, max, action.simulate());
        if (n <= 0) return FluidStack.EMPTY;
        if (action.execute()) {
            if (coolant) t.hotCoolant -= n;
            t.setChanged();
        }
        return WorkshopPlatform.fluid(id, n);
    }
}
