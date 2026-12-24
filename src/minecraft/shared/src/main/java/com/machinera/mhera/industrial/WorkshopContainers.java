package com.machinera.mhera.industrial;

import com.machinera.mhera.world.FoamEquip;
import net.minecraft.world.item.ItemStack;

/** Container routing local to the two bottling machines. No global capability changes. */
final class WorkshopContainers {
    private WorkshopContainers() {}

    static boolean plain(ItemStack item) {
        return !item.isEmpty() && WorkshopPlatform.sameItem(item, new ItemStack(item.getItem()));
    }

    static boolean canFill(ItemStack item) {
        return item.getItem() instanceof FoamEquip tool
                ? tool.room(item) > 0
                : WorkshopPlatform.canSupplyContainer(item, true);
    }

    static WorkshopPlans.ContainerResult fill(WorkshopNode.Tank tank, ItemStack item) {
        if (!(item.getItem() instanceof FoamEquip tool))
            return WorkshopPlatform.fillContainer(tank, item);
        if (!WorkshopThermal.matchesCanonical(tank.id, "mhera:construction_foam")) return null;
        // Planning also runs while the output slot is blocked. Only commit the copy on completion.
        var filled = item.copy();
        filled.setCount(1);
        int moved = tool.fill(filled, tank.amount);
        return moved == 0
                ? null
                : new WorkshopPlans.ContainerResult(
                        filled, new WorkshopPlans.Liquid(tank.id, moved));
    }

    static boolean accepts(ItemStack item, boolean filling, int capacity) {
        if (item.isEmpty()) return false;
        String id = WorkshopPlatform.itemId(item);
        if (filling) {
            return ContainerFillingProvider.canFill(id) && plain(item) || canFill(item);
        }
        var mapping = ContainerFillingProvider.lookup(id, false, "");
        if (mapping != null) return mapping.accepts(false, "", capacity) && plain(item);
        return WorkshopCells.canDrain(item, capacity, ignored -> true)
                || item.getMaxStackSize() == 1
                        && WorkshopCells.canDrainPartial(item, capacity, ignored -> true);
    }

    static WorkshopPlans.ContainerResult simulate(
            WorkshopNode.Tank tank, ItemStack item, boolean filling) {
        var mapping =
                ContainerFillingProvider.lookup(WorkshopPlatform.itemId(item), filling, tank.id);
        if (mapping != null) {
            int available = filling ? tank.amount : tank.capacity - tank.amount;
            if (!mapping.accepts(filling, tank.id, available)
                    || !plain(item)
                    || !WorkshopPlatform.fluidExists(mapping.fluid())) return null;
            var result = WorkshopPlatform.stack(filling ? mapping.filled() : mapping.empty(), 1);
            return result.isEmpty()
                    ? null
                    : new WorkshopPlans.ContainerResult(
                            result, new WorkshopPlans.Liquid(mapping.fluid(), mapping.amountMb()));
        }
        if (filling) return fill(tank, item);
        var moved = WorkshopPlatform.drainWholeContainer(tank, item);
        return moved == null && item.getMaxStackSize() == 1
                ? WorkshopPlatform.drainPartialContainer(tank, item)
                : moved;
    }
}
