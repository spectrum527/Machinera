package com.machinera.mhera.world;

import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Persistent text fields and visual-only updates shared by all world device adapters. */
abstract class WorldStateBase extends BlockEntity {
    private String frame = "mhera:crop_stick";
    private String species = "";
    private int stage;

    WorldStateBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    void writeStrings(BiConsumer<String, String> output) {}

    void readStrings(Function<String, String> input) {}

    final String clientFrameId() {
        return frame;
    }

    final String clientSpeciesId() {
        return species;
    }

    final int clientStage() {
        return stage;
    }

    final boolean dynamicPlot() {
        return this instanceof CropPlot plot && plot.usesCarrier();
    }

    // Only a crop change that affects the visible mesh warrants a block entity update.
    final void syncCropVisual() {
        if (!(this instanceof CropPlot plot)
                || !plot.usesCarrier()
                || !(getLevel() instanceof ServerLevel level)) return;
        if (frame.equals(plot.visualFrameId())
                && species.equals(plot.visualSpeciesId())
                && stage == plot.visualStage()) return;
        acceptVisual(plot.visualFrameId(), plot.visualSpeciesId(), plot.visualStage());
        var state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
    }

    final CompoundTag visualTag() {
        var plot = (CropPlot) this;
        var tag = new CompoundTag();
        tag.putString("frame", plot.visualFrameId());
        tag.putString("species", plot.visualSpeciesId());
        tag.putInt("stage", plot.visualStage());
        return tag;
    }

    final void acceptVisual(String frame, String species, int stage) {
        this.frame = frame;
        this.species = species;
        this.stage = Math.max(0, stage);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return dynamicPlot() ? ClientboundBlockEntityDataPacket.create(this) : null;
    }
}
