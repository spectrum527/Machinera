package com.machinera.mhera.industrial;

import com.machinera.mhera.logistics.CellItem;
import com.machinera.mhera.logistics.CellPlatform;
import com.machinera.mhera.power.CableConnectable;
import com.machinera.mhera.wrench.WrenchTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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

/** Native power device block with six-way orientation for transformers and energy adapters. */
public final class PowerBlock extends WorkshopBlockBase
        implements EntityBlock, WrenchTarget, CableConnectable {
    static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    final PowerKind kind;

    PowerBlock(Properties props, PowerKind kind) {
        super(props);
        this.kind = kind;
        registerDefaultState(
                defaultBlockState()
                        .setValue(BlockStateProperties.FACING, Direction.NORTH)
                        .setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var side =
                kind.lowTier() > 0
                        ? context.getNearestLookingDirection()
                        : context.getHorizontalDirection();
        return defaultBlockState().setValue(BlockStateProperties.FACING, side.getOpposite());
    }

    /** Whether this power block participates in the electrical cable network. */
    public boolean acceptsPower() {
        return kind.connectsPower();
    }

    @Override
    public boolean connectsCable(BlockState state, Direction side) {
        return acceptsPower();
    }

    @Override
    public void setPlacedBy(
            Level level,
            BlockPos pos,
            BlockState state,
            net.minecraft.world.entity.LivingEntity placer,
            net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (kind.trader()
                && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof PowerNode device
                && device.owner == null) {
            device.owner = player.getUUID();
            device.setChanged();
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return kind == PowerKind.REACTOR_VESSEL || kind == PowerKind.REACTOR_REDSTONE_PORT
                ? null
                : new PowerNode(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (kind.vesselPart() && kind != PowerKind.REACTOR_FLUID_PORT) return null;
        if (!(level instanceof ServerLevel))
            return (w, p, s, e) -> com.machinera.mhera.audio.IndustrialSounds.observe(w, p, s);
        if (!(level instanceof ServerLevel server) || type != PowerPlatform.type()) return null;
        return (world, pos, now, entity) -> ((PowerNode) entity).tick(server);
    }

    @Override
    public float getDestroyProgress(
            BlockState state, Player player, BlockGetter world, BlockPos pos) {
        if (kind.trader()
                && world.getBlockEntity(pos) instanceof PowerNode device
                && device.owner != null
                && !device.owner.equals(player.getUUID())) return 0;
        return super.getDestroyProgress(state, player, world, pos);
    }

    @Override
    public boolean wrenchUsesLoot() {
        return kind.lowTier() > 0;
    }

    @Override
    public boolean wrenchable(BlockState state) {
        return !kind.chargeBlock()
                && kind != PowerKind.REACTOR_VESSEL
                && kind != PowerKind.REACTOR_REDSTONE_PORT;
    }

    @Override
    public boolean wrenchPermits(Level level, BlockPos pos, Player player) {
        return !kind.trader()
                || level.getBlockEntity(pos) instanceof PowerNode device
                        && (device.owner == null || device.owner.equals(player.getUUID()));
    }

    @Override
    boolean interact(
            Level world, BlockPos pos, Player player, InteractionHand hand, Direction side) {
        if (!(world.getBlockEntity(pos) instanceof PowerNode device)) return false;
        if (!(world instanceof ServerLevel server)) return true;
        var stack = player.getItemInHand(hand);
        if (kind.chargeBlock()) {
            if (stack.is(net.minecraft.world.item.Items.FLINT_AND_STEEL)
                    || stack.is(net.minecraft.world.item.Items.FIRE_CHARGE)) {
                if (GameCharges.prime(server, device) && !player.isCreative())
                    ChargeNative.consumeIgniter(player, hand, stack);
            } else if (kind == PowerKind.NUKE) player.openMenu(device);
            return true;
        }
        if (kind == PowerKind.TELEPORTER
                && PowerPlatform.path(stack).equals("frequency_transmitter")) {
            PlayerMachines.link(device, stack, player, server);
            return true;
        }
        if (kind == PowerKind.ENERGY_O_MAT
                && player.isShiftKeyDown()
                && stack.isEmpty()
                && (device.owner == null || device.owner.equals(player.getUUID()))) {
            device.saleSize =
                    switch (device.saleSize) {
                        case 4000 -> 20000;
                        case 20000 -> 40000;
                        default -> 4000;
                    };
            device.setChanged();
            player.sendSystemMessage(
                    net.minecraft.network.chat.Component.translatable(
                            "mhera.trade.offer", device.saleSize));
            return true;
        }
        if ((CellPlatform.isCell(stack)
                        || stack.getItem() instanceof net.minecraft.world.item.BucketItem)
                && CellItem.interactWithBlock(server, pos, side, player, hand)) return true;
        if (kind.lowTier() > 0
                && !com.machinera.mhera.access.MachineAccess.mayConfigure(device, player))
            return true;
        if (kind.lowTier() > 0
                && device.refundFe > 0
                && stack.getCount() == 1
                && com.machinera.mhera.power.EuItems.canDischarge(stack, 1)) {
            long accepted = com.machinera.mhera.power.FeItems.charge(stack, device.refundFe);
            if (accepted > 0) {
                device.refundFe -= accepted;
                device.setChanged();
                player.getInventory().setChanged();
            }
            player.sendSystemMessage(
                    net.minecraft.network.chat.Component.translatable(
                            "mhera.refund.result", accepted, device.refundFe));
            return true;
        }
        if (kind.lowTier() > 0 && player.isShiftKeyDown()) device.cycleTransformerMode();
        else if (kind == PowerKind.REACTOR_CHAMBER) {
            PowerNode core = device.controller(server);
            if (core != null) player.openMenu(core);
        } else if (kind.vesselPart()) {
            if (kind == PowerKind.REACTOR_FLUID_PORT) player.openMenu(device);
            else if (kind == PowerKind.REACTOR_ACCESS_HATCH) {
                var core = ReactorVessel.core(device, server);
                if (core != null) player.openMenu(core);
            }
        } else player.openMenu(device);
        return true;
    }
}
