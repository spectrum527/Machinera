package com.machinera.mhera.world;

import java.util.function.BiConsumer;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
    public void handleUpdateTag(ValueInput input) {
        if (dynamicPlot())
            acceptVisual(
                    input.getStringOr("frame", "mhera:crop_stick"),
                    input.getStringOr("species", ""),
                    input.getIntOr("stage", 0));
        else super.handleUpdateTag(input);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ValueInput input) {
        if (dynamicPlot()) handleUpdateTag(input);
        else super.onDataPacket(connection, input);
    }

    @Override
    protected void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        writeFields(
                (key, value) -> {
                    if (key.equals("fe")) tag.putLong(key, value.longValue());
                    else tag.putDouble(key, value);
                });
        writeStrings(tag::putString);
        var inventory = savedInventory();
        if (inventory == null) return;
        tag.store(
                "contents",
                ItemStack.OPTIONAL_CODEC.listOf(),
                java.util.stream.IntStream.range(0, inventory.getContainerSize())
                        .mapToObj(inventory::getItem)
                        .toList());
    }

    @Override
    protected void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        readFields(key -> key.equals("fe") ? tag.getLongOr(key, 0) : tag.getDoubleOr(key, 0));
        readStrings(key -> tag.getStringOr(key, ""));
        var inventory = savedInventory();
        if (inventory == null) return;
        var stacks =
                tag.read("contents", ItemStack.OPTIONAL_CODEC.listOf())
                        .orElseGet(java.util.List::of);
        for (int i = 0; i < inventory.getContainerSize(); i++)
            inventory.setItem(i, i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (getLevel() instanceof net.minecraft.server.level.ServerLevel server
                && savedInventory() != null) {
            net.minecraft.world.Containers.dropContents(server, pos, savedInventory());
        }
    }
}
