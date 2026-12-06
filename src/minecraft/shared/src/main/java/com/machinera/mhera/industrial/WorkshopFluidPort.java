package com.machinera.mhera.industrial;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Maps each native sided capability onto the processor's intake and product tanks. */
record WorkshopFluidPort(WorkshopNode node, Direction side) {
    private boolean hasIntake() {
        return node.exposesIntake(side);
    }

    private List<WorkshopNode.Tank> outputs() {
        return node.accessibleOutputs(side);
    }

    int size() {
        boolean intake = hasIntake();
        int count = intake ? 1 : 0;
        for (var out : outputs()) {
            if (!intake || out != node.inlet) {
                count++;
            }
        }
        return count;
    }

    WorkshopNode.Tank tank(int slot) {
        if (slot < 0) {
            return null;
        }
        boolean intake = hasIntake();
        if (intake) {
            if (slot == 0) {
                return node.inlet;
            }
            slot--;
        }
        for (var out : outputs()) {
            if (!intake || out != node.inlet) {
                if (slot == 0) {
                    return out;
                }
                slot--;
            }
        }
        return null;
    }

    boolean isOutputSlot(int slot) {
        var target = tank(slot);
        return target != null && outputs().contains(target);
    }

    boolean canInsert(int slot, String fluid) {
        return slot == 0 && hasIntake() && node.canReceiveFluid(fluid);
    }

    int insert(String fluid, int requested, boolean simulate) {
        return canInsert(0, fluid)
                ? node.receiveFluid(
                        fluid, requested, simulate || !(node.getLevel() instanceof ServerLevel))
                : 0;
    }

    WorkshopNode.Tank output() {
        return node.accessibleOutput(side);
    }

    int extract(String fluid, int requested, boolean simulate) {
        var target = node.accessibleOutputTank(side, fluid);
        return node.outputFluid(
                target, fluid, requested, simulate || !(node.getLevel() instanceof ServerLevel));
    }

    int extractSlot(int slot, String fluid, int requested, boolean simulate) {
        if (!isOutputSlot(slot)) {
            return 0;
        }
        return node.outputFluid(
                tank(slot),
                fluid,
                requested,
                simulate || !(node.getLevel() instanceof ServerLevel));
    }
}
