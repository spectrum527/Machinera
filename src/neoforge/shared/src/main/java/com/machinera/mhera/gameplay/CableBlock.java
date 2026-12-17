package com.machinera.mhera.gameplay;

import com.machinera.mhera.industrial.CableShock;
import com.machinera.mhera.industrial.ChemicalPoolBlock;
import com.machinera.mhera.industrial.WorkshopBlock;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.power.CableConnectable;
import com.machinera.mhera.power.WorldPowerPort;
import com.machinera.mhera.world.CableColors;
import com.machinera.mhera.world.FoamCasing;
import com.machinera.mhera.world.WorldMachineBlock;
import com.machinera.mhera.wrench.WrenchTarget;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Connectable cable with a collision shape matching its visible branches. */
public class CableBlock extends NativeGameplay.CableBlockBase
        implements SimpleWaterloggedBlock, WrenchTarget, com.machinera.mhera.power.CableSides.View {
    @Override
    public String cablePath() {
        return this instanceof Foamed ? path.replace("_cable", "_foam_cable") : path;
    }

    @Override
    public boolean wrenchUsesLoot() {
        return true;
    }

    static final int DETECTOR_INTERVAL = 32;
    private static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final Map<Direction, BooleanProperty> CONNECTIONS =
            Map.of(
                    Direction.DOWN,
                    BlockStateProperties.DOWN,
                    Direction.UP,
                    BlockStateProperties.UP,
                    Direction.NORTH,
                    BlockStateProperties.NORTH,
                    Direction.SOUTH,
                    BlockStateProperties.SOUTH,
                    Direction.WEST,
                    BlockStateProperties.WEST,
                    Direction.EAST,
                    BlockStateProperties.EAST);
    private static final VoxelShape[][] SHAPES = {
        shapes(6, 10), shapes(5, 11), shapes(4, 12), shapes(3, 13)
    };
    final String path;
    final boolean exposed;
    private final int size;

    private final long rating;

    /**
     * Constructs an insulated add-on cable during block registration. The bore is 6 or 8 pixels.
     */
    public static CableBlock insulated(Properties settings, String path, int limit, int diameter) {
        if (limit <= 0 || diameter != 6 && diameter != 8) throw new IllegalArgumentException();
        return new CableBlock(settings, path, limit, (diameter - 4) / 2);
    }

    @Override
    public long cableRating() {
        return rating;
    }

    private CableBlock(Properties properties, String path) {
        this(properties, path, com.machinera.mhera.content.PowerGrid.cableRating(path), size(path));
    }

    private CableBlock(Properties properties, String path, long limit, int diameterIndex) {
        super(properties);
        rating = limit;
        this.path = path;
        exposed = !(this instanceof Foamed) && CableShock.isBare(path);

        size = diameterIndex;
        BlockState state = stateDefinition.any().setValue(BlockStateProperties.WATERLOGGED, false);
        for (var property : CONNECTIONS.values()) {
            state = state.setValue(property, false);
        }
        registerDefaultState(state);
    }

    static CableBlock create(Properties properties, String path) {
        return switch (path) {
            case "detector_cable",
                    "splitter_cable",
                    "high_speed_detector_cable",
                    "high_speed_splitter_cable" ->
                    new Controlled(properties, path);
            default ->
                    CableColors.paintable(path)
                            ? new Colored(properties, path)
                            : new CableBlock(properties, path);
        };
    }

    static CableBlock foamed(Properties properties, String path) {
        return CableColors.paintable(path)
                ? new ColoredFoam(properties, path)
                : new Foamed(properties, path);
    }

    /** Applies a painter and refreshes both the visual arms and the cached EU routes. */
    public static boolean paint(Level level, BlockPos pos, BlockState state, int color) {
        if (!(state.getBlock() instanceof CableBlock cable)
                || !state.hasProperty(CableColors.COLOR)
                || color == CableColors.color(state)) return false;
        if (!(level instanceof ServerLevel server)) return true;
        var painted = state.setValue(CableColors.COLOR, color);
        for (Direction side : Direction.values()) {
            var neighborPos = pos.relative(side);
            painted =
                    cable.updateWorldConnection(
                            level,
                            pos,
                            painted,
                            side,
                            neighborPos,
                            level.getBlockState(neighborPos));
        }
        if (!server.setBlockAndUpdate(pos, painted)) return false;
        EnergyNetwork.invalidate(server);
        return true;
    }

    @Override
    public boolean conducts(BlockState state) {
        return !path.endsWith("splitter_cable") || state.getValue(ACTIVE);
    }

    boolean detector() {
        return path.endsWith("detector_cable");
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.WATERLOGGED);
        CONNECTIONS.values().forEach(builder::add);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED)
                ? Fluids.WATER.getSource(false)
                : super.getFluidState(state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state =
                defaultBlockState()
                        .setValue(
                                BlockStateProperties.WATERLOGGED,
                                context.getLevel().getFluidState(context.getClickedPos()).getType()
                                        == Fluids.WATER);
        for (var direction : Direction.values()) {
            var neighbor = context.getClickedPos().relative(direction);
            state =
                    updateWorldConnection(
                            context.getLevel(),
                            context.getClickedPos(),
                            state,
                            direction,
                            neighbor,
                            context.getLevel().getBlockState(neighbor));
        }
        if (path.endsWith("splitter_cable")) {
            state =
                    state.setValue(
                            ACTIVE, context.getLevel().hasNeighborSignal(context.getClickedPos()));
        }
        return state;
    }

    @Override
    BlockState updateConnection(BlockState state, Direction side, BlockState neighbor) {
        var block = neighbor.getBlock();
        boolean connected =
                block instanceof CableBlock
                        ? CableColors.compatible(state, neighbor)
                        : block instanceof CableConnectable connectable
                                        && connectable.connectsCable(neighbor, side.getOpposite())
                                || block instanceof WorldMachineBlock world && world.acceptsPower()
                                || block instanceof WorkshopBlock workshop
                                        && workshop.acceptsPower()
                                || block instanceof ChemicalPoolBlock pool && pool.acceptsPower()
                                || block instanceof MachineBlock machine
                                        && machine.kind != MachineKind.IRON_FURNACE;
        return state.setValue(CONNECTIONS.get(side), connected);
    }

    @Override
    BlockState updateWorldConnection(
            BlockGetter level,
            BlockPos pos,
            BlockState state,
            Direction side,
            BlockPos neighborPos,
            BlockState neighbor) {
        if (level instanceof ServerLevel server) {
            return state.setValue(
                    CONNECTIONS.get(side),
                    com.machinera.mhera.power.CableSides.connects(
                            server, pos, state, side, neighborPos, neighbor));
        }
        var updated = updateConnection(state, side, neighbor);
        if (neighbor.getBlock() instanceof CableBlock) return updated;
        var property = CONNECTIONS.get(side);
        if (updated.getValue(property) || level == null) return updated;
        Direction neighborFace = side.getOpposite();
        if (level.getBlockEntity(neighborPos) instanceof WorldPowerPort port && !port.isRemoved()) {
            var ports = port.energyPorts();
            var face = Face.valueOf(neighborFace.name());
            if (ports.inputs().contains(face) || ports.outputs().contains(face)) {
                return updated.setValue(property, true);
            }
            return updated;
        }
        if (level instanceof ServerLevel server
                && EnergyNetwork.connectsFace(server, neighborPos, neighborFace)) {
            return updated.setValue(property, true);
        }
        return updated;
    }

    @Override
    public BlockState refreshArm(
            ServerLevel level, BlockPos pos, BlockState state, Direction side) {
        var neighbor = pos.relative(side);
        if (!level.hasChunkAt(neighbor)) return state.setValue(CONNECTIONS.get(side), false);
        return updateWorldConnection(
                level, pos, state, side, neighbor, level.getBlockState(neighbor));
    }

    static void refreshNeighbors(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return;
        var self = level.getBlockState(pos);
        for (var side : Direction.values()) {
            var cablePos = pos.relative(side);
            if (!level.hasChunkAt(cablePos)) continue;
            var cableState = level.getBlockState(cablePos);
            if (cableState.getBlock() instanceof CableBlock cable) {
                var updated =
                        cable.updateWorldConnection(
                                level, cablePos, cableState, side.getOpposite(), pos, self);
                if (updated != cableState) {
                    level.setBlock(cablePos, updated, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    @Override
    protected void onPlace(
            BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (level instanceof ServerLevel server && old.getBlock() != this) {
            com.machinera.mhera.power.CableSides.cableChanged(server, pos, old, state);
            EnergyNetwork.invalidate(server);
            if (detector()) {
                server.scheduleTick(pos, this, DETECTOR_INTERVAL);
            }
        }
    }

    @Override
    void updatePower(Level level, BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) EnergyNetwork.invalidate(server);
        if (path.endsWith("splitter_cable") && level instanceof ServerLevel server) {
            boolean active = server.hasNeighborSignal(pos);
            if (state.getValue(ACTIVE) != active) {
                server.setBlockAndUpdate(pos, state.setValue(ACTIVE, active));
                EnergyNetwork.invalidate(server);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (detector()) {
            boolean active = EnergyNetwork.wasCarryingPower(level, pos);
            if (state.getValue(ACTIVE) != active) {
                level.setBlockAndUpdate(pos, state.setValue(ACTIVE, active));
                NativeGameplay.notifySignal(level, pos, this);
            }
            level.scheduleTick(pos, this, DETECTOR_INTERVAL);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return detector();
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return detector() && state.getValue(ACTIVE) ? 15 : 0;
    }

    @Override
    protected VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = 0;
        for (var direction : Direction.values()) {
            if (state.getValue(CONNECTIONS.get(direction))) {
                mask |= 1 << direction.ordinal();
            }
        }
        return SHAPES[size][mask];
    }

    private static int size(String path) {
        if (path.startsWith("triple_insulated_")
                || path.endsWith("detector_cable")
                || path.endsWith("splitter_cable")) return 3;
        if (path.startsWith("double_insulated_") || path.equals("insulated_iron_cable")) return 2;
        if (path.startsWith("insulated_") || path.equals("iron_cable")) return 1;
        return 0;
    }

    private static VoxelShape[] shapes(int low, int high) {
        var result = new VoxelShape[1 << Direction.values().length];
        var branches =
                Map.of(
                        Direction.DOWN, box(low, 0, low, high, low, high),
                        Direction.UP, box(low, high, low, high, 16, high),
                        Direction.NORTH, box(low, low, 0, high, high, low),
                        Direction.SOUTH, box(low, low, high, high, high, 16),
                        Direction.WEST, box(0, low, low, low, high, high),
                        Direction.EAST, box(high, low, low, 16, high, high));
        for (int mask = 0; mask < result.length; mask++) {
            var shape = box(low, low, low, high, high, high);
            for (var direction : Direction.values()) {
                if ((mask & (1 << direction.ordinal())) != 0) {
                    shape = Shapes.or(shape, branches.get(direction));
                }
            }
            result[mask] = shape;
        }
        return result;
    }

    /** Electrical topology follows the enclosed cable while the foam sets. */
    private static class Foamed extends CableBlock {
        Foamed(Properties options, String path) {
            super(
                    options.strength(1.5F, 8)
                            .sound(net.minecraft.world.level.block.SoundType.STONE)
                            .randomTicks(),
                    path);
            registerDefaultState(
                    defaultBlockState()
                            .setValue(ACTIVE, false)
                            .setValue(FoamCasing.HARDENED, false));
        }

        @Override
        protected void createBlockStateDefinition(
                StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(ACTIVE, FoamCasing.HARDENED);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return !state.getValue(FoamCasing.HARDENED);
        }

        @Override
        public void randomTick(
                BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextInt(3) == 0)
                level.setBlockAndUpdate(pos, state.setValue(FoamCasing.HARDENED, true));
        }

        @Override
        public VoxelShape getShape(
                BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.block();
        }
    }

    private static final class Colored extends CableBlock {
        Colored(Properties properties, String path) {
            super(properties, path);
        }

        @Override
        protected void createBlockStateDefinition(
                StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(CableColors.COLOR);
        }
    }

    private static final class ColoredFoam extends Foamed {
        ColoredFoam(Properties properties, String path) {
            super(properties, path);
        }

        @Override
        protected void createBlockStateDefinition(
                StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(CableColors.COLOR);
        }
    }

    private static final class Controlled extends CableBlock {
        Controlled(Properties properties, String path) {
            super(properties, path);
            registerDefaultState(defaultBlockState().setValue(ACTIVE, false));
        }

        @Override
        protected void createBlockStateDefinition(
                StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(ACTIVE);
        }
    }
}
