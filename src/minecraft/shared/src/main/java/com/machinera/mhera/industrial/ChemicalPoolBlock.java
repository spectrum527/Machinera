package com.machinera.mhera.industrial;

import com.machinera.mhera.wrench.WrenchTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Multi-fluid, multi-item Chemical Reaction Pool ({@code mhera:chemical_reaction_pool}) and Heated
 * Chemical Reaction Pool ({@code mhera:heated_chemical_reaction_pool}). Supports dynamic tank/tray
 * expansion upgrades, dual concurrent reaction channels, Magnetizer-driven wireless stirring, and
 * per-face output routing.
 */
public final class ChemicalPoolBlock extends WorkshopBlockBase
        implements EntityBlock, WrenchTarget {
    static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    final boolean heated;

    ChemicalPoolBlock(Properties properties) {
        this(properties, false);
    }

    ChemicalPoolBlock(Properties properties, boolean heated) {
        super(properties);
        this.heated = heated;
        registerDefaultState(
                defaultBlockState().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
    }

    /** Neighboring Machinera EU cables visually connect to the Chemical Reaction Pool. */
    public boolean acceptsPower() {
        return true;
    }

    static Direction direction(BlockState state) {
        return state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ACTIVE, false);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChemicalPoolNode(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        if (!(world instanceof ServerLevel)) {
            return (w, p, s, e) -> com.machinera.mhera.audio.IndustrialSounds.observe(w, p, s);
        }
        return type == ChemicalPoolPlatform.type()
                ? (level, pos, current, entity) ->
                        ((ChemicalPoolNode) entity).tick((ServerLevel) level)
                : null;
    }

    @Override
    boolean interact(
            Level world, BlockPos pos, Player player, InteractionHand hand, Direction side) {
        if (!(world.getBlockEntity(pos) instanceof ChemicalPoolNode node)) {
            return false;
        }
        var held = player.getItemInHand(hand);
        if (!held.isEmpty()
                && !player.isShiftKeyDown()
                && ChemicalPoolPlatform.interactFluid(node, player, hand, side)) {
            return true;
        }
        if (world instanceof ServerLevel) {
            ChemicalPoolPlatform.open(player, node);
        }
        return true;
    }
}
