package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.world.MachineAutomation;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

final class WorkshopAutomation {
    private WorkshopAutomation() {}

    static boolean supported(WorkshopKind kind) {
        return switch (kind) {
            case SEMIFLUID,
                    METAL_FORMER,
                    ORE_WASHER,
                    CENTRIFUGE,
                    INDUCTION,
                    ALLOY_FURNACE,
                    RECYCLER,
                    FLUID_RECYCLER,
                    BLOCK_CUTTER,
                    CANNER,
                    CLASSIC_CANNER,
                    SOLID_CANNER,
                    FLUID_BOTTLER,
                    FLUID_SPREADER,
                    ELECTROLYZER,
                    PUMP,
                    UU_ASSEMBLY ->
                    true;
            default -> false;
        };
    }

    static boolean canInstall(WorkshopNode node, ItemStack item) {
        return canInstall(node.kind, item);
    }

    static boolean canInstall(WorkshopKind kind, ItemStack item) {
        if (kind == WorkshopKind.SEMIFLUID)
            return WorkshopPlatform.itemId(item).equals("mhera:transformer_upgrade");
        if (!supported(kind)) {
            return false;
        }
        return switch (WorkshopPlatform.itemId(item)) {
            case "mhera:fluid_pulling_upgrade" ->
                    kind != WorkshopKind.PUMP && kind.inputVolume() > 0;
            case "mhera:fluid_ejector_upgrade" ->
                    kind != WorkshopKind.FLUID_SPREADER
                            && (kind.outputVolume() > 0
                                    || (kind.singleTank() && kind.inputVolume() > 0));
            case "mhera:redstone_inverter_upgrade" ->
                    kind == WorkshopKind.INDUCTION || kind == WorkshopKind.FLUID_SPREADER;
            case "mhera:overclocker_upgrade" ->
                    kind != WorkshopKind.INDUCTION && kind != WorkshopKind.FLUID_SPREADER;
            default -> MachineAutomation.isProcessingUpgrade(item);
        };
    }

    static ProcessingUpgrades basic(WorkshopNode node) {
        return supported(node.kind)
                ? MachineAutomation.installed(stacks(node))
                : ProcessingUpgrades.NONE;
    }

    static ProcessingUpgrades.Stats stats(
            WorkshopNode node, int duration, ProcessingUpgrades upgrades) {
        return stats(node, duration, node.kind.workingEu, upgrades);
    }

    static ProcessingUpgrades.Stats stats(
            WorkshopNode node, int duration, int baseEu, ProcessingUpgrades upgrades) {
        int reserve = Math.max(0, node.kind.capacity - duration * baseEu);
        if (!supported(node.kind)) {
            return upgrades.stats(duration, baseEu, reserve, node.kind.tier);
        }
        var installed = stacks(node);
        return upgrades.stats(
                duration,
                baseEu,
                reserve,
                node.kind.tier,
                id -> MachineAutomation.countUpgrade(installed, id));
    }

    static void tick(WorkshopNode node, ServerLevel level) {
        if (!supported(node.kind)) {
            return;
        }
        var installed = stacks(node);
        if (installed.stream().allMatch(ItemStack::isEmpty)) {
            return;
        }
        long tick = level.getGameTime();
        boolean washer = node.kind == WorkshopKind.ORE_WASHER;
        boolean fluidRecycler = node.kind == WorkshopKind.FLUID_RECYCLER;
        boolean electrolyzer = node.kind == WorkshopKind.ELECTROLYZER;
        int inputs = electrolyzer ? 4 : node.kind.inputs(node.mode) + (washer ? 1 : 0);
        int outputs =
                electrolyzer ? 4 : node.kind.outputSlots() + (washer || fluidRecycler ? 1 : 0);
        int inputLane = inputs == 0 ? -1 : Math.floorMod(tick, inputs);
        int outputLane = outputs == 0 ? -1 : Math.floorMod(tick, outputs);
        int feed =
                node.kind == WorkshopKind.UU_ASSEMBLY
                        ? 1
                        : washer && inputLane == inputs - 1
                                ? WorkshopInventory.WASHER_WATER_SLOT
                                : inputLane;
        int result =
                outputLane < 0
                        ? -1
                        : washer && outputLane == outputs - 1
                                ? WorkshopInventory.WASHER_CONTAINER_RETURN_SLOT
                                : fluidRecycler && outputLane == outputs - 1
                                        ? WorkshopInventory.RETURN_SLOT
                                        : WorkshopInventory.OUTPUT_START + outputLane;
        MachineAutomation.transfer(
                level,
                node.getBlockPos(),
                node.inventory,
                feed,
                result,
                installed,
                incoming -> node.inventory.acceptsAutomationMaterial(level, feed, incoming));

        for (var upgrade : installed) {
            String path = WorkshopPlatform.itemId(upgrade);
            if (path.equals("mhera:fluid_pulling_upgrade")) {
                fluid(node, level, upgrade, false);
            } else if (path.equals("mhera:fluid_ejector_upgrade")) {
                fluid(node, level, upgrade, true);
            }
        }
    }

    private static List<ItemStack> stacks(WorkshopNode node) {
        var items = node.inventory;
        int first = WorkshopInventory.UPGRADE_START;
        return List.of(
                items.getItem(first),
                items.getItem(first + 1),
                items.getItem(first + 2),
                items.getItem(first + 3));
    }

    static boolean hasRedstoneInverter(WorkshopNode node) {
        return supported(node.kind)
                && stacks(node).stream()
                        .anyMatch(
                                stack ->
                                        WorkshopPlatform.itemId(stack)
                                                .equals("mhera:redstone_inverter_upgrade"));
    }

    static boolean effectiveSignal(WorkshopNode node, ServerLevel level) {
        boolean signal = level.hasNeighborSignal(node.getBlockPos());
        if ((node.kind == WorkshopKind.INDUCTION || node.kind == WorkshopKind.FLUID_SPREADER)
                && hasRedstoneInverter(node)) {
            return !signal;
        }
        return signal;
    }

    private static void fluid(
            WorkshopNode node, ServerLevel level, ItemStack upgrade, boolean eject) {
        int rate = Math.min(1000, 100 * ProcessingUpgrades.transferLimit(upgrade.getCount()));
        for (var side : MachineAutomation.faces(upgrade)) {
            if (!MachineAccess.allowsUpgrade(node, side, eject, true)) continue;
            if (eject) {
                for (var tank : node.accessibleOutputs(side)) {
                    if (tank.amount > 0
                            && WorkshopDevices.push(node, tank, level, side, rate) > 0) {
                        break;
                    }
                }
            } else if (node.exposesIntake(side)) {
                var adjacent = node.getBlockPos().relative(side);
                int space = Math.min(rate, node.inlet.capacity - node.inlet.amount);
                var advertised =
                        WorkshopPlatform.pullFluid(
                                level, adjacent, side.getOpposite(), node.inlet.id, space, true);
                if (advertised.amount() > 0 && node.canReceiveFluid(advertised.id())) {
                    var moved =
                            WorkshopPlatform.pullFluid(
                                    level,
                                    adjacent,
                                    side.getOpposite(),
                                    advertised.id(),
                                    advertised.amount(),
                                    false);
                    if (moved.amount() > 0) {
                        node.receiveFluid(moved.id(), moved.amount(), false);
                    }
                }
            }
        }
    }
}
