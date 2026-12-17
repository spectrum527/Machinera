package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ThermalProcessRegistry;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

final class WorkshopCokeKiln {
    static final String BRICKS = "refractory_bricks";

    private WorkshopCokeKiln() {}

    static boolean tick(WorkshopNode node, ServerLevel level) {
        if (node.kind == WorkshopKind.COKE_GRATE) {
            WorkshopDevices.push(node, node.outlet, level, Direction.DOWN, 1000);
            return true;
        }
        if (node.kind == WorkshopKind.COKE_HATCH) {
            return true;
        }
        if (node.kind != WorkshopKind.COKE_KILN) {
            return false;
        }
        var kiln = inspect(node, level, null);
        var current = node.getBlockState();
        var next =
                current.setValue(WorkshopBlock.FORMED, kiln != null)
                        .setValue(
                                WorkshopBlock.ACTIVE,
                                kiln != null && run(node, kiln.hatch(), kiln.grate()));
        if (current != next) {
            level.setBlockAndUpdate(node.getBlockPos(), next);
            if (current.getValue(WorkshopBlock.FORMED) != next.getValue(WorkshopBlock.FORMED))
                MachineAccess.refresh(node);
        }
        return true;
    }

    static WorkshopNode controllerForPort(WorkshopNode port, ServerLevel level) {
        var middle =
                port.kind == WorkshopKind.COKE_HATCH
                        ? port.getBlockPos().below()
                        : port.getBlockPos().above();
        for (Direction face : Direction.Plane.HORIZONTAL) {
            var pos = middle.relative(face);
            if (level.hasChunkAt(pos)
                    && level.getBlockEntity(pos) instanceof WorkshopNode candidate
                    && candidate.kind == WorkshopKind.COKE_KILN
                    && candidate.getBlockState().getValue(WorkshopBlock.FORMED)
                    && center(candidate).equals(middle)) return candidate;
        }
        return null;
    }

    static void visitPorts(
            WorkshopNode controller, ServerLevel level, Consumer<BlockEntity> visitor) {
        var middle = center(controller);
        for (Direction side : new Direction[] {Direction.UP, Direction.DOWN}) {
            var pos = middle.relative(side);
            if (level.hasChunkAt(pos)
                    && level.getBlockEntity(pos) instanceof WorkshopNode port
                    && port.kind.kilnPort()) visitor.accept(port);
        }
    }

    static void interact(
            WorkshopNode node, ServerLevel level, Player player, InteractionHand hand) {
        var kiln = inspect(node, level, player);
        if (kiln == null) return;
        if (!player.getItemInHand(hand).isEmpty()
                && WorkshopPlatform.interactFluid(kiln.grate(), player, hand, Direction.DOWN))
            return;
        WorkshopPlatform.open(player, node);
    }

    // A shell can change between the controller tick and a menu request or slot click.
    static boolean complete(WorkshopNode node) {
        return !node.isRemoved()
                && node.getLevel() instanceof ServerLevel level
                && inspect(node, level, null) != null;
    }

    static WorkshopNode.Tank displayedOutlet(WorkshopNode node) {
        if (node.kind == WorkshopKind.COKE_KILN
                && node.getLevel() instanceof ServerLevel level
                && node.getBlockState().getValue(WorkshopBlock.FORMED)) {
            var pos = center(node).below();
            if (level.hasChunkAt(pos)
                    && level.getBlockEntity(pos) instanceof WorkshopNode grate
                    && grate.kind == WorkshopKind.COKE_GRATE) return grate.outlet;
        }
        return node.outlet;
    }

    private static BlockPos center(WorkshopNode node) {
        return node.getBlockPos()
                .relative(WorkshopBlock.direction(node.getBlockState()).getOpposite());
    }

    static boolean suitable(ItemStack item) {
        if (item.isEmpty()) return false;
        return ThermalProcessRegistry.findCokeKiln(
                        WorkshopPlatform.itemId(item), tag -> WorkshopPlatform.tagged(item, tag))
                != null;
    }

    private static boolean run(WorkshopNode node, WorkshopNode hatch, WorkshopNode grate) {
        var fed = hatch.inventory.getItem(0);
        var input = node.inventory.getItem(0);
        if (!fed.isEmpty()
                && suitable(fed)
                && (input.isEmpty()
                        || WorkshopPlatform.sameItem(input, fed)
                                && input.getCount() < input.getMaxStackSize())) {
            var transfer = hatch.inventory.removeItem(0, 1);
            if (input.isEmpty()) {
                node.inventory.setItem(0, transfer);
            } else {
                input.grow(1);
                node.setChanged();
            }
        }
        final var feed = node.inventory.getItem(0);
        if (feed.isEmpty()) {
            return false;
        }
        String inputId = WorkshopPlatform.itemId(feed);
        var spec =
                ThermalProcessRegistry.findCokeKiln(
                        inputId, tag -> WorkshopPlatform.tagged(feed, tag));
        if (spec == null) {
            return false;
        }
        int byproduct = spec.byproductMb();
        var result = WorkshopPlatform.stack(spec.outputItemId(), spec.outputCount());
        if (result.isEmpty()
                || !node.canOutputTo(0, result)
                || (byproduct > 0
                        && grate.outlet.fill(spec.byproductFluid(), byproduct, true)
                                != byproduct)) {
            return false;
        }
        if (!node.lastRecipe.equals(inputId)) {
            node.lastRecipe = inputId;
            node.progress = 0;
        }
        int duration = spec.durationTicks() > 0 ? spec.durationTicks() : node.kind.duration;
        node.cycleDuration = duration;
        if (++node.progress >= duration) {
            node.inventory.removeItem(0, 1);
            node.appendOutput(result);
            if (byproduct > 0) {
                grate.outlet.fill(spec.byproductFluid(), byproduct, false);
                grate.setChanged();
            }
            node.progress = 0;
        }
        node.setChanged();
        return true;
    }

    private record Formation(WorkshopNode hatch, WorkshopNode grate) {}

    private static Formation missing(Player player, String part, BlockPos pos) {
        if (player != null) {
            WorkshopPlatform.announce(
                    player,
                    Component.translatable(
                            "gui.mhera.workshop.kiln.unformed",
                            Component.translatable("gui.mhera.workshop.kiln." + part),
                            pos.getX(),
                            pos.getY(),
                            pos.getZ()));
        }
        return null;
    }

    private static Formation inspect(WorkshopNode controller, ServerLevel level, Player player) {
        var front = controller.getBlockPos();
        var center = center(controller);
        if (!level.hasChunkAt(center)) return missing(player, "unloaded", center);
        if (!level.getBlockState(center).isAir()) return missing(player, "air", center);
        if (!(level.getBlockEntity(center.above()) instanceof WorkshopNode hatch)
                || hatch.kind != WorkshopKind.COKE_HATCH
                || WorkshopBlock.direction(hatch.getBlockState()) != Direction.UP) {
            return missing(player, "hatch", center.above());
        }
        if (!(level.getBlockEntity(center.below()) instanceof WorkshopNode grate)
                || grate.kind != WorkshopKind.COKE_GRATE
                || WorkshopBlock.direction(grate.getBlockState()) != Direction.DOWN) {
            return missing(player, "grate", center.below());
        }
        for (var pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            if (pos.getX() == center.getX() && pos.getZ() == center.getZ() || pos.equals(front)) {
                continue;
            }
            if (!level.hasChunkAt(pos)) return missing(player, "unloaded", pos);
            if (!WorkshopPlatform.blockId(level.getBlockState(pos).getBlock())
                    .equals("mhera:" + BRICKS)) {
                return missing(player, "bricks", pos);
            }
        }
        return new Formation(hatch, grate);
    }
}
