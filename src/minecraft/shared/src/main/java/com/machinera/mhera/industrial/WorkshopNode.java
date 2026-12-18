package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ElectricHeaterPhysics;
import com.machinera.mhera.content.ElectrolyzerFaceRouting;
import com.machinera.mhera.content.KineticTransmitter;
import com.machinera.mhera.content.PortableSprayRegistry;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.content.StirlingPhysics;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.equipment.WindMeter;
import com.machinera.mhera.logistics.FluidContents;
import com.machinera.mhera.logistics.FluidContentsProvider;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.power.EuBuffer;
import com.machinera.mhera.power.PowerOutputProvider;
import com.machinera.mhera.power.RotorRegistry;
import com.machinera.mhera.power.WindMeterTarget;
import com.machinera.mhera.power.WorldEnergy;
import com.machinera.mhera.power.WorldHeatSource;
import com.machinera.mhera.power.WorldKineticSource;
import com.machinera.mhera.power.WorldPowerPort;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A placed industrial processor. Native items and fluids commit together when one job completes.
 */
public final class WorkshopNode extends WorkshopSaveBase
        implements com.machinera.mhera.access.MachineAccessTarget,
                WorldPowerPort,
                WorldHeatSource,
                WorldKineticSource,
                WindMeterTarget,
                FluidContentsProvider,
                PowerOutputProvider,
                EuBuffer,
                MenuProvider {
    static final int BLAST_FURNACE_WORK_HEAT = 50_000;
    private static final int BLAST_FURNACE_HEAT_CAPACITY = 100_000;
    // Work requires heat strictly above minHeat. The hottest built-in recipes need 5,000 HU.
    private static final int CENTRIFUGE_STANDBY_HEAT = 5_001;
    private static final Set<Face> SIDES = Set.copyOf(EnumSet.allOf(Face.class));
    final WorkshopKind kind;
    final WorkshopInventory inventory = new WorkshopInventory(this);
    final Tank inlet;
    final Tank outlet;
    final Tank byproduct;
    final Tank tertiary;
    final ElectrolyzerFaceRouting faceRouting = new ElectrolyzerFaceRouting();
    final KineticTransmitter kineticTransmitter;
    double energy;
    int heaterCredit;
    int stirlingPendingTenths;
    int heat;
    int heatFuelTicks;
    boolean solidProducesAsh;
    ItemStack completedFuel = ItemStack.EMPTY;
    int progress;
    int destroyedFluidMb;
    int mode;
    int cycles;
    int amplifier;
    int fractionalMatter;
    int cycleDuration;
    ItemStack preview = ItemStack.EMPTY;
    int auxiliaryUnits;
    int visualRotorMaterial;
    int visualRotorRate;
    WaterConnectivity waterConnectivity;
    PumpSource pumpSource;
    long rotorSampleTick = Long.MIN_VALUE;
    int rotorSample;
    int rotorWearTicks;
    long handledAt = Long.MIN_VALUE;
    long kineticAt = Long.MIN_VALUE;
    String lastRecipe = "";
    private long lastServerTick = Long.MIN_VALUE;
    private long flowDisplayUntil = Long.MIN_VALUE;
    private long generatedHeatAt = Long.MIN_VALUE;
    private int deliveredHeat;

    WorkshopNode(BlockPos pos, BlockState state) {
        super(WorkshopPlatform.type(), pos, state);
        kind = ((WorkshopBlock) state.getBlock()).kind;
        inlet = new Tank(kind.inputVolume());
        outlet =
                switch (kind) {
                    case FLUID_BOTTLER,
                            FLUID_REGULATOR,
                            FLUID_DISTRIBUTOR,
                            FLUID_SPREADER,
                            WEIGHTED_DISTRIBUTOR,
                            PUMP,
                            SEMIFLUID,
                            FLUID_HEAT ->
                            inlet;
                    default -> new Tank(kind.outputVolume());
                };
        byproduct =
                new Tank(
                        kind == WorkshopKind.ELECTROLYZER || kind == WorkshopKind.STEAM_TURBINE
                                ? kind.outputVolume()
                                : 0);
        tertiary = new Tank(kind.tertiaryVolume());
        kineticTransmitter =
                kind == WorkshopKind.KINETIC_TRANSMITTER ? new KineticTransmitter() : null;
    }

    void tick(ServerLevel level) {
        lastServerTick = level.getGameTime();
        servicePowerItem();
        WorkshopAutomation.tick(this, level);
        if (kind == WorkshopKind.ORE_WASHER) {
            refillContainers(
                    WorkshopInventory.WASHER_WATER_SLOT,
                    WorkshopInventory.WASHER_CONTAINER_RETURN_SLOT);
        } else if (kind == WorkshopKind.BLAST_FURNACE) {
            refillContainers(WorkshopInventory.AUX_SLOT, WorkshopInventory.RETURN_SLOT);
        } else if (kind == WorkshopKind.PUMP) {
            transferContainer(0, WorkshopInventory.OUTPUT_START, true);
        } else if (kind == WorkshopKind.FLUID_SPREADER) {
            refillContainers(0, WorkshopInventory.OUTPUT_START);
        } else if (kind == WorkshopKind.FLUID_RECYCLER) {
            refillContainers(0, WorkshopInventory.RETURN_SLOT);
        } else if (kind == WorkshopKind.ELECTROLYZER) {
            refillContainers(0, WorkshopInventory.OUTPUT_START);
            fillFromTank(outlet, 1, WorkshopInventory.OUTPUT_START + 1);
            fillFromTank(byproduct, 2, WorkshopInventory.OUTPUT_START + 2);
            fillFromTank(tertiary, 3, WorkshopInventory.OUTPUT_START + 3);
        }
        if (kind == WorkshopKind.SOLID_HEAT) {
            clearStaleDeliveredHeat();
            tickSolidHeat(level);
            return;
        }
        if (kind == WorkshopKind.ELECTRIC_HEAT) {
            clearStaleDeliveredHeat();
            setActive(level, generatedHeatAt >= lastServerTick - 1 && deliveredHeat > 0);
            return;
        }
        if (WorkshopDevices.tick(this, level)
                || WorkshopThermal.tick(this, level)
                || WorkshopKinetic.tick(this, level)
                || WorkshopMatter.tick(this, level)
                || WorkshopCokeKiln.tick(this, level)) {
            return;
        }
        var job = WorkshopPlans.plan(this, level);
        preview = job == null || job.products().isEmpty() ? ItemStack.EMPTY : job.products().get(0);
        var outputs =
                job == null
                        ? null
                        : kind == WorkshopKind.INDUCTION
                                ? inductionOutputs(job)
                                : packed(job.products());
        if (kind == WorkshopKind.BLAST_FURNACE) {
            heatBlastFurnace(level);
        }
        boolean preheated =
                (kind == WorkshopKind.CENTRIFUGE || kind == WorkshopKind.INDUCTION)
                        && warmElectric(level, outputs == null ? null : job);
        if (job == null || outputs == null) {
            resetProgress();
            setActive(level, kind == WorkshopKind.BLAST_FURNACE && heat >= BLAST_FURNACE_WORK_HEAT);
            return;
        }
        if (!job.key().equals(lastRecipe)) {
            progress = 0;
            cycleDuration = 0;
            lastRecipe = job.key();
            setChanged();
        }
        var upgrades = WorkshopAutomation.basic(this);
        var stats = WorkshopAutomation.stats(this, job.duration(), upgrades);
        if (!stats.operable()) {
            setActive(level, false);
            return;
        }
        int duration = stats.duration();
        if (cycleDuration != duration) {
            if (cycleDuration > 0) {
                progress = ProcessingUpgrades.progress(progress, cycleDuration, duration);
            }
            cycleDuration = duration;
            setChanged();
        }
        boolean operating = canWork(job, stats.energyPerTick());
        if (operating) {
            energy -= stats.energyPerTick();
            if (kind == WorkshopKind.CENTRIFUGE
                    && !preheated
                    && progress + 1 < duration
                    && energy >= 4) {
                energy -= 4;
            }
            if (job.gasPerTick().amount() > 0) {
                inlet.drain(job.gasPerTick().amount(), false);
            }
            int advances = kind == WorkshopKind.INDUCTION ? Math.max(1, heat / 500) : 1;
            progress += advances;
            if (progress >= duration) {
                apply(level, job, outputs);
                if (stats.operations() > 1) {
                    applyAdditionalOperations(level, job, stats.operations() - 1);
                }
                progress = 0;
            }
            setChanged();
        }
        setActive(
                level,
                operating || kind == WorkshopKind.BLAST_FURNACE && heat >= BLAST_FURNACE_WORK_HEAT);
    }

    private void applyAdditionalOperations(ServerLevel level, WorkshopPlans.Job first, int count) {
        for (int batch = 0; batch < Math.min(4096, count); batch++) {
            var next = WorkshopPlans.plan(this, level);
            if (next == null || !next.key().equals(first.key()) || !canWork(next, 0)) {
                return;
            }
            var products = packed(next.products());
            if (products == null) {
                return;
            }
            apply(level, next, products);
        }
    }

    private boolean canWork(WorkshopPlans.Job job, int operatingEu) {
        var required = job.requested();
        var gas = job.gasPerTick();
        var product = job.product();
        return energy >= operatingEu
                && (required.amount() == 0 || inlet.has(required.id(), required.amount()))
                && (gas.amount() == 0 || inlet.has(gas.id(), gas.amount()))
                && (product.amount() == 0
                        || WorkshopPlatform.fluidExists(product.id())
                                && outlet.fill(product.id(), product.amount(), true)
                                        == product.amount())
                && (kind != WorkshopKind.CENTRIFUGE || heat > job.heat())
                && (kind != WorkshopKind.BLAST_FURNACE || heat >= BLAST_FURNACE_WORK_HEAT);
    }

    boolean canOutputTo(int lane, ItemStack product) {
        var current = inventory.getItem(WorkshopInventory.OUTPUT_START + lane);
        return current.isEmpty()
                || WorkshopPlatform.sameItem(current, product)
                        && current.getCount() + product.getCount() <= current.getMaxStackSize();
    }

    void appendOutput(ItemStack product) {
        var existing = inventory.getItem(WorkshopInventory.OUTPUT_START);
        if (existing.isEmpty()) {
            inventory.setItem(WorkshopInventory.OUTPUT_START, product);
        } else {
            existing.grow(product.getCount());
            setChanged();
        }
    }

    private List<ItemStack> inductionOutputs(WorkshopPlans.Job job) {
        var slots =
                new ArrayList<>(
                        List.of(
                                inventory.getItem(WorkshopInventory.OUTPUT_START).copy(),
                                inventory.getItem(WorkshopInventory.OUTPUT_START + 1).copy()));
        for (int index = 0; index < job.input().size(); index++) {
            int lane = job.input().get(index).slot();
            var product = job.products().get(index);
            var current = slots.get(lane);
            if (current.isEmpty()) {
                slots.set(lane, product.copy());
            } else {
                current.grow(product.getCount());
            }
        }
        return slots;
    }

    private List<ItemStack> packed(List<ItemStack> products) {
        var slots = new ArrayList<ItemStack>();
        for (int slot = WorkshopInventory.OUTPUT_START;
                slot < WorkshopInventory.OUTPUT_START + kind.outputSlots();
                slot++) {
            slots.add(inventory.getItem(slot).copy());
        }
        for (var result : products) {
            if (result.isEmpty()) {
                return null;
            }
            int remaining = result.getCount();
            for (int index = 0; index < slots.size() && remaining > 0; index++) {
                var there = slots.get(index);
                if (!there.isEmpty() && WorkshopPlatform.sameItem(there, result)) {
                    int moved = Math.min(remaining, there.getMaxStackSize() - there.getCount());
                    there.grow(moved);
                    remaining -= moved;
                }
            }
            for (int index = 0; index < slots.size() && remaining > 0; index++) {
                if (slots.get(index).isEmpty()) {
                    int moved = Math.min(remaining, result.getMaxStackSize());
                    var added = result.copy();
                    added.setCount(moved);
                    slots.set(index, added);
                    remaining -= moved;
                }
            }
            if (remaining > 0) {
                return null;
            }
        }
        return slots;
    }

    private void apply(ServerLevel level, WorkshopPlans.Job job, List<ItemStack> outputs) {
        for (var input : job.input()) {
            inventory.removeItem(input.slot(), input.count());
        }
        inlet.drain(job.requested().amount(), false);
        outlet.fill(job.product().id(), job.product().amount(), false);
        if (kind != WorkshopKind.RECYCLER || level.getRandom().nextInt(8) == 0) {
            writeOutput(outputs);
        }
    }

    private void writeOutput(List<ItemStack> outputs) {
        for (int index = 0; index < outputs.size(); index++) {
            inventory.setItem(WorkshopInventory.OUTPUT_START + index, outputs.get(index));
        }
    }

    private void heatBlastFurnace(ServerLevel level) {
        var face = WorkshopBlock.direction(getBlockState());
        int old = heat;
        int gained =
                WorkshopDevices.neighboringHeat(
                        this, level, face, Math.max(1, BLAST_FURNACE_HEAT_CAPACITY - heat));
        heat =
                gained == 0
                        ? Math.max(0, heat - 1)
                        : Math.min(BLAST_FURNACE_HEAT_CAPACITY, heat + gained);
        if (heat != old) {
            setChanged();
        }
    }

    private boolean warmElectric(ServerLevel level, WorkshopPlans.Job job) {
        if (energy < 4 || (job == null && !WorkshopAutomation.effectiveSignal(this, level))) {
            if (heat > 0) {
                heat--;
                setChanged();
            }
            return false;
        }
        int target = 10_000;
        if (kind == WorkshopKind.CENTRIFUGE) {
            target = job == null ? CENTRIFUGE_STANDBY_HEAT : job.heat() + 1;
        }
        if (heat < target) {
            heat++;
        } else if (kind != WorkshopKind.CENTRIFUGE || job != null) {
            // Only standby pays here at full heat. Running batches pay upkeep in tick().
            return false;
        }
        energy -= 4;
        setChanged();
        return true;
    }

    private void resetProgress() {
        if (progress != 0 || !lastRecipe.isEmpty()) {
            progress = 0;
            lastRecipe = "";
            cycleDuration = 0;
            setChanged();
        }
    }

    int bladeHardness() {
        return WorkshopRecipeRegistry.bladeHardness(
                WorkshopPlatform.itemId(inventory.getItem(WorkshopInventory.AUX_SLOT)));
    }

    void cycleMode() {
        selectMode((mode + 1) % kind.modes());
    }

    void selectMode(int requested) {
        if (mode != requested) {
            mode = requested;
            if (kind == WorkshopKind.CLASSIC_ELECTROLYZER) {
                WorldEnergy.connect(this);
                MachineAccess.refresh(this);
            }
            resetProgress();
            setChanged();
        }
    }

    void swapTanks() {
        if (swapTankContents(inlet, outlet)) {
            resetProgress();
            setChanged();
        }
    }

    static boolean swapTankContents(Tank first, Tank second) {
        if (first == null || second == null || first == second) {
            return false;
        }
        if (first.amount <= 0 && second.amount <= 0) {
            return false;
        }
        if (first.amount > second.capacity || second.amount > first.capacity) {
            return false;
        }
        String firstId = first.id;
        int firstAmount = first.amount;
        first.id = second.amount > 0 ? second.id : "";
        first.amount = second.amount;
        second.id = firstAmount > 0 ? firstId : "";
        second.amount = firstAmount;
        return true;
    }

    private void servicePowerItem() {
        var stack = inventory.getItem(WorkshopInventory.POWER_ITEM_SLOT);
        if (stack.isEmpty()) return;
        int tier = energyTier();
        if (kind.chargesItem()) {
            com.machinera.mhera.power.FeTransfer.charge(this, stack, maxExtract());
        } else if (kind.dischargesItem()) {
            double room = energyCapacity() - energy;
            if (room > 0) com.machinera.mhera.power.FeTransfer.discharge(this, stack, maxReceive());
        }
    }

    void refillContainers(int inputSlot, int returnSlot) {
        for (int queued = inventory.getItem(inputSlot).getCount(); queued > 0; queued--) {
            if (!transferContainer(inputSlot, returnSlot, false)) return;
        }
    }

    private boolean transferContainer(int inputSlot, int returnSlot, boolean filling) {
        var input = inventory.getItem(inputSlot);
        if (input.isEmpty() || !filling && inlet.amount >= inlet.capacity) return false;
        var moved =
                filling
                        ? WorkshopPlatform.fillContainer(inlet, input)
                        : WorkshopPlatform.drainWholeContainer(inlet, input);
        if (moved == null) return false;
        var remainder = moved.stack();
        var previous = inventory.getItem(returnSlot);
        if (!remainder.isEmpty()
                && !previous.isEmpty()
                && (!WorkshopPlatform.sameItem(previous, remainder)
                        || previous.getCount() + remainder.getCount()
                                > previous.getMaxStackSize())) {
            return false;
        }
        int amount = moved.liquid().amount();
        String fluid = moved.liquid().id();
        if (filling) {
            if (!inlet.has(fluid, amount)) return false;
            inlet.drain(amount, false);
        } else {
            if (receiveFluid(fluid, amount, true) != amount) return false;
            inlet.fill(fluid, amount, false);
        }
        inventory.removeItem(inputSlot, 1);
        if (previous.isEmpty()) {
            inventory.setItem(returnSlot, remainder);
        } else if (!remainder.isEmpty()) {
            previous.grow(remainder.getCount());
        }
        setChanged();
        return true;
    }

    void fillFromTank(Tank tank, int inputSlot, int returnSlot) {
        if (tank == null || tank.amount <= 0) {
            return;
        }
        for (int queued = inventory.getItem(inputSlot).getCount();
                queued > 0 && tank.amount > 0;
                queued--) {
            if (!fillSingleFromTank(tank, inputSlot, returnSlot)) {
                return;
            }
        }
    }

    private boolean fillSingleFromTank(Tank tank, int inputSlot, int returnSlot) {
        var input = inventory.getItem(inputSlot);
        if (input.isEmpty() || tank.amount <= 0) {
            return false;
        }
        var moved = WorkshopPlatform.fillContainer(tank, input);
        if (moved == null || moved.stack().isEmpty()) {
            return false;
        }
        int amount = moved.liquid().amount();
        String fluid = moved.liquid().id();
        if (amount <= 0 || !tank.has(fluid, amount)) {
            return false;
        }
        var result = moved.stack();
        boolean stillNeedsMore = canAcceptMoreFluid(result, fluid);
        if (stillNeedsMore) {
            // Keep stackable cells waiting for a full batch; top up unstackable containers in-place
            // until full so partially filled items never jam the output slot.
            if (input.getCount() != 1 || input.getMaxStackSize() != 1) {
                return false;
            }
            tank.drain(amount, false);
            inventory.setItem(inputSlot, result);
            setChanged();
            return false;
        }
        var previous = inventory.getItem(returnSlot);
        if (!previous.isEmpty()
                && (!WorkshopPlatform.sameItem(previous, result)
                        || previous.getCount() + result.getCount() > previous.getMaxStackSize())) {
            return false;
        }
        tank.drain(amount, false);
        inventory.removeItem(inputSlot, 1);
        if (previous.isEmpty()) {
            inventory.setItem(returnSlot, result);
        } else {
            previous.grow(result.getCount());
        }
        setChanged();
        return true;
    }

    private static boolean canAcceptMoreFluid(ItemStack stack, String fluidId) {
        if (!WorkshopPlatform.canSupplyContainer(stack, true)) {
            return false;
        }
        var probe = new Tank(WorkshopCells.VOLUME);
        probe.fill(fluidId, WorkshopCells.VOLUME, false);
        return WorkshopPlatform.fillContainer(probe, stack) != null;
    }

    int relativeFace(Direction worldSide) {
        if (worldSide == null) {
            return -1;
        }
        var front = WorkshopBlock.direction(getBlockState());
        for (int face = 0; face < ElectrolyzerFaceRouting.FACE_COUNT; face++) {
            if (MachineAccess.worldSide(front, face) == worldSide) {
                return face;
            }
        }
        return -1;
    }

    Tank electrolyzerTank(int index) {
        return switch (index) {
            case 0 -> inlet;
            case 1 -> outlet;
            case 2 -> byproduct;
            case 3 -> tertiary;
            default -> null;
        };
    }

    Tank electrolyzerProductTank(int productSlot) {
        return switch (productSlot) {
            case 0 -> outlet;
            case 1 -> byproduct;
            case 2 -> tertiary;
            default -> null;
        };
    }

    boolean interactElectrolyzerTank(Player player, int tankIndex, boolean dump) {
        if (kind != WorkshopKind.ELECTROLYZER || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        var tank = electrolyzerTank(tankIndex);
        if (tank == null || tank.capacity <= 0) {
            return false;
        }
        if (dump) {
            if (tank.amount > 0) {
                tank.drain(tank.amount, false);
                if (tankIndex == 0) {
                    resetProgress();
                }
                setChanged();
            }
            return true;
        }
        var carried = serverPlayer.containerMenu.getCarried();
        if (carried.isEmpty()) {
            return false;
        }
        var single = carried.copy();
        single.setCount(1);
        if (tankIndex == 0) {
            var drained = WorkshopPlatform.drainWholeContainer(inlet, single);
            if (drained != null
                    && drained.liquid().amount() > 0
                    && receiveFluid(drained.liquid().id(), drained.liquid().amount(), true)
                            == drained.liquid().amount()) {
                inlet.fill(drained.liquid().id(), drained.liquid().amount(), false);
                applyCarriedContainerResult(serverPlayer, carried, drained.stack());
                setChanged();
                return true;
            }
        }
        if (tank.amount > 0) {
            var filled = WorkshopPlatform.fillContainer(tank, single);
            if (filled != null && filled.liquid().amount() > 0) {
                tank.drain(filled.liquid().amount(), false);
                applyCarriedContainerResult(serverPlayer, carried, filled.stack());
                setChanged();
                return true;
            }
        }
        return false;
    }

    boolean interactSpreaderTank(Player player, boolean dump) {
        if (kind != WorkshopKind.FLUID_SPREADER || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (dump) {
            if (inlet.amount > 0) {
                inlet.drain(inlet.amount, false);
                setChanged();
            }
            return true;
        }
        var carried = serverPlayer.containerMenu.getCarried();
        if (carried.isEmpty()) {
            return false;
        }
        var single = carried.copy();
        single.setCount(1);
        var drained = WorkshopPlatform.drainWholeContainer(inlet, single);
        if (drained != null
                && drained.liquid().amount() > 0
                && receiveFluid(drained.liquid().id(), drained.liquid().amount(), true)
                        == drained.liquid().amount()) {
            inlet.fill(drained.liquid().id(), drained.liquid().amount(), false);
            applyCarriedContainerResult(serverPlayer, carried, drained.stack());
            setChanged();
            return true;
        }
        if (inlet.amount > 0) {
            var filled = WorkshopPlatform.fillContainer(inlet, single);
            if (filled != null && filled.liquid().amount() > 0) {
                inlet.drain(filled.liquid().amount(), false);
                applyCarriedContainerResult(serverPlayer, carried, filled.stack());
                setChanged();
                return true;
            }
        }
        return false;
    }

    boolean interactFluidRecyclerTank(Player player, boolean dump) {
        if (kind != WorkshopKind.FLUID_RECYCLER || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (dump) {
            if (inlet.amount > 0) {
                inlet.drain(inlet.amount, false);
                setChanged();
            }
            return true;
        }
        var carried = serverPlayer.containerMenu.getCarried();
        if (carried.isEmpty()) {
            return false;
        }
        var single = carried.copy();
        single.setCount(1);
        var drained = WorkshopPlatform.drainWholeContainer(inlet, single);
        if (drained != null
                && drained.liquid().amount() > 0
                && receiveFluid(drained.liquid().id(), drained.liquid().amount(), true)
                        == drained.liquid().amount()) {
            inlet.fill(drained.liquid().id(), drained.liquid().amount(), false);
            applyCarriedContainerResult(serverPlayer, carried, drained.stack());
            setChanged();
            return true;
        }
        return false;
    }

    private static void applyCarriedContainerResult(
            ServerPlayer player, ItemStack carried, ItemStack remainder) {
        if (player.getAbilities().instabuild) {
            return;
        }
        if (carried.getCount() == 1) {
            player.containerMenu.setCarried(remainder);
        } else {
            carried.shrink(1);
            if (!remainder.isEmpty() && !player.getInventory().add(remainder)) {
                player.drop(remainder, false);
            }
        }
        player.containerMenu.broadcastChanges();
    }

    String modeKey() {
        return "gui.mhera.workshop." + kind.path + "." + mode;
    }

    /** Finds a loaded pump with one complete liter for a neighboring compressor. */
    public static WorkshopNode connectedWaterPump(ServerLevel level, BlockPos compressor) {
        for (var face : Direction.values()) {
            var pos = compressor.relative(face);
            if (level.hasChunkAt(pos)
                    && level.getBlockEntity(pos) instanceof WorkshopNode pump
                    && pump.kind == WorkshopKind.PUMP
                    && !pump.isRemoved()
                    && pump.accessibleOutput(face.getOpposite()) != null
                    && pump.outlet.has("minecraft:water", WorkshopCells.VOLUME)) {
                return pump;
            }
        }
        return null;
    }

    /** Commits the checked liter once the compressor is ready to publish its snowball. */
    public void consumeCompressionWater() {
        if (kind == WorkshopKind.PUMP && outlet.has("minecraft:water", WorkshopCells.VOLUME)) {
            outlet.drain(WorkshopCells.VOLUME, false);
            setChanged();
        }
    }

    boolean exposesIntake(Direction side) {
        if (kind == WorkshopKind.PUMP) {
            return false;
        }
        if (side == null) {
            return inlet.capacity > 0;
        }
        Direction direction = WorkshopBlock.direction(getBlockState());
        return switch (kind) {
            case FLUID_REGULATOR, FLUID_SPREADER -> side != direction;
            case FLUID_DISTRIBUTOR -> (side == direction) == (mode == 0);
            case WEIGHTED_DISTRIBUTOR -> side == direction;
            case ELECTROLYZER -> faceRouting.allowsInput(relativeFace(side));
            default -> inlet.capacity > 0;
        };
    }

    List<Tank> accessibleOutputs(Direction side) {
        if (outlet.capacity == 0) {
            return List.of();
        }
        if (kind == WorkshopKind.ELECTROLYZER) {
            if (side == null) {
                return List.of(outlet, byproduct, tertiary);
            }
            int slot = faceRouting.outputSlot(relativeFace(side));
            return switch (slot) {
                case 0 -> List.of(outlet);
                case 1 -> List.of(byproduct);
                case 2 -> List.of(tertiary);
                case ElectrolyzerFaceRouting.ANY_OUTPUT_SLOT ->
                        List.of(outlet, byproduct, tertiary);
                default -> List.of();
            };
        }
        var single = accessibleOutputTank(side, "");
        return single == null ? List.of() : List.of(single);
    }

    Tank accessibleOutput(Direction side) {
        return accessibleOutputTank(side, "");
    }

    Tank accessibleOutputTank(Direction side, String expected) {
        if (outlet.capacity == 0) {
            return null;
        }
        if (kind == WorkshopKind.ELECTROLYZER) {
            var candidates = accessibleOutputs(side);
            if (candidates.isEmpty()) {
                return null;
            }
            if (expected != null && !expected.isEmpty()) {
                for (var tank : candidates) {
                    if (tank.amount > 0 && tank.id.equals(expected)) {
                        return tank;
                    }
                }
                return null;
            }
            for (var tank : candidates) {
                if (tank.amount > 0) {
                    return tank;
                }
            }
            return candidates.get(0);
        }
        if (side == null) {
            return outlet;
        }
        Direction direction = WorkshopBlock.direction(getBlockState());
        return switch (kind) {
            case FLUID_DISTRIBUTOR -> (side != direction) == (mode == 0) ? outlet : null;
            case WEIGHTED_DISTRIBUTOR -> side != direction ? outlet : null;
            case PUMP -> side == direction ? null : outlet;
            case COKE_GRATE -> side == Direction.DOWN ? outlet : null;
            case FLUID_REGULATOR, FLUID_SPREADER, FLUID_HEAT, SEMIFLUID -> null;
            default -> outlet;
        };
    }

    boolean canReceiveFluid(String id) {
        return switch (kind) {
            case ORE_WASHER, SOLAR_DISTILLER -> WorkshopThermal.isWater(id);
            case ELECTROLYZER ->
                    com.machinera.mhera.content.ThermalProcessRegistry.findElectrolyzer(
                                    id, tag -> WorkshopPlatform.fluidTagged(id, tag))
                            != null;
            case BLAST_FURNACE -> WorkshopThermal.isBlastGas(id);
            case FERMENTER ->
                    com.machinera.mhera.content.ThermalProcessRegistry.findFermenter(
                                    id, tag -> WorkshopPlatform.fluidTagged(id, tag))
                            != null;
            case HEAT_EXCHANGER -> WorkshopThermal.canExchange(id);
            case REPLICATOR -> WorkshopThermal.isUuMatter(id);
            case FLUID_SPREADER ->
                    PortableSprayRegistry.isChemicalAgent(
                            id, tag -> WorkshopPlatform.fluidTagged(id, tag));
            case SEMIFLUID, FLUID_HEAT -> WorkshopThermal.validFuel(kind, id);
            case STEAM_BOILER, STIRLING_KINETIC ->
                    WorkshopThermal.isWater(id) || WorkshopThermal.isDistilledWater(id);
            case STEAM_REPRESSURIZER, STEAM_TURBINE, CONDENSER ->
                    WorkshopThermal.isSteam(id) || WorkshopThermal.isSuperheatedSteam(id);
            default -> WorkshopPlatform.fluidExists(id);
        };
    }

    int receiveFluid(String id, int requested, boolean simulate) {
        if (!canReceiveFluid(id)) {
            return 0;
        }
        int accepted = inlet.fill(id, requested, simulate);
        if (!simulate && accepted > 0) {
            setChanged();
        }
        return accepted;
    }

    int outputFluid(Tank tank, String expected, int requested, boolean simulate) {
        if (tank == null || (!expected.isEmpty() && !tank.id.equals(expected))) {
            return 0;
        }
        int drained = tank.drain(requested, simulate);
        if (!simulate && drained > 0) {
            setChanged();
        }
        return drained;
    }

    @Override
    public int pullHeat(ServerLevel level, Direction side, int maximum) {
        if (isRemoved() || maximum <= 0 || side != WorkshopBlock.direction(getBlockState())) {
            return 0;
        }
        switch (kind) {
            case SOLID_HEAT -> {
                return drawSolidHeat(level, maximum);
            }
            case RADIOISOTOPE_HEAT, FLUID_HEAT -> {
                return WorkshopThermal.drawHeat(this, level, maximum);
            }
            case HEAT_EXCHANGER -> {
                return WorkshopThermal.exchangeHeat(this, level, maximum);
            }
            case ELECTRIC_HEAT -> {}
            default -> {
                return 0;
            }
        }
        long time = level.getGameTime();
        if (generatedHeatAt != time) {
            deliveredHeat = 0;
        }
        int coils = installedHeaterCoils();
        if (coils == 0) {
            return 0;
        }
        var transfer =
                ElectricHeaterPhysics.supply(
                        coils, mode, (long) energy, deliveredHeat, maximum, heaterCredit);
        if (transfer.heatUnits() > 0) {
            generatedHeatAt = time;
            deliveredHeat += transfer.heatUnits();
            energy -= transfer.feSpent();
            heaterCredit = transfer.credit();
            setChanged();
            return transfer.heatUnits();
        }
        return 0;
    }

    private void clearStaleDeliveredHeat() {
        if (generatedHeatAt < lastServerTick - 1 && deliveredHeat != 0) {
            deliveredHeat = 0;
        }
    }

    /** Whether this workshop block is a heat generator or heat exchanger. */
    @Override
    public boolean isHeatSource() {
        return kind.heatSource();
    }

    /** Live heat output in HU/t delivered on the active or most recently completed server tick. */
    @Override
    public int currentHeatOutput() {
        if (!kind.heatSource() || !(getLevel() instanceof ServerLevel level)) {
            return 0;
        }
        long now = level.getGameTime();
        return switch (kind) {
            case ELECTRIC_HEAT -> {
                int delivered = generatedHeatAt >= now - 1 ? Math.max(0, deliveredHeat) : 0;
                yield Math.min(
                        ElectricHeaterPhysics.ratedHeatPerTick(installedHeaterCoils(), mode),
                        delivered);
            }
            case SOLID_HEAT -> generatedHeatAt >= now - 1 ? Math.max(0, deliveredHeat) : 0;
            case RADIOISOTOPE_HEAT -> {
                int delivered = handledAt >= now - 1 ? Math.max(0, auxiliaryUnits) : 0;
                yield Math.min(WorkshopThermal.maxHeatOutput(this), delivered);
            }
            case FLUID_HEAT, HEAT_EXCHANGER ->
                    handledAt >= now - 1 ? Math.max(0, auxiliaryUnits) : 0;
            default -> 0;
        };
    }

    /** Maximum heat output in HU/t currently available from installed parts, fuel, or hot fluid. */
    @Override
    public int maxHeatOutput() {
        return switch (kind) {
            case ELECTRIC_HEAT ->
                    ElectricHeaterPhysics.ratedHeatPerTick(installedHeaterCoils(), mode);
            case SOLID_HEAT ->
                    Math.max(
                            currentHeatOutput(),
                            heatFuelTicks > 0 ? 20 : Math.min(20, Math.max(0, heat)));
            case RADIOISOTOPE_HEAT -> WorkshopThermal.maxHeatOutput(this);
            case FLUID_HEAT, HEAT_EXCHANGER ->
                    Math.max(currentHeatOutput(), WorkshopThermal.maxHeatOutput(this));
            default -> 0;
        };
    }

    @Override
    public int drawKinetic(ServerLevel level, Direction side, int maxKu) {
        return maxKu <= 0 ? 0 : WorkshopKinetic.draw(this, level, side, maxKu);
    }

    @Override
    public boolean isKineticSource() {
        return switch (kind) {
            case ELECTRIC_KINETIC,
                    MANUAL_KINETIC,
                    WATER_KINETIC,
                    WIND_KINETIC,
                    STIRLING_KINETIC,
                    STEAM_TURBINE,
                    KINETIC_TRANSMITTER ->
                    true;
            default -> false;
        };
    }

    @Override
    public int currentKineticOutput() {
        if (!isKineticSource()) {
            return 0;
        }
        return switch (kind) {
            case WIND_KINETIC, WATER_KINETIC -> Math.max(0, auxiliaryUnits);
            case KINETIC_TRANSMITTER ->
                    getLevel() instanceof ServerLevel level && kineticTransmitter != null
                            ? kineticTransmitter.recentOutput(level.getGameTime())
                            : 0;
            default ->
                    getLevel() instanceof ServerLevel level && kineticAt >= level.getGameTime() - 1
                            ? Math.max(0, auxiliaryUnits)
                            : 0;
        };
    }

    @Override
    public WindMeter.Reading readWindMeter(ServerLevel level) {
        if (windRotor() < 0) {
            return null;
        }
        return windRotor() == 0
                ? new WindMeter.Reading(
                        Component.translatable("item.mhera.wind_meter.missing_rotor"), false)
                : new WindMeter.Reading(
                        Component.translatable(
                                "item.mhera.wind_meter.kinetic", windPotential(level)),
                        true);
    }

    int installedHeaterCoils() {
        return kind == WorkshopKind.ELECTRIC_HEAT ? inventory.installedComponents("mhera:coil") : 0;
    }

    static final int SOLID_HEAT_BUFFER = 8_000;

    private void tickSolidHeat(ServerLevel level) {
        if (heatFuelTicks > 0) {
            heat = Math.min(SOLID_HEAT_BUFFER, heat + 20);
            if (--heatFuelTicks == 0 && solidProducesAsh) {
                var ash = WorkshopPlatform.stack("mhera:ashes", 1);
                var output = packed(List.of(ash));
                if (output == null) {
                    net.minecraft.world.level.block.Block.popResource(level, getBlockPos(), ash);
                } else {
                    writeOutput(output);
                }
            }
            setChanged();
        } else if (heat < 200) {
            var fuel = inventory.getItem(0);
            int burn = WorkshopPlatform.solidFuelTime(level, fuel) / 4;
            if (burn > 0) {
                completedFuel = ItemStack.EMPTY;
                solidProducesAsh = WorkshopPlatform.itemId(fuel).equals("minecraft:coal");
                var consumed = inventory.removeItem(0, 1);
                var remainder = WorkshopPlatform.fuelRemainder(consumed);
                if (!remainder.isEmpty()) {
                    if (inventory.getItem(0).isEmpty()) {
                        inventory.setItem(0, remainder);
                        completedFuel = remainder.copy();
                    } else {
                        net.minecraft.world.level.block.Block.popResource(
                                level, getBlockPos(), remainder);
                    }
                }
                heatFuelTicks = burn;
                setChanged();
            }
        }
        setActive(level, heatFuelTicks > 0);
    }

    private int drawSolidHeat(ServerLevel level, int maximum) {
        long time = level.getGameTime();
        if (generatedHeatAt != time) {
            deliveredHeat = 0;
        }
        int heatUnits = Math.min(heat, Math.min(maximum, 20 - deliveredHeat));
        if (heatUnits > 0) {
            generatedHeatAt = time;
            deliveredHeat += heatUnits;
            heat -= heatUnits;
            setChanged();
        }
        return heatUnits;
    }

    void setActive(ServerLevel level, boolean active) {
        // A valve may transfer a whole bucket on just one tick out of twenty.
        if (kind == WorkshopKind.FLUID_REGULATOR
                || kind == WorkshopKind.FLUID_DISTRIBUTOR
                || kind == WorkshopKind.WEIGHTED_DISTRIBUTOR) {
            if (active) flowDisplayUntil = level.getGameTime() + 8;
            active = level.getGameTime() < flowDisplayUntil;
        }
        var state = getBlockState();
        if (state.getValue(WorkshopBlock.ACTIVE) != active) {
            level.setBlockAndUpdate(getBlockPos(), state.setValue(WorkshopBlock.ACTIVE, active));
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.mhera." + kind.path);
    }

    /** Stable renderer type: 0 none, 1 wood, 2 bronze, 3 iron, 4 steel, 5 carbon. */
    public int visualRotorType() {
        if (!kind.hasWorldRotor()) return 0;
        return getLevel() instanceof ServerLevel
                ? WindRotorMount.type(inventory.getItem(0))
                : visualRotorMaterial;
    }

    /** Server-sampled available rotor KU/t; zero means that the rotor is stopped. */
    public int visualRotorSpeed() {
        return kind.hasWorldRotor() ? visualRotorRate : 0;
    }

    String visualRotorItemId() {
        var spec = RotorRegistry.byNetworkId(visualRotorType());
        return spec == null ? "" : spec.itemId();
    }

    void acceptRotorVisual(String item, int legacyId, int speed) {
        acceptRotorVisual(RotorRegistry.resolveVisual(item, legacyId), speed);
    }

    void acceptRotorVisual(int rotor, int speed) {
        visualRotorMaterial = RotorRegistry.byNetworkId(rotor) != null ? rotor : 0;
        visualRotorRate = Math.max(0, speed);
    }

    void publishRotorVisual(ServerLevel level, int available) {
        int rotor = WindRotorMount.type(inventory.getItem(0));
        if (visualRotorRate != available || visualRotorMaterial != rotor) {
            acceptRotorVisual(rotor, available);
            var state = getBlockState();
            level.sendBlockUpdated(
                    getBlockPos(),
                    state,
                    state,
                    net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    /** Rotor rating for a wind kinetic device, zero when empty or negative for another kind. */
    public int windRotor() {
        return kind == WorkshopKind.WIND_KINETIC ? WorkshopKinetic.rotor(this) : -1;
    }

    /** Measures wind using the working rotor and native obstruction checks without drawing work. */
    public int windPotential(ServerLevel level) {
        return kind == WorkshopKind.WIND_KINETIC
                ? WorkshopKinetic.wind(this, level, WorkshopBlock.direction(getBlockState()))
                : 0;
    }

    @Override
    public boolean exposesMachineAccess() {
        return kind != WorkshopKind.KINETIC_TRANSMITTER;
    }

    @Override
    public BlockEntity accessController() {
        return kind.kilnPort() && getLevel() instanceof ServerLevel level
                ? WorkshopCokeKiln.controllerForPort(this, level)
                : null;
    }

    @Override
    public void visitAccessPorts(ServerLevel level, Consumer<BlockEntity> visitor) {
        if (kind == WorkshopKind.COKE_KILN) WorkshopCokeKiln.visitPorts(this, level, visitor);
    }

    @Override
    public boolean exchangeHeldFluid(Player player, InteractionHand hand, Direction side) {
        return !kind.kilnPort() && WorkshopPlatform.interactFluid(this, player, hand, side);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory player, Player opener) {
        if (!kind.hasScreen()
                || kind == WorkshopKind.COKE_KILN && !WorkshopCokeKiln.complete(this)) {
            return null;
        }
        return new WorkshopMenu(id, player, this);
    }

    @Override
    public boolean ranThisTick(ServerLevel world) {
        return !isRemoved() && world == getLevel() && lastServerTick == world.getGameTime();
    }

    @Override
    public Ports energyPorts() {
        if (kind == WorkshopKind.CLASSIC_ELECTROLYZER)
            return mode == 0
                    ? new Ports(SIDES, Set.of(), false)
                    : new Ports(Set.of(), SIDES, false);
        return kind.generatesPower()
                ? new Ports(Set.of(), SIDES, false)
                : new Ports(kind.capacity > 0 ? SIDES : Set.of(), Set.of(), false);
    }

    @Override
    public long maxReceive() {
        int power = kind.workingEu;
        if (kind == WorkshopKind.ELECTROLYZER && inlet.amount > 0) {
            var recipe =
                    com.machinera.mhera.content.ThermalProcessRegistry.findElectrolyzer(
                            inlet.id, tag -> WorkshopPlatform.fluidTagged(inlet.id, tag));
            if (recipe != null && recipe.energyPerTick() > 0) power = recipe.energyPerTick();
        }
        return WorkshopAutomation.basic(this).inputLimit(power);
    }

    @Override
    public long maxExtract() {
        return WorkshopAutomation.basic(this)
                .throughput(
                        switch (kind) {
                            case STIRLING -> StirlingPhysics.MAX_FE;
                            case KINETIC -> 2048;
                            case CLASSIC_ELECTROLYZER -> 4096;
                            default -> 128;
                        });
    }

    @Override
    public double offer() {
        return kind.generatesPower() || kind == WorkshopKind.CLASSIC_ELECTROLYZER && mode != 0
                ? Math.min(energy, maxExtract())
                : 0;
    }

    @Override
    public double draw(double requested) {
        if (!Double.isFinite(requested)
                || requested <= 0
                || !(kind.generatesPower()
                        || kind == WorkshopKind.CLASSIC_ELECTROLYZER && mode != 0)) {
            return 0;
        }
        double supplied = Math.min(energy, requested);
        energy -= supplied;
        if (supplied > 0) {
            setChanged();
        }
        return supplied;
    }

    @Override
    public double receive(double offered) {
        if (!Double.isFinite(offered) || offered <= 0 || kind.generatesPower()) {
            return 0;
        }
        double amount = Math.max(0, Math.min(offered, energyCapacity() - energy));
        if (amount > 0) {
            energy += amount;
            WorkshopMatter.applyAmplifier(this, amount);
            setChanged();
        }
        return amount;
    }

    @Override
    public EuBuffer.Reading bufferedEu() {
        return new EuBuffer.Reading(energy, energyCapacity());
    }

    /** Physical input, output, byproduct, and tertiary tanks, each listed once. */
    @Override
    public List<FluidContents> fluidContents() {
        var tanks = new ArrayList<FluidContents>(4);
        if (inlet.capacity > 0) tanks.add(readTank(inlet));
        if (outlet != inlet && outlet.capacity > 0) tanks.add(readTank(outlet));
        if (byproduct.capacity > 0) tanks.add(readTank(byproduct));
        if (tertiary.capacity > 0) tanks.add(readTank(tertiary));
        return tanks;
    }

    @Override
    public java.util.OptionalDouble displayedEuOutput(ServerLevel level) {
        return java.util.OptionalDouble.empty();
    }

    private static FluidContents readTank(Tank tank) {
        return tank.amount == 0
                ? FluidContents.empty(tank.capacity)
                : new FluidContents(
                        WorkshopPlatform.previewFluid(WorkshopPlatform.previewFluidId(tank.id)),
                        tank.amount,
                        tank.capacity);
    }

    /** Whether this workshop block entity is a Fluid Recycler. */
    public boolean isFluidRecycler() {
        return kind == WorkshopKind.FLUID_RECYCLER;
    }

    /** Carried destroyed fluid accumulator toward the next Scrap, in millibuckets. */
    public int destroyedFluidMb() {
        return destroyedFluidMb;
    }

    int energyCapacity() {
        var upgrades = WorkshopAutomation.basic(this);
        if (kind == WorkshopKind.FLUID_SPREADER || kind == WorkshopKind.SEMIFLUID) {
            return (int) Math.min(Integer.MAX_VALUE, kind.capacity + 40_000L * upgrades.storage());
        }
        return upgrades.equals(ProcessingUpgrades.NONE) || !WorkshopAutomation.supported(kind)
                ? kind.capacity
                : WorkshopAutomation.stats(this, kind.duration, upgrades).capacity();
    }

    int energyTier() {
        return kind.tier + WorkshopAutomation.basic(this).transformers();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        WindRotorClearance.attach(this);
        WorldEnergy.connect(this);
    }

    @Override
    public void onChunkUnloaded() {
        WindRotorClearance.detach(this);
        WorldEnergy.disconnect(this);
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        WindRotorClearance.detach(this);
        WorldEnergy.disconnect(this);
        super.setRemoved();
    }

    static final class Tank {
        final int capacity;
        String id = "";
        int amount;

        Tank(int capacity) {
            this.capacity = capacity;
        }

        boolean has(String fluid, int needed) {
            return amount >= needed && WorkshopThermal.matchesCanonical(id, fluid);
        }

        int fill(String fluid, int incoming, boolean simulate) {
            if (incoming <= 0 || fluid.isEmpty() || (!id.isEmpty() && !id.equals(fluid))) {
                return 0;
            }
            int accepted = Math.min(incoming, capacity - amount);
            if (!simulate && accepted > 0) {
                id = fluid;
                amount += accepted;
            }
            return accepted;
        }

        int drain(int requested, boolean simulate) {
            int taken = Math.min(amount, Math.max(0, requested));
            if (!simulate) {
                amount -= taken;
                if (amount == 0) {
                    id = "";
                }
            }
            return taken;
        }

        void restore(String fluid, int saved) {
            amount = 0;
            id = "";
            fluid = com.machinera.mhera.content.IndustrialFluid.savedId(fluid);
            if (WorkshopPlatform.fluidExists(fluid)) {
                fill(fluid, saved, false);
            }
        }
    }
}
