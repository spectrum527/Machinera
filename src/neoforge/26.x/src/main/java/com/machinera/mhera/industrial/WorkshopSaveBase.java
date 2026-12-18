package com.machinera.mhera.industrial;

import com.machinera.mhera.content.ElectrolyzerFaceRouting;
import com.machinera.mhera.content.FluidRecyclerLogic;
import com.machinera.mhera.content.StirlingPhysics;
import com.machinera.mhera.industrial.WorkshopPlans.Liquid;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;

abstract class WorkshopSaveBase extends BlockEntity {
    record Tanks(Liquid inlet, Liquid outlet, Liquid byproduct, Liquid tertiary) {}

    final SnapshotJournal<Tanks> fluidJournal =
            new SnapshotJournal<>() {
                @Override
                protected Tanks createSnapshot() {
                    var node = (WorkshopNode) WorkshopSaveBase.this;
                    return new Tanks(
                            new Liquid(node.inlet.id, node.inlet.amount),
                            new Liquid(node.outlet.id, node.outlet.amount),
                            new Liquid(node.byproduct.id, node.byproduct.amount),
                            new Liquid(node.tertiary.id, node.tertiary.amount));
                }

                @Override
                protected void revertToSnapshot(Tanks snapshot) {
                    var node = (WorkshopNode) WorkshopSaveBase.this;
                    node.inlet.restore(snapshot.inlet.id(), snapshot.inlet.amount());
                    node.outlet.restore(snapshot.outlet.id(), snapshot.outlet.amount());
                    node.byproduct.restore(snapshot.byproduct.id(), snapshot.byproduct.amount());
                    node.tertiary.restore(snapshot.tertiary.id(), snapshot.tertiary.amount());
                }
            };

    WorkshopSaveBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ((WorkshopNode) this).kind.hasWorldRotor()
                ? ClientboundBlockEntityDataPacket.create(this)
                : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var node = (WorkshopNode) this;
        if (!node.kind.hasWorldRotor()) return super.getUpdateTag(registries);
        var tag = new CompoundTag();
        tag.putInt("rotor", node.visualRotorType());
        tag.putString("rotorItem", node.visualRotorItemId());
        tag.putInt("speed", node.visualRotorSpeed());
        return tag;
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        var node = (WorkshopNode) this;
        if (node.kind.hasWorldRotor())
            node.acceptRotorVisual(
                    input.getStringOr("rotorItem", ""),
                    input.getIntOr("rotor", 0),
                    input.getIntOr("speed", 0));
        else super.handleUpdateTag(input);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ValueInput input) {
        var node = (WorkshopNode) this;
        if (node.kind.hasWorldRotor())
            node.acceptRotorVisual(
                    input.getStringOr("rotorItem", ""),
                    input.getIntOr("rotor", 0),
                    input.getIntOr("speed", 0));
        else super.onDataPacket(connection, input);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        var node = (WorkshopNode) this;
        var inventory = new ArrayList<ItemStack>(WorkshopInventory.SIZE);
        for (int index = 0; index < WorkshopInventory.SIZE; index++) {
            inventory.add(node.inventory.getItem(index));
        }
        output.store("items", ItemStack.OPTIONAL_CODEC.listOf(), inventory);
        output.putLong("fe", (long) node.energy);
        output.putInt("heater_credit", node.heaterCredit);
        if (node.kind == WorkshopKind.STIRLING && node.stirlingPendingTenths > 0)
            output.putInt("stirling_pending_tenths", node.stirlingPendingTenths);
        output.putInt("mhera_heat", node.heat);
        output.putInt("mhera_heat_fuel", node.heatFuelTicks);
        if (node.inventory.isFuelProduct(node.inventory.getItem(0)))
            output.store("mhera_fuel_return", ItemStack.OPTIONAL_CODEC, node.completedFuel);
        output.putBoolean("mhera_coal_ash", node.solidProducesAsh);
        output.putInt("mhera_progress", node.progress);
        if (node.kind == WorkshopKind.FLUID_RECYCLER && node.destroyedFluidMb > 0) {
            output.putInt(FluidRecyclerLogic.NBT_DESTROYED_FLUID_MB, node.destroyedFluidMb);
        }
        output.putInt("mhera_work_duration", node.cycleDuration);
        output.putInt("mhera_mode", node.mode);
        output.putInt("mhera_cycle_count", node.cycles);
        output.putInt("mhera_rotor_wear_ticks", node.rotorWearTicks);
        output.putInt("mhera_fractional_matter", node.fractionalMatter);
        output.putInt("mhera_amplifier", node.amplifier);
        output.putString("mhera_recipe", node.lastRecipe);
        output.putString("mhera_input_fluid", node.inlet.id);
        output.putInt("mhera_input_amount", node.inlet.amount);
        if (node.outlet != node.inlet) {
            output.putString("mhera_output_fluid", node.outlet.id);
            output.putInt("mhera_output_amount", node.outlet.amount);
        }
        output.putString("mhera_byproduct_fluid", node.byproduct.id);
        output.putInt("mhera_byproduct_amount", node.byproduct.amount);
        output.putString("mhera_tertiary_fluid", node.tertiary.id);
        output.putInt("mhera_tertiary_amount", node.tertiary.amount);
        if (node.kind == WorkshopKind.ELECTROLYZER && !node.faceRouting.isDefault()) {
            output.putInt("mhera_face_routing", node.faceRouting.pack());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        var node = (WorkshopNode) this;
        var inventory = input.read("items", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (int index = 0; index < WorkshopInventory.SIZE; index++) {
            node.inventory.setItem(
                    index, index < inventory.size() ? inventory.get(index) : ItemStack.EMPTY);
        }
        node.heaterCredit = Math.max(0, Math.min(2519, input.getIntOr("heater_credit", 0)));
        double stored = input.getLongOr("fe", 0);
        node.energy = Double.isFinite(stored) ? Math.max(0, stored) : 0;
        node.stirlingPendingTenths =
                node.kind == WorkshopKind.STIRLING
                        ? StirlingPhysics.restorePending(
                                input.getIntOr("stirling_pending_tenths", 0))
                        : 0;
        node.heat = Math.max(0, input.getIntOr("mhera_heat", 0));
        node.heatFuelTicks = Math.max(0, input.getIntOr("mhera_heat_fuel", 0));
        node.completedFuel =
                input.read("mhera_fuel_return", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        if (node.completedFuel.isEmpty()
                && node.kind == WorkshopKind.SOLID_HEAT
                && node.inventory.getItem(0).is(net.minecraft.world.item.Items.BUCKET))
            node.completedFuel = node.inventory.getItem(0).copy();
        node.solidProducesAsh = input.getBooleanOr("mhera_coal_ash", false);
        node.progress = Math.max(0, input.getIntOr("mhera_progress", 0));
        node.destroyedFluidMb =
                node.kind == WorkshopKind.FLUID_RECYCLER
                        ? FluidRecyclerLogic.clampDestroyedFluidMb(
                                input.getIntOr(FluidRecyclerLogic.NBT_DESTROYED_FLUID_MB, 0))
                        : 0;
        node.mode = Math.floorMod(input.getIntOr("mhera_mode", 0), node.kind.modes());
        node.cycles = Math.max(0, input.getIntOr("mhera_cycle_count", 0));
        node.rotorWearTicks =
                Math.floorMod(Math.max(0, input.getIntOr("mhera_rotor_wear_ticks", 0)), 20);
        node.amplifier = Math.max(0, input.getIntOr("mhera_amplifier", 0));
        node.fractionalMatter = Math.max(0, input.getIntOr("mhera_fractional_matter", 0));
        node.cycleDuration = Math.max(0, input.getIntOr("mhera_work_duration", 0));
        node.lastRecipe = input.getStringOr("mhera_recipe", "");
        node.inlet.restore(
                input.getStringOr("mhera_input_fluid", ""),
                input.getIntOr("mhera_input_amount", 0));
        if (node.outlet != node.inlet) {
            node.outlet.restore(
                    input.getStringOr("mhera_output_fluid", ""),
                    input.getIntOr("mhera_output_amount", 0));
        }
        node.byproduct.restore(
                input.getStringOr("mhera_byproduct_fluid", ""),
                input.getIntOr("mhera_byproduct_amount", 0));
        node.tertiary.restore(
                input.getStringOr("mhera_tertiary_fluid", ""),
                input.getIntOr("mhera_tertiary_amount", 0));
        if (node.kind == WorkshopKind.ELECTROLYZER) {
            node.faceRouting.unpack(
                    input.getIntOr("mhera_face_routing", ElectrolyzerFaceRouting.DEFAULT_PACKED));
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (getLevel() instanceof ServerLevel level) {
            Containers.dropContents(level, pos, ((WorkshopNode) this).inventory);
        }
    }
}
