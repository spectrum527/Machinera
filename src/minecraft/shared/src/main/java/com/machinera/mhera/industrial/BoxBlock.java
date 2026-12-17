package com.machinera.mhera.industrial;

import com.machinera.mhera.wrench.WrenchTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Placed Machinera storage box, personal safe or player crafting bench. */
public class BoxBlock extends WorkshopBlockBase implements EntityBlock, WrenchTarget {
    final BoxKind kind;

    static BoxBlock create(Properties properties, BoxKind kind) {
        return kind == BoxKind.PERSONAL_CHEST
                ? new Safe(properties)
                : new BoxBlock(properties, kind);
    }

    private BoxBlock(Properties properties, BoxKind kind) {
        super(properties);
        this.kind = kind;
    }

    private static final class Safe extends BoxBlock {
        Safe(Properties properties) {
            super(properties, BoxKind.PERSONAL_CHEST);
            registerDefaultState(
                    defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(
                StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.HORIZONTAL_FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState()
                    .setValue(
                            BlockStateProperties.HORIZONTAL_FACING,
                            context.getHorizontalDirection().getOpposite());
        }

        @Override
        public boolean wrenchSide(BlockState state, Direction side) {
            // Keep the existing dismantle control without adding wrench rotation.
            return false;
        }
    }

    @Override
    public void setPlacedBy(
            Level level,
            BlockPos pos,
            BlockState state,
            net.minecraft.world.entity.LivingEntity placer,
            net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (kind == BoxKind.PERSONAL_CHEST
                && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof BoxNode node
                && node.owner == null) {
            node.owner = player.getUUID();
            node.setChanged();
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoxNode(pos, state);
    }

    @Override
    boolean interact(
            Level world, BlockPos pos, Player player, InteractionHand hand, Direction face) {
        if (world.getBlockEntity(pos) instanceof BoxNode box && player instanceof ServerPlayer)
            box.open(player, 0);
        return true;
    }

    @Override
    public boolean wrenchable(BlockState state) {
        return kind.portable();
    }

    @Override
    public boolean wrenchPermits(Level level, BlockPos pos, Player player) {
        return level.getBlockEntity(pos) instanceof BoxNode node && node.permits(player);
    }

    @Override
    public boolean wrenchRemove(
            ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return player.gameMode.destroyBlock(pos);
    }

    @Override
    public float getDestroyProgress(
            BlockState state, Player player, BlockGetter world, BlockPos pos) {
        if (kind == BoxKind.PERSONAL_CHEST
                && world.getBlockEntity(pos) instanceof BoxNode node
                && !node.permits(player)) return 0;
        return super.getDestroyProgress(state, player, world, pos);
    }
}
