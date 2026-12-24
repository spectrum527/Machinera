package com.machinera.mhera.world;

import java.util.ArrayDeque;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

/** Construction foam tools share one persisted amount across manual and machine filling. */
public final class FoamEquip extends Item {
    static final int SPRAYER_CAPACITY = 8_000;
    static final int PACK_CAPACITY = 80_000;
    private static final int BUCKET = 1_000;
    private static final int COST = 100;
    private final int capacity;

    FoamEquip(Properties settings, int capacity) {
        super(settings);
        this.capacity = capacity;
    }

    private boolean pack() {
        return capacity == PACK_CAPACITY;
    }

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return pack() ? EquipmentSlot.CHEST : super.getEquipmentSlot(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(
                "mhera.world.foam_tool", super.getName(stack), amount(stack), capacity);
    }

    /** Free space in mB on this tool, or zero for a different item. */
    public int room(ItemStack stack) {
        return stack.is(this) ? capacity - amount(stack) : 0;
    }

    /** Adds at most the available space and returns the amount of construction foam accepted. */
    public int fill(ItemStack stack, int offered) {
        int accepted = Math.min(room(stack), Math.max(0, offered));
        if (accepted > 0) add(stack, accepted);
        return accepted;
    }

    private int amount(ItemStack stack) {
        return Math.min(capacity, WorldNative.foam(stack));
    }

    void add(ItemStack stack, int delta) {
        WorldNative.setFoam(stack, Math.min(capacity, Math.max(0, amount(stack) + delta)));
    }

    private boolean refillBucket(
            Player player, InteractionHand hand, ItemStack stack, boolean server) {
        var otherHand =
                hand == InteractionHand.MAIN_HAND
                        ? InteractionHand.OFF_HAND
                        : InteractionHand.MAIN_HAND;
        var other = player.getItemInHand(otherHand);
        if (room(stack) < BUCKET
                || !WorldNative.itemId(other).equals("mhera:construction_foam_bucket"))
            return false;
        if (server) {
            add(stack, BUCKET);
            if (!player.isCreative()) player.setItemInHand(otherHand, new ItemStack(Items.BUCKET));
        }
        return true;
    }

    // Both hand-use events must check the liquid before the block behind it.
    static boolean interact(
            Level level,
            Player player,
            InteractionHand hand,
            String itemId,
            BlockPos clicked,
            Direction face) {
        var stack = player.getItemInHand(hand);
        var tool = stack.getItem() instanceof FoamEquip equip ? equip : null;
        if (tool == null && !itemId.equals("mhera:cf_powder")) return false;
        if (tool != null && tool.refillBucket(player, hand, stack, level instanceof ServerLevel))
            return true;

        var source = tool == null ? Blocks.WATER : WorldNative.block("mhera:construction_foam");
        if (clicked != null && level.getBlockState(clicked).is(source)) {
            return useSource(level, player, stack, tool, clicked, face);
        }
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() == HitResult.Type.BLOCK
                && level.getBlockState(hit.getBlockPos()).is(source)) {
            return useSource(level, player, stack, tool, hit.getBlockPos(), hit.getDirection());
        }
        if (tool == null) return false;
        if (clicked != null) {
            if (player.isShiftKeyDown()
                    && tool.room(stack) > 0
                    && WorldFluidAccess.refillFoam(level, clicked, face, stack, tool)) return true;
            return tool.spray(level, clicked, face, player, stack);
        }
        if (tool.pack()) {
            if (player.isShiftKeyDown() || !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty())
                return false;
            if (level instanceof ServerLevel) {
                player.setItemSlot(EquipmentSlot.CHEST, stack.copy());
                if (!player.isCreative()) stack.shrink(1);
            }
            return true;
        }
        if (hit.getType() != HitResult.Type.MISS) return false;
        var point = player.getEyePosition().add(player.getLookAngle().scale(3));
        var start = new BlockPos(Mth.floor(point.x), Mth.floor(point.y), Mth.floor(point.z));
        return level.hasChunkAt(start)
                && level.isEmptyBlock(start)
                && tool.spray(level, start, hit.getDirection(), player, stack);
    }

    private static boolean useSource(
            Level level,
            Player player,
            ItemStack stack,
            FoamEquip tool,
            BlockPos pos,
            Direction face) {
        // A source is indivisible. A nearly full tool must not consume it or spray through it.
        if (!level.hasChunkAt(pos)
                || !level.getFluidState(pos).isSource()
                || !player.mayBuild()
                || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, face, stack)
                || (tool != null && tool.room(stack) < BUCKET)) return true;
        if (level instanceof ServerLevel server) {
            if (tool == null) {
                var foam = WorldNative.block("mhera:construction_foam");
                if (server.setBlockAndUpdate(pos, foam.defaultBlockState()) && !player.isCreative())
                    stack.shrink(1);
            } else if (server.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())) {
                tool.add(stack, BUCKET);
            }
        }
        return true;
    }

    private boolean spray(
            Level level, BlockPos clicked, Direction side, Player player, ItemStack stack) {
        if (pack()) return false;
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        FoamEquip supply = chest.getItem() instanceof FoamEquip item && item.pack() ? item : null;
        int budget = amount(stack) + (supply == null ? 0 : supply.amount(chest));
        BlockState hit = level.getBlockState(clicked);
        boolean onScaffold = hit.getBlock() instanceof WorldBlocks.Scaffold;
        boolean onCable = cableFoam(hit) != null;
        BlockPos first = onScaffold || onCable || hit.isAir() ? clicked : clicked.relative(side);
        if (budget < COST && !player.isCreative()
                || !mayFoam(level, first, player, onScaffold, onCable)) return false;
        if (!(level instanceof ServerLevel server)) return true;
        int maxBlocks = player.isShiftKeyDown() ? 1 : 10;
        if (!player.isCreative()) maxBlocks = Math.min(maxBlocks, budget / COST);
        var queue = new ArrayDeque<BlockPos>();
        var visited = new HashSet<BlockPos>();
        queue.add(first);
        visited.add(first);
        int placed = 0;
        while (!queue.isEmpty() && placed < maxBlocks) {
            var pos = queue.removeFirst();
            if (!mayFoam(level, pos, player, onScaffold, onCable)) continue;
            var old = level.getBlockState(pos);
            var frame = old.getBlock() instanceof WorldBlocks.Scaffold scaffold ? scaffold : null;
            BlockState result =
                    onCable
                            ? cableFoam(old)
                            : WorldNative.block("mhera:foam")
                                    .defaultBlockState()
                                    .setValue(WorldBlocks.WetFoam.SCAFFOLDED, frame != null)
                                    .setValue(
                                            WorldBlocks.WetFoam.REINFORCED,
                                            frame != null && frame.castsStone());
            int closed = onCable ? com.machinera.mhera.power.CableSides.mask(server, pos) : 0;
            if (result == null || !server.setBlockAndUpdate(pos, result)) continue;
            if (frame != null && !player.isCreative()) frame.returnFrame(server, pos);
            if (closed != 0) com.machinera.mhera.power.CableSides.restore(server, pos, closed);
            placed++;
            for (Direction direction : Direction.values()) {
                if (!onScaffold && !onCable && direction.getAxis() == side.getAxis()) continue;
                BlockPos neighbor = pos.relative(direction);
                if (first.distManhattan(neighbor) <= 6 && visited.add(neighbor))
                    queue.addLast(neighbor);
            }
        }
        if (!player.isCreative() && placed > 0) {
            int required = placed * COST;
            int fromStack = Math.min(amount(stack), required);
            add(stack, -fromStack);
            if (supply != null) supply.add(chest, fromStack - required);
        }
        return placed > 0;
    }

    private static boolean mayFoam(
            Level level, BlockPos pos, Player player, boolean onScaffold, boolean onCable) {
        if (!level.isInWorldBounds(pos)
                || !level.hasChunkAt(pos)
                || !player.mayBuild()
                || !level.mayInteract(player, pos)) return false;
        var state = level.getBlockState(pos);
        if (onCable) return cableFoam(state) != null;
        if (onScaffold) return state.getBlock() instanceof WorldBlocks.Scaffold;
        return state.isAir();
    }

    private static BlockState cableFoam(BlockState state) {
        String old = WorldNative.blockId(state.getBlock());
        if (!old.startsWith("mhera:") || !old.endsWith("_cable") || old.endsWith("_foam_cable"))
            return null;
        var foam =
                WorldNative.block(
                        old.substring(0, old.length() - "_cable".length()) + "_foam_cable");
        if (foam == null || foam.defaultBlockState().isAir()) return null;
        return WorldNative.copySharedState(state, foam.defaultBlockState());
    }
}
