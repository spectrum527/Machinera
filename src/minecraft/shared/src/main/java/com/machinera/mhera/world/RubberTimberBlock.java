package com.machinera.mhera.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** A rubber log or all-bark wood block with at most one regenerating resin hole. */
public final class RubberTimberBlock extends RotatedPillarBlock {
    private static final EnumProperty<Hole> RESIN_HOLE =
            EnumProperty.create("resin_hole", Hole.class);

    /** Starts with intact bark, including wood placed from an item or loaded without a hole. */
    public RubberTimberBlock(Properties properties) {
        super(properties.randomTicks());
        registerDefaultState(defaultBlockState().setValue(RESIN_HOLE, Hole.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RESIN_HOLE);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        var hole = state.getValue(RESIN_HOLE);
        var rotated = super.rotate(state, rotation);
        return hole == Hole.NONE
                ? rotated
                : rotated.setValue(RESIN_HOLE, Hole.at(rotation.rotate(hole.side), hole.wet));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        var hole = state.getValue(RESIN_HOLE);
        return hole == Hole.NONE
                ? state
                : state.setValue(RESIN_HOLE, Hole.at(mirror.mirror(hole.side), hole.wet));
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        var hole = state.getValue(RESIN_HOLE);
        return hole != Hole.NONE && !hole.wet;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isRandomlyTicking(state) && random.nextInt(8) == 0) {
            var side = state.getValue(RESIN_HOLE).side;
            level.setBlockAndUpdate(pos, state.setValue(RESIN_HOLE, Hole.at(side, true)));
        }
    }

    /**
     * Returns the drained state for either kind of treetap, or null if this face cannot be tapped.
     */
    public static BlockState tapped(BlockState state, Direction face) {
        if (!(state.getBlock() instanceof RubberTimberBlock)) return null;
        var hole = state.getValue(RESIN_HOLE);
        return hole.wet && hole.side == face
                ? state.setValue(RESIN_HOLE, Hole.at(face, false))
                : null;
    }

    static final class BarkBlade extends Item {
        BarkBlade(Properties properties) {
            super(properties.durability(4));
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            var level = context.getLevel();
            var pos = context.getClickedPos();
            var state = level.getBlockState(pos);
            var face = context.getClickedFace();
            if (!(state.getBlock() instanceof RubberTimberBlock)
                    || state.getValue(RESIN_HOLE) != Hole.NONE
                    || !face.getAxis().isHorizontal()) {
                return InteractionResult.PASS;
            }
            var player = context.getPlayer();
            if (player == null || !player.mayBuild() || !level.mayInteract(player, pos)) {
                return InteractionResult.FAIL;
            }
            if (level instanceof ServerLevel server) {
                if (!server.setBlockAndUpdate(
                        pos, state.setValue(RESIN_HOLE, Hole.at(face, true)))) {
                    return InteractionResult.FAIL;
                }
                if (!player.isCreative()) {
                    WorldNative.damage(context.getItemInHand(), 1, player, context.getHand());
                }
                server.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private enum Hole implements StringRepresentable {
        NONE(null, false),
        WET_NORTH(Direction.NORTH, true),
        WET_EAST(Direction.EAST, true),
        WET_SOUTH(Direction.SOUTH, true),
        WET_WEST(Direction.WEST, true),
        DRY_NORTH(Direction.NORTH, false),
        DRY_EAST(Direction.EAST, false),
        DRY_SOUTH(Direction.SOUTH, false),
        DRY_WEST(Direction.WEST, false);

        final Direction side;
        final boolean wet;

        Hole(Direction side, boolean wet) {
            this.side = side;
            this.wet = wet;
        }

        static Hole at(Direction side, boolean wet) {
            for (var hole : values()) {
                if (hole.side == side && hole.wet == wet) return hole;
            }
            return NONE;
        }

        @Override
        public String getSerializedName() {
            return side == null ? "none" : (wet ? "wet_" : "dry_") + side.getName();
        }
    }
}
