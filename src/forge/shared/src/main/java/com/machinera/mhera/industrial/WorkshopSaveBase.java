package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachinePortCache;
import com.machinera.mhera.access.ProcessingItemPort;
import com.machinera.mhera.content.FluidRecyclerLogic;
import com.machinera.mhera.content.StirlingPhysics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

abstract class WorkshopSaveBase extends BlockEntity {
    private final MachinePortCache automation = new MachinePortCache(this);

    WorkshopSaveBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        var node = (WorkshopNode) this;
        return node.kind.hasWorldRotor()
                ? WindRotorMount.bounds(node)
                : super.getRenderBoundingBox();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ((WorkshopNode) this).kind.hasWorldRotor()
                ? ClientboundBlockEntityDataPacket.create(this)
                : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        var node = (WorkshopNode) this;
        if (!node.kind.hasWorldRotor()) return super.getUpdateTag();
        var tag = new CompoundTag();
        tag.putInt("rotor", node.visualRotorType());
        tag.putString("rotorItem", node.visualRotorItemId());
        tag.putInt("speed", node.visualRotorSpeed());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        var node = (WorkshopNode) this;
        if (node.kind.hasWorldRotor())
            node.acceptRotorVisual(
                    tag.getString("rotorItem"), tag.getInt("rotor"), tag.getInt("speed"));
        else super.handleUpdateTag(tag);
    }

    @Override
    public void onDataPacket(
            net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        var node = (WorkshopNode) this;
        if (node.kind.hasWorldRotor()) {
            var tag = packet.getTag();
            if (tag != null)
                node.acceptRotorVisual(
                        tag.getString("rotorItem"), tag.getInt("rotor"), tag.getInt("speed"));
        } else super.onDataPacket(connection, packet);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        var node = (WorkshopNode) this;
        var items = NonNullList.withSize(WorkshopInventory.SIZE, ItemStack.EMPTY);
        for (int slot = 0; slot < items.size(); slot++) {
            items.set(slot, node.inventory.getItem(slot));
        }
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong("fe", (long) node.energy);
        tag.putInt("heater_credit", node.heaterCredit);
        if (node.kind == WorkshopKind.STIRLING && node.stirlingPendingTenths > 0)
            tag.putInt("stirling_pending_tenths", node.stirlingPendingTenths);
        tag.putInt("mhera_heat", node.heat);
        tag.putInt("mhera_heat_fuel", node.heatFuelTicks);
        if (node.inventory.isFuelProduct(node.inventory.getItem(0)))
            tag.put("mhera_fuel_return", node.completedFuel.save(new CompoundTag()));
        tag.putBoolean("mhera_coal_ash", node.solidProducesAsh);
        tag.putInt("mhera_progress", node.progress);
        if (node.kind == WorkshopKind.FLUID_RECYCLER && node.destroyedFluidMb > 0) {
            tag.putInt(FluidRecyclerLogic.NBT_DESTROYED_FLUID_MB, node.destroyedFluidMb);
        }
        tag.putInt("mhera_work_duration", node.cycleDuration);
        tag.putInt("mhera_mode", node.mode);
        tag.putInt("mhera_cycle_count", node.cycles);
        tag.putInt("mhera_rotor_wear_ticks", node.rotorWearTicks);
        tag.putInt("mhera_fractional_matter", node.fractionalMatter);
        tag.putInt("mhera_amplifier", node.amplifier);
        tag.putString("mhera_recipe", node.lastRecipe);
        saveTank(tag, "mhera_input_fluid", node.inlet);
        if (node.outlet != node.inlet) {
            saveTank(tag, "mhera_output_fluid", node.outlet);
        }
        saveTank(tag, "mhera_byproduct_fluid", node.byproduct);
        saveTank(tag, "mhera_tertiary_fluid", node.tertiary);
        if (node.kind == WorkshopKind.ELECTROLYZER && !node.faceRouting.isDefault()) {
            tag.putInt("mhera_face_routing", node.faceRouting.pack());
        }
    }

    private static void saveTank(CompoundTag tag, String field, WorkshopNode.Tank tank) {
        if (tank.amount > 0) {
            var saved = new CompoundTag();
            saved.putString("FluidName", tank.id);
            saved.putInt("Amount", tank.amount);
            tag.put(field, saved);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        var node = (WorkshopNode) this;
        var items = NonNullList.withSize(WorkshopInventory.SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        for (int slot = 0; slot < items.size(); slot++) {
            node.inventory.setItem(slot, items.get(slot));
        }
        node.heaterCredit = Math.max(0, Math.min(2519, tag.getInt("heater_credit")));
        double stored = tag.getLong("fe");
        node.energy = Double.isFinite(stored) ? Math.max(0, stored) : 0;
        node.stirlingPendingTenths =
                node.kind == WorkshopKind.STIRLING
                        ? StirlingPhysics.restorePending(tag.getInt("stirling_pending_tenths"))
                        : 0;
        node.heat = Math.max(0, tag.getInt("mhera_heat"));
        node.heatFuelTicks = Math.max(0, tag.getInt("mhera_heat_fuel"));
        node.completedFuel = ItemStack.of(tag.getCompound("mhera_fuel_return"));
        if (node.completedFuel.isEmpty()
                && node.kind == WorkshopKind.SOLID_HEAT
                && node.inventory.getItem(0).is(net.minecraft.world.item.Items.BUCKET))
            node.completedFuel = node.inventory.getItem(0).copy();
        node.solidProducesAsh = tag.getBoolean("mhera_coal_ash");
        node.progress = Math.max(0, tag.getInt("mhera_progress"));
        node.destroyedFluidMb =
                node.kind == WorkshopKind.FLUID_RECYCLER
                        ? FluidRecyclerLogic.clampDestroyedFluidMb(
                                tag.getInt(FluidRecyclerLogic.NBT_DESTROYED_FLUID_MB))
                        : 0;
        node.mode = Math.floorMod(tag.getInt("mhera_mode"), node.kind.modes());
        node.cycles = Math.max(0, tag.getInt("mhera_cycle_count"));
        node.rotorWearTicks = Math.floorMod(Math.max(0, tag.getInt("mhera_rotor_wear_ticks")), 20);
        node.amplifier = Math.max(0, tag.getInt("mhera_amplifier"));
        node.fractionalMatter = Math.max(0, tag.getInt("mhera_fractional_matter"));
        node.cycleDuration = Math.max(0, tag.getInt("mhera_work_duration"));
        node.lastRecipe = tag.getString("mhera_recipe");
        loadTank(tag, "mhera_input_fluid", node.inlet);
        if (node.outlet != node.inlet) {
            loadTank(tag, "mhera_output_fluid", node.outlet);
        }
        loadTank(tag, "mhera_byproduct_fluid", node.byproduct);
        loadTank(tag, "mhera_tertiary_fluid", node.tertiary);
        if (node.kind == WorkshopKind.ELECTROLYZER) {
            if (tag.contains("mhera_face_routing")) {
                node.faceRouting.unpack(tag.getInt("mhera_face_routing"));
            } else {
                node.faceRouting.resetDefaults();
            }
        }
    }

    private static void loadTank(CompoundTag root, String field, WorkshopNode.Tank tank) {
        var saved = root.getCompound(field);
        tank.restore(saved.getString("FluidName"), saved.getInt("Amount"));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (!isRemoved() && cap == ForgeCapabilities.ENERGY) return automation.energy(side).cast();
        if (!isRemoved()) {
            var node = (WorkshopNode) this;
            if (cap == ForgeCapabilities.ITEM_HANDLER && node.exposesMachineAccess())
                return automation
                        .item(side, () -> new ProcessingItemPort(node.inventory, side))
                        .cast();
            if (cap == ForgeCapabilities.FLUID_HANDLER
                    && (node.inlet.capacity > 0 || node.outlet.capacity > 0)) {
                var access = new WorkshopFluidPort(node, side);
                if (access.size() > 0)
                    return automation.fluid(side, () -> new WorkshopPlatform.Port(access)).cast();
            }
        }
        return super.getCapability(cap, side);
    }

    /** Refreshes listeners for item and fluid automation on this device. */
    public void invalidateMachinePorts() {
        automation.invalidate();
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        invalidateMachinePorts();
    }
}
