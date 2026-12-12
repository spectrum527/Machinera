package com.machinera.mhera.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A plot is a pair of crop sticks, a crossing lattice, or a growing crop. */
final class CropBlock extends WorldNative.CropBase {
    static final BooleanProperty CROSSED = BooleanProperty.create("crossed");
    static final net.minecraft.world.level.block.state.properties.IntegerProperty AGE =
            BlockStateProperties.AGE_7;
    private static final VoxelShape STICKS = box(2, 0, 2, 14, 14, 14);
    private final String binding;

    CropBlock(Properties properties, String binding) {
        super(properties);
        this.binding = binding;
        registerDefaultState(defaultBlockState().setValue(CROSSED, false).setValue(AGE, 0));
    }

    boolean carrier() {
        return CropLegacy.CARRIER.equals(binding);
    }

    String legacySpecies() {
        return binding == null || carrier() ? "" : binding;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CROSSED, AGE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CropPlot(pos, state);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        String frame = CropLegacy.FRAME;
        if (level.getBlockState(pos).getBlock() == this
                && level.getBlockEntity(pos) instanceof CropPlot plot) {
            if (!plot.available()) return true;
            frame = plot.frameId();
        }
        return CropFrames.soil(CropData.catalog().frame(frame), level.getBlockState(pos.below()));
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        } else if (level.getBlockEntity(pos) instanceof CropPlot plot) {
            plot.grow(level, random);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return STICKS;
    }
}
