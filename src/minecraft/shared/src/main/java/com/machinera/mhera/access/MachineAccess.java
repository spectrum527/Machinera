package com.machinera.mhera.access;

import com.machinera.mhera.logistics.TransportNode;
import com.machinera.mhera.wrench.WrenchTarget;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Three independent machine-relative face masks. */
public final class MachineAccess {
    static final String SAVE_KEY = "mhera_machine_sides";

    /** Independent permissions in persistent key order. */
    public enum Channel {
        ITEM("mhera_item_sides"),
        FLUID("mhera_fluid_sides"),
        ENERGY("mhera_fe_sides");
        final String key;

        Channel(String key) {
            this.key = key;
        }
    }

    private static final int SIDE_COUNT = 6;

    /** Protocol and save values in stable order. Zero makes existing worlds fully accessible. */
    public enum Mode {
        FULL(true, true),
        BLOCKED(false, false),
        OUTPUT(false, true),
        INPUT(true, false);
        private final boolean input;
        private final boolean output;

        Mode(boolean input, boolean output) {
            this.input = input;
            this.output = output;
        }
    }

    private static final Mode[] MODES = Mode.values();

    private MachineAccess() {}

    /** Reads the compact six-face configuration used by native menu data slots. */
    public static int packed(BlockEntity node) {
        return packed(node, Channel.ITEM);
    }

    /** Six two-bit permissions on the selected channel. Old masks cover items and fluids only. */
    public static int packed(BlockEntity node, Channel channel) {
        if (!(node instanceof MachineAccessTarget target) || !target.exposesMachineAccess())
            return 0;
        return AccessHost.read(
                        node,
                        channel != Channel.ENERGY && !node.getPersistentData().contains(channel.key)
                                ? SAVE_KEY
                                : channel.key)
                & 0xfff;
    }

    /** Front of a placed machine, using north for blocks without a facing. */
    public static Direction front(BlockEntity node) {
        if (node == null) return Direction.NORTH;
        var state = node.getBlockState();
        if (state.hasProperty(BlockStateProperties.FACING))
            return state.getValue(BlockStateProperties.FACING);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return Direction.NORTH;
    }

    /**
     * Resolves Up, Down, Left, Right, Front, Back as viewed from in front of the machine. Vertical
     * machines retain west as their right (east as their left).
     */
    public static Direction worldSide(Direction front, int localFace) {
        Direction up =
                switch (front) {
                    case UP -> Direction.SOUTH;
                    case DOWN -> Direction.NORTH;
                    default -> Direction.UP;
                };
        Direction right =
                front.getAxis().isVertical() ? Direction.WEST : front.getCounterClockWise();
        return switch (localFace) {
            case 0 -> up;
            case 1 -> up.getOpposite();
            case 2 -> right.getOpposite();
            case 3 -> right;
            case 4 -> front;
            case 5 -> front.getOpposite();
            default -> throw new IllegalArgumentException("Unknown local face " + localFace);
        };
    }

    /** Checks build, distance, ownership and identity at the current block position. */
    public static boolean mayConfigure(BlockEntity node, Player player) {
        if (!(node instanceof MachineAccessTarget targetMachine)
                || !targetMachine.exposesMachineAccess()
                || node.isRemoved()
                || player == null
                || player.isSpectator()
                || !player.mayBuild()
                || !(node.getLevel() instanceof ServerLevel level)
                || AccessHost.playerLevel(player) != level) return false;
        var pos = node.getBlockPos();
        if (!level.hasChunkAt(pos)
                || level.getBlockEntity(pos) != node
                || !level.mayInteract(player, pos)
                || player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 64)
            return false;
        return !(node.getBlockState().getBlock() instanceof WrenchTarget target)
                || target.wrenchPermits(level, pos, player);
    }

    /**
     * Assigns one face without replacing other viewers' changes. Requires an authorized server
     * caller.
     */
    public static boolean set(BlockEntity node, int localFace, int mode) {
        if (!set(node, Channel.ITEM, localFace, mode)) return false;
        return set(node, Channel.FLUID, localFace, mode);
    }

    /** Assign a single face on exactly one channel after server authorization. */
    public static boolean set(BlockEntity node, Channel channel, int localFace, int mode) {
        if (!(node instanceof MachineAccessTarget target)
                || !target.exposesMachineAccess()
                || node.isRemoved()
                || !(node.getLevel() instanceof ServerLevel level)
                || !level.hasChunkAt(node.getBlockPos())
                || level.getBlockEntity(node.getBlockPos()) != node
                || localFace < 0
                || localFace >= SIDE_COUNT
                || mode < 0
                || mode >= MODES.length) return false;
        int shift = 2 * localFace;
        int previous = packed(node, channel);
        int next = (previous & ~(3 << shift)) | (mode << shift);
        if (next != previous) {
            var tag = node.getPersistentData();
            tag.putInt(channel.key, next);
            node.setChanged();
            refresh(node);
        }
        return true;
    }

    /**
     * Refreshes cached resource views and physical pipe arms at a changed machine and its ports.
     */
    public static void refresh(BlockEntity node) {
        if (node instanceof MachineAccessTarget target
                && target.exposesMachineAccess()
                && node.getLevel() instanceof ServerLevel level
                && !node.isRemoved()) {
            if (node instanceof com.machinera.mhera.power.WorldPowerPort)
                com.machinera.mhera.power.FeNetwork.of(level).invalidate();
            AccessHost.refresh(level, node);
            target.visitAccessPorts(level, port -> AccessHost.refresh(level, port));
        }
    }

    private static int rights(Mode mode) {
        return (mode.input ? 1 : 0) | (mode.output ? 2 : 0);
    }

    private static int sideRights(BlockEntity node, Direction world, Channel channel) {
        int bits = packed(node, channel);
        if (bits == 0) return 3;
        if (world == null) {
            // An unsided automation query cannot bypass restrictions on a physical side.
            int common = 3;
            for (int face = 0; face < SIDE_COUNT; face++) {
                common &= rights(MODES[(bits >>> (2 * face)) & 3]);
            }
            return common;
        }
        var facing = front(node);
        for (int face = 0; face < SIDE_COUNT; face++) {
            if (worldSide(facing, face) == world) return rights(MODES[(bits >>> (2 * face)) & 3]);
        }
        throw new IllegalStateException("Unmapped world face " + world);
    }

    private static int allowed(BlockEntity node, Direction face, Channel channel) {
        if (!(node instanceof MachineAccessTarget target) || !target.exposesMachineAccess())
            return 3;
        if (node.isRemoved()) return 0;
        int local = sideRights(node, face, channel);
        return local == 0 ? 0 : local & sideRights(target.accessController(), face, channel);
    }

    /** Tests one channel without enabling a disabled native direction. */
    public static boolean permits(
            BlockEntity machine, Direction side, Channel channel, boolean input) {
        return !(channel == Channel.ENERGY && side == null)
                && (allowed(machine, side, channel) & (input ? 1 : 2)) != 0;
    }

    /** Physical connection check for one resource. */
    public static boolean connects(BlockEntity machine, Direction side, Channel channel) {
        return allowed(machine, side, channel) != 0;
    }

    /** Resolves a clicked face and cycles full, input, output, blocked. */
    public static boolean cycle(BlockEntity node, Player player, Direction side, Channel channel) {
        if (!mayConfigure(node, player) || side == null) return false;
        for (int i = 0; i < SIDE_COUNT; i++)
            if (worldSide(front(node), i) == side) {
                return set(node, channel, i, ((packed(node, channel) >>> (2 * i)) - 1) & 3);
            }
        return false;
    }

    /** Whether an automation handler may put a resource into the touched world face. */
    public static boolean allowsInput(BlockEntity machine, Direction side) {
        return (allowed(machine, side, Channel.ITEM) & 1) != 0;
    }

    /** Whether an automation handler may take a resource out of the touched world face. */
    public static boolean allowsOutput(BlockEntity machine, Direction side) {
        return (allowed(machine, side, Channel.ITEM) & 2) != 0;
    }

    /** Whether this face can form any physical item or fluid pipe connection. */
    public static boolean connects(BlockEntity machine, Direction side) {
        return connects(machine, side, Channel.ITEM) || connects(machine, side, Channel.FLUID);
    }

    /**
     * Checks this machine's transfer direction and an opposing nozzle on the same resource channel.
     */
    public static boolean allowsUpgrade(
            BlockEntity machine, Direction face, boolean eject, boolean fluid) {
        if (!(machine.getLevel() instanceof ServerLevel level)
                || !permits(machine, face, fluid ? Channel.FLUID : Channel.ITEM, !eject))
            return false;
        var adjacent = machine.getBlockPos().relative(face);
        if (!level.hasChunkAt(adjacent)) return false;
        return !(level.getBlockEntity(adjacent) instanceof TransportNode pipe)
                || !pipe.blocksUpgrade(face.getOpposite(), eject, fluid);
    }
}
