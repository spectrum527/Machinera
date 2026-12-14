package com.machinera.mhera.world;

import java.util.function.BiConsumer;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Maps persistent world-device state to the native save API. */
abstract class WorldSaveBase extends WorldStateBase {
    WorldSaveBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    abstract void writeFields(BiConsumer<String, Double> state);

    abstract void readFields(ToDoubleFunction<String> state);

    SimpleContainer savedInventory() {
        return null;
    }

    static void number(BiConsumer<String, Double> output, String name, double value) {
        output.accept(name, value);
    }

    static int integer(ToDoubleFunction<String> input, String name) {
        return Math.max(0, (int) input.applyAsDouble(name));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return dynamicPlot() ? visualTag() : super.getUpdateTag(registries);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        if (dynamicPlot())
            acceptVisual(tag.getString("frame"), tag.getString("species"), tag.getInt("stage"));
        else super.handleUpdateTag(tag, registries);
    }

    @Override
    public void onDataPacket(
            net.minecraft.network.Connection connection,
            ClientboundBlockEntityDataPacket packet,
            HolderLookup.Provider registries) {
        if (dynamicPlot()) {
            var tag = packet.getTag();
            if (tag != null) handleUpdateTag(tag, registries);
        } else super.onDataPacket(connection, packet, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeFields(
                (key, value) -> {
                    if (key.equals("fe")) tag.putLong(key, value.longValue());
                    else tag.putDouble(key, value);
                });
        writeStrings(tag::putString);
        var inventory = savedInventory();
        if (inventory == null) return;
        var stacks = NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < stacks.size(); i++) stacks.set(i, inventory.getItem(i));
        ContainerHelper.saveAllItems(tag, stacks, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readFields(tag::getDouble);
        readStrings(tag::getString);
        var inventory = savedInventory();
        if (inventory == null) return;
        var stacks = NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, stacks, registries);
        for (int i = 0; i < stacks.size(); i++) inventory.setItem(i, stacks.get(i));
    }
}
