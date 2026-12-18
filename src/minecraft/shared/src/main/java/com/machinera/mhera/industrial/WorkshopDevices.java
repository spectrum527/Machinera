package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ElectrolyzerFaceRouting;
import com.machinera.mhera.content.FluidRecyclerLogic;
import com.machinera.mhera.content.FluidSpreaderLogic;
import com.machinera.mhera.content.PortableSprayRegistry;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.content.StirlingPhysics;
import com.machinera.mhera.content.ThermalProcessRegistry;
import com.machinera.mhera.equipment.PortableSprayLogic;
import com.machinera.mhera.industrial.WorkshopPlans.Liquid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Server-side transport, electrolysis and heat-to-power machine cycles. */
final class WorkshopDevices {
    private static final String WATER = "minecraft:water";
    static final String HYDROGEN = "mhera:hydrogen";
    static final String OXYGEN = "mhera:oxygen";
    static final int ELECTROLYSIS_WATER = 40;
    static final int ELECTROLYSIS_HYDROGEN = 40;
    static final int ELECTROLYSIS_OXYGEN = 20;

    private WorkshopDevices() {}

    static boolean tick(WorkshopNode node, ServerLevel level) {
        var facing = WorkshopBlock.direction(node.getBlockState());
        boolean active;
        switch (node.kind) {
            case FLUID_REGULATOR -> active = regulate(node, level, facing);
            case FLUID_DISTRIBUTOR -> active = distribute(node, level, facing);
            case FLUID_RECYCLER -> active = recycleFluid(node);
            case FLUID_SPREADER -> active = spread(node, level, facing);
            case WEIGHTED_DISTRIBUTOR -> active = weighted(node, level, facing);
            case PUMP -> active = pump(node, level, facing);
            case ELECTROLYZER -> active = electrolyze(node, level);
            case STIRLING -> active = stirling(node, level, facing);
            default -> {
                return false;
            }
        }
        node.setActive(level, active);
        return true;
    }

    private static boolean regulate(WorkshopNode node, ServerLevel level, Direction facing) {
        if (node.energy < node.kind.workingEu
                || node.inlet.amount == 0
                || node.mode == 0 && level.getGameTime() % node.kind.duration != 0) {
            return false;
        }
        int maximum = node.mode == 0 ? node.inlet.capacity : 50;
        if (push(node, node.inlet, level, facing, maximum) == 0) {
            return false;
        }
        node.energy -= node.kind.workingEu;
        node.setChanged();
        return true;
    }

    private static boolean recycleFluid(WorkshopNode node) {
        var scrap = WorkshopPlatform.stack(FluidRecyclerLogic.OUTPUT_ITEM_ID, 1);
        node.preview = node.inlet.amount > 0 || node.destroyedFluidMb > 0 ? scrap : ItemStack.EMPTY;
        int freeRoom = scrapOutputRoom(node, scrap);
        var upgrades = WorkshopAutomation.basic(node);
        var stats = WorkshopAutomation.stats(node, FluidRecyclerLogic.BASE_CYCLE_TICKS, upgrades);
        var outcome =
                FluidRecyclerLogic.tick(
                        node.inlet.amount,
                        node.energy,
                        node.destroyedFluidMb,
                        freeRoom,
                        upgrades,
                        stats);
        if (!outcome.active()) {
            return false;
        }
        node.inlet.drain(outcome.destroyedMb(), false);
        node.energy = Math.max(0.0, node.energy - outcome.energySpent());
        node.destroyedFluidMb = outcome.nextDestroyedFluidMb();
        if (outcome.scrapProduced() > 0) {
            insertScrap(node, scrap, outcome.scrapProduced());
        }
        node.preview = node.inlet.amount > 0 || node.destroyedFluidMb > 0 ? scrap : ItemStack.EMPTY;
        node.setChanged();
        return true;
    }

    private static int scrapOutputRoom(WorkshopNode node, ItemStack scrap) {
        if (scrap.isEmpty()) {
            return 0;
        }
        var current = node.inventory.getItem(WorkshopInventory.OUTPUT_START);
        if (current.isEmpty()) {
            return scrap.getMaxStackSize();
        }
        if (!WorkshopPlatform.sameItem(current, scrap)) {
            return 0;
        }
        return Math.max(0, current.getMaxStackSize() - current.getCount());
    }

    private static void insertScrap(WorkshopNode node, ItemStack template, int count) {
        if (count <= 0 || template.isEmpty()) {
            return;
        }
        var current = node.inventory.getItem(WorkshopInventory.OUTPUT_START);
        if (current.isEmpty()) {
            var created = template.copy();
            created.setCount(Math.min(count, template.getMaxStackSize()));
            node.inventory.setItem(WorkshopInventory.OUTPUT_START, created);
        } else if (WorkshopPlatform.sameItem(current, template)) {
            int room = Math.max(0, current.getMaxStackSize() - current.getCount());
            current.grow(Math.min(count, room));
        }
    }

    private static boolean spread(WorkshopNode node, ServerLevel level, Direction facing) {
        boolean redstonePaused =
                FluidSpreaderLogic.isPausedByRedstone(
                        level.hasNeighborSignal(node.getBlockPos()),
                        WorkshopAutomation.hasRedstoneInverter(node));
        var agent =
                node.inlet.amount > 0
                        ? PortableSprayRegistry.findChemicalAgent(
                                node.inlet.id,
                                tag -> WorkshopPlatform.fluidTagged(node.inlet.id, tag))
                        : null;
        int mbCost = FluidSpreaderLogic.fluidMbPerTick(agent);
        int euCost = FluidSpreaderLogic.energyPerTick(node.mode);
        boolean modeMatches =
                agent != null
                        && FluidSpreaderLogic.matchesMode(
                                node.mode,
                                agent,
                                () -> WorkshopPlatform.isGaseousFluid(node.inlet.id));
        boolean readyToProbe =
                !redstonePaused
                        && agent != null
                        && modeMatches
                        && node.inlet.amount >= mbCost
                        && node.energy >= euCost;
        NozzleClearance clearance =
                readyToProbe
                        ? scanNozzle(
                                level,
                                node.getBlockPos(),
                                facing,
                                FluidSpreaderLogic.MAX_SPREAD_RANGE)
                        : NozzleClearance.CLEAR;
        var status =
                FluidSpreaderLogic.evaluateStatus(
                        redstonePaused,
                        agent != null,
                        node.inlet.amount,
                        mbCost,
                        modeMatches,
                        node.energy,
                        euCost,
                        clearance.distance());
        node.auxiliaryUnits = status.code();
        if (status != FluidSpreaderLogic.Status.RUNNING) {
            return false;
        }
        node.energy -= euCost;
        node.inlet.drain(mbCost, false);
        node.setChanged();
        PortableSprayLogic.emitBlockChemicalDispersion(
                level,
                node.getBlockPos(),
                facing,
                clearance.distance(),
                clearance.hitWall(),
                agent,
                node.mode == FluidSpreaderLogic.MODE_ATOMIZE,
                level.getGameTime());
        return true;
    }

    private record NozzleClearance(double distance, boolean hitWall) {
        static final NozzleClearance CLEAR =
                new NozzleClearance(FluidSpreaderLogic.MAX_SPREAD_RANGE, false);
    }

    private static NozzleClearance scanNozzle(
            ServerLevel level, BlockPos origin, Direction facing, double maxRange) {
        Vec3 forward = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vec3 start = Vec3.atCenterOf(origin).add(forward.scale(0.51));
        Vec3 end = start.add(forward.scale(maxRange));
        int steps = (int) Math.ceil(maxRange) + 1;
        for (int step = 1; step <= steps; step++) {
            BlockPos cursor = origin.relative(facing, step);
            if (!level.hasChunkAt(cursor)) {
                return new NozzleClearance(Math.max(0.0, step - 1.0), false);
            }
            var shape =
                    level.getBlockState(cursor)
                            .getCollisionShape(level, cursor, CollisionContext.empty());
            if (shape.isEmpty()) {
                continue;
            }
            var hit = shape.clip(start, end, cursor);
            if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
                return new NozzleClearance(start.distanceTo(hit.getLocation()), true);
            }
        }
        return new NozzleClearance(maxRange, false);
    }

    private static boolean distribute(WorkshopNode node, ServerLevel level, Direction facing) {
        if (node.inlet.amount == 0) {
            return false;
        }
        if (node.mode == 1) {
            return push(node, node.inlet, level, facing, node.inlet.capacity) > 0;
        }
        long tick = level.getGameTime();
        var faces = Direction.values();
        boolean moved = false;
        for (int offset = 0; offset < faces.length && node.inlet.amount > 0; offset++) {
            var side = faces[Math.floorMod(tick + offset, faces.length)];
            if (side != facing) {
                moved |= push(node, node.inlet, level, side, node.inlet.capacity) > 0;
            }
        }
        return moved;
    }

    static int changePriority(WorkshopNode node, Direction output) {
        int shift = output.ordinal() * 3;
        int priority = (priority(node, output) + 1) % 8;
        node.cycles = node.cycles & ~(7 << shift) | priority << shift;
        node.setChanged();
        return priority;
    }

    private static int priority(WorkshopNode node, Direction output) {
        return node.cycles >>> (output.ordinal() * 3) & 7;
    }

    private static boolean weighted(WorkshopNode node, ServerLevel level, Direction intake) {
        boolean moved = false;
        for (int priority = 7; priority >= 0 && node.inlet.amount > 0; priority--) {
            for (var output : Direction.values()) {
                if (output != intake && priority(node, output) == priority) {
                    moved |= push(node, node.inlet, level, output, node.inlet.capacity) > 0;
                }
            }
        }
        return moved;
    }

    private static boolean pump(WorkshopNode node, ServerLevel level, Direction facing) {
        for (var side : Direction.values()) {
            if (side != facing && node.outlet.amount > 0) {
                push(node, node.outlet, level, side, WorkshopCells.VOLUME);
            }
        }
        var stats =
                WorkshopAutomation.stats(node, node.kind.duration, WorkshopAutomation.basic(node));
        if (!stats.operable()
                || node.energy < stats.energyPerTick()
                || node.inlet.amount >= node.inlet.capacity) {
            return false;
        }
        var input = node.getBlockPos().relative(facing);
        if (!MachineAccess.permits(node, facing, MachineAccess.Channel.FLUID, true)
                || !level.hasChunkAt(input)) {
            return false;
        }
        var state = level.getBlockState(input);
        var source = state.getFluidState();
        String expected = node.inlet.id;
        int space = Math.min(WorkshopCells.VOLUME, node.inlet.capacity - node.inlet.amount);
        var available =
                WorkshopPlatform.pullFluid(
                        level, input, facing.getOpposite(), expected, space, true);
        String worldFluid =
                source.isSource() && state.getBlock() instanceof LiquidBlock
                        ? WorkshopPlatform.worldFluidId(source.getType())
                        : "";
        boolean fromWorld =
                available.amount() == 0
                        && space == WorkshopCells.VOLUME
                        && !worldFluid.isEmpty()
                        && (expected.isEmpty() || expected.equals(worldFluid));
        if (available.amount() == 0 && !fromWorld) {
            return false;
        }
        if (node.cycleDuration != stats.duration()) {
            node.progress =
                    ProcessingUpgrades.progress(
                            node.progress, node.cycleDuration, stats.duration());
            node.cycleDuration = stats.duration();
        }
        if (node.progress + 1 >= stats.duration()) {
            Liquid extracted;
            if (fromWorld
                    && (PumpSource.preserve(node, level, input, state)
                            || level.setBlockAndUpdate(input, Blocks.AIR.defaultBlockState()))) {
                extracted = new Liquid(worldFluid, WorkshopCells.VOLUME);
            } else {
                extracted =
                        WorkshopPlatform.pullFluid(
                                level, input, facing.getOpposite(), expected, space, false);
            }
            if (extracted.amount() == 0) {
                return false;
            }
            node.inlet.fill(extracted.id(), extracted.amount(), false);
            node.progress = 0;
        } else {
            node.progress++;
        }
        node.energy -= stats.energyPerTick();
        node.setChanged();
        return true;
    }

    private static boolean electrolyze(WorkshopNode node, ServerLevel level) {
        var front = WorkshopBlock.direction(node.getBlockState());
        for (int relFace = 0; relFace < ElectrolyzerFaceRouting.FACE_COUNT; relFace++) {
            if (!node.faceRouting.isAutoPush(relFace)) {
                continue;
            }
            var worldSide = MachineAccess.worldSide(front, relFace);
            if (!MachineAccess.permits(node, worldSide, MachineAccess.Channel.FLUID, false)) {
                continue;
            }
            int slot = node.faceRouting.outputSlot(relFace);
            if (slot == ElectrolyzerFaceRouting.ANY_OUTPUT_SLOT) {
                push(node, node.outlet, level, worldSide, node.outlet.capacity);
                push(node, node.byproduct, level, worldSide, node.byproduct.capacity);
                push(node, node.tertiary, level, worldSide, node.tertiary.capacity);
            } else {
                var target = node.electrolyzerProductTank(slot);
                if (target != null) {
                    push(node, target, level, worldSide, target.capacity);
                }
            }
        }
        if (node.inlet.amount <= 0) {
            return false;
        }
        var recipe =
                ThermalProcessRegistry.findElectrolyzer(
                        node.inlet.id, tag -> WorkshopPlatform.fluidTagged(node.inlet.id, tag));
        if (recipe == null) {
            return false;
        }
        if (!recipe.id().equals(node.lastRecipe)) {
            if (!node.lastRecipe.isEmpty()) {
                node.progress = 0;
                node.cycleDuration = 0;
            }
            node.lastRecipe = recipe.id();
            node.setChanged();
        }
        // 0.1.0 counted 16 EU per tick. Carry any half-paid tick into the next actual debit.
        boolean legacy = node.cycleDuration == 0 && node.progress > 0;
        int baseDuration = recipe.durationTicks() > 0 ? recipe.durationTicks() : node.kind.duration;
        int baseEu = recipe.energyPerTick() > 0 ? recipe.energyPerTick() : node.kind.workingEu;
        var upgrades = WorkshopAutomation.basic(node);
        var stats = WorkshopAutomation.stats(node, baseDuration, baseEu, upgrades);
        if (!stats.operable()) return false;
        int duration = stats.duration();
        int workingEu = stats.energyPerTick();
        int debit = legacy ? Math.max(0, workingEu - (node.progress % 2) * 64) : workingEu;
        if (node.energy < debit || !canCommitElectrolyzer(node, recipe)) {
            return false;
        }
        if (legacy) {
            node.progress /= 2;
            node.cycleDuration = baseDuration;
        }
        if (node.cycleDuration != duration) {
            if (node.cycleDuration > 0) {
                node.progress =
                        ProcessingUpgrades.progress(node.progress, node.cycleDuration, duration);
            }
            node.cycleDuration = duration;
        }
        node.energy -= debit;
        if (++node.progress >= duration) {
            int batches = Math.min(4096, stats.operations());
            for (int batch = 0; batch < batches; batch++) {
                if (!canCommitElectrolyzer(node, recipe)) {
                    break;
                }
                commitElectrolyzer(node, recipe);
            }
            node.progress = 0;
        }
        node.setChanged();
        return true;
    }

    private static boolean canCommitElectrolyzer(
            WorkshopNode node, ThermalProcessRegistry.ElectrolyzerRecipe recipe) {
        if (node.inlet.amount < recipe.inputMb()) {
            return false;
        }
        if (!WorkshopPlatform.fluidExists(recipe.primaryFluid())
                || node.outlet.fill(recipe.primaryFluid(), recipe.primaryMb(), true)
                        != recipe.primaryMb()) {
            return false;
        }
        if (recipe.hasSecondary()
                && (!WorkshopPlatform.fluidExists(recipe.secondaryFluid())
                        || node.byproduct.fill(recipe.secondaryFluid(), recipe.secondaryMb(), true)
                                != recipe.secondaryMb())) {
            return false;
        }
        if (recipe.hasTertiary()
                && (!WorkshopPlatform.fluidExists(recipe.tertiaryFluid())
                        || node.tertiary.fill(recipe.tertiaryFluid(), recipe.tertiaryMb(), true)
                                != recipe.tertiaryMb())) {
            return false;
        }
        return true;
    }

    private static void commitElectrolyzer(
            WorkshopNode node, ThermalProcessRegistry.ElectrolyzerRecipe recipe) {
        node.inlet.drain(recipe.inputMb(), false);
        node.outlet.fill(recipe.primaryFluid(), recipe.primaryMb(), false);
        if (recipe.hasSecondary()) {
            node.byproduct.fill(recipe.secondaryFluid(), recipe.secondaryMb(), false);
        }
        if (recipe.hasTertiary()) {
            node.tertiary.fill(recipe.tertiaryFluid(), recipe.tertiaryMb(), false);
        }
    }

    private static boolean stirling(WorkshopNode node, ServerLevel level, Direction facing) {
        int room = (int) (node.energyCapacity() - node.energy);
        if (room <= 0) return false;
        var generated =
                StirlingPhysics.generate(
                        room,
                        node.stirlingPendingTenths,
                        demand -> neighboringHeat(node, level, facing, demand));
        if (generated.storedFe() == 0) return false;
        node.energy += generated.storedFe();
        node.stirlingPendingTenths = generated.pendingTenths();
        node.setChanged();
        return true;
    }

    static int neighboringHeat(WorkshopNode node, ServerLevel level, Direction facing, int demand) {
        return com.machinera.mhera.power.WorldHeat.pull(level, node.getBlockPos(), facing, demand);
    }

    static int push(
            WorkshopNode node,
            WorkshopNode.Tank tank,
            ServerLevel level,
            Direction direction,
            int maximum) {
        if (tank.amount == 0
                || !MachineAccess.permits(node, direction, MachineAccess.Channel.FLUID, false)) {
            return 0;
        }
        var pos = node.getBlockPos().relative(direction);
        int accepted =
                WorkshopPlatform.pushFluid(
                        level,
                        pos,
                        direction.getOpposite(),
                        tank.id,
                        Math.min(maximum, tank.amount));
        if (accepted > 0) {
            tank.drain(accepted, false);
            node.setChanged();
        }
        return accepted;
    }
}
