package com.machinera.mhera.logistics;

import com.machinera.mhera.content.TransportSpec.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

/** Transport persistence using the 1.21.1 native registry-aware NBT API. */
abstract class TransportSaveBase extends BlockEntity {
    TransportSaveBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        var node = (TransportNode) this;
        tag.putInt("nozzle_extraction", node.extractionNozzles);
        tag.putInt("nozzle_injection", node.injectionNozzles);
        if (node.spec.kind() == Kind.ITEM_PIPE && !node.cargo.isEmpty()) {
            tag.put("cargo", node.cargo.saveOptional(registries));
            tag.putByte("cargo_from", encodeDirection(node.cargoFrom));
            tag.putByte("cargo_to", encodeDirection(node.cargoTo));
            tag.putInt("cargo_seq", node.cargoSeq);
            tag.putBoolean("cargo_stalled", node.cargoStalled);
        } else if (node.visualFluid() != null) {
            tag.put(
                    "fluid",
                    node.visualFluid().stack(Math.max(1, node.amount)).saveOptional(registries));
            if (node.spec.kind() == Kind.FLUID_PIPE) {
                tag.putShort("flow_mask", (short) node.fluidFlowMask);
            }
        }
        if (node.liquid == null && node.visualFluid() != null) tag.putBoolean("flow_only", true);
        PipeData.write(
                node,
                true,
                tag::putInt,
                (key, item) -> tag.put(key, item.saveOptional(registries)));
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        var node = (TransportNode) this;
        var syncedCargo =
                tag.contains("cargo")
                        ? ItemStack.parseOptional(registries, tag.getCompound("cargo"))
                        : ItemStack.EMPTY;
        var syncedFluid =
                tag.contains("fluid")
                        ? FluidStack.parseOptional(registries, tag.getCompound("fluid"))
                        : FluidStack.EMPTY;
        int flowMask =
                tag.contains("flow_mask")
                        ? tag.getShort("flow_mask") & PipeVisuals.FLOW_MASK_ALL
                        : 0;
        node.applyClientSync(
                tag.getInt("nozzle_extraction"),
                tag.getInt("nozzle_injection"),
                syncedCargo,
                decodeDirection(tag.contains("cargo_from") ? tag.getByte("cargo_from") : -1),
                decodeDirection(tag.contains("cargo_to") ? tag.getByte("cargo_to") : -1),
                tag.getInt("cargo_seq"),
                tag.getBoolean("cargo_stalled"),
                syncedFluid.isEmpty() ? null : new FluidKey(syncedFluid),
                syncedFluid.getAmount(),
                flowMask);
        if (tag.getBoolean("flow_only")) {
            node.lastTrackedFluid = node.liquid;
            node.liquid = null;
            node.amount = 0;
        }
        PipeData.read(
                node,
                true,
                tag::getInt,
                key -> ItemStack.parseOptional(registries, tag.getCompound(key)));
    }

    private static byte encodeDirection(Direction direction) {
        return direction == null ? (byte) -1 : (byte) direction.ordinal();
    }

    private static Direction decodeDirection(int ordinal) {
        var values = TransportNode.SIDES;
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }

    @Override
    public void onDataPacket(
            Connection connection,
            ClientboundBlockEntityDataPacket packet,
            HolderLookup.Provider registries) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag(), registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var node = (TransportNode) this;
        for (int i = 0; i < node.upgrades.getContainerSize(); i++)
            tag.put("upgrade_" + i, node.upgrades.getItem(i).saveOptional(registries));
        tag.put("cargo", node.cargo.saveOptional(registries));
        tag.put("fluid", TransportPlatform.fluid(node).saveOptional(registries));
        tag.putInt("closed", node.closed);
        tag.putInt("lv", node.lv);
        tag.putInt("mv", node.mv);
        if (node.hasNozzles()) {
            tag.putInt("nozzle_extraction", node.extractionNozzles);
            tag.putInt("nozzle_injection", node.injectionNozzles);
        }
        if (node.spec.kind() == Kind.ITEM_PIPE && node.externalIntakeFace != null) {
            tag.putByte("external_intake", encodeDirection(node.externalIntakeFace));
        }
        PipeData.write(
                node,
                false,
                tag::putInt,
                (key, item) -> tag.put(key, item.saveOptional(registries)));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var tank = (TransportNode) this;
        for (int i = 0; i < tank.upgrades.getContainerSize(); i++)
            tank.upgrades.setItem(
                    i, ItemStack.parseOptional(registries, tag.getCompound("upgrade_" + i)));
        TransportPlatform.restore(
                (TransportNode) this,
                ItemStack.parseOptional(registries, tag.getCompound("cargo")),
                FluidStack.parseOptional(registries, tag.getCompound("fluid")),
                tag.getInt("closed"),
                tag.getInt("lv"),
                tag.getInt("mv"));
        tank.restoreNozzles(tag.getInt("nozzle_extraction"), tag.getInt("nozzle_injection"));
        tank.externalIntakeFace =
                tank.spec.kind() == Kind.ITEM_PIPE && tag.contains("external_intake")
                        ? decodeDirection(tag.getByte("external_intake"))
                        : null;
        PipeData.read(
                tank,
                false,
                tag::getInt,
                key -> ItemStack.parseOptional(registries, tag.getCompound(key)));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        var node = (TransportNode) this;
        if (node.spec.kind() == Kind.TANK && node.liquid != null && node.amount > 0) {
            int stored = Math.min(node.spec.capacity(), node.amount);
            if (stored > 0) {
                builder.set(
                        TransportPlatform.TANK_FLUID.get(),
                        SimpleFluidContent.copyOf(node.liquid.stack(stored)));
            }
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        var node = (TransportNode) this;
        if (node.spec.kind() != Kind.TANK) return;
        var stored = input.get(TransportPlatform.TANK_FLUID.get());
        if (stored != null && !stored.isEmpty()) {
            var fluid = stored.copy();
            node.liquid = new FluidKey(fluid);
            node.amount = Math.min(node.spec.capacity(), fluid.getAmount());
        }
    }
}
