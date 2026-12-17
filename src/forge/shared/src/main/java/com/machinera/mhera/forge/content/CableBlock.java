package com.machinera.mhera.forge.content;

import com.machinera.mhera.content.PowerGrid;
import com.machinera.mhera.forge.ForgeVersion;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CableBlock extends Block
        implements EntityBlock,
                SimpleWaterloggedBlock,
                WrenchTarget,
                com.machinera.mhera.power.CableSides.View {
    @Override
    public String cablePath() {
        return this instanceof Foamed ? path.replace("_cable", "_foam_cable") : path;
    }

    @Override
    public boolean wrenchUsesLoot() {
        return true;
    }

    private static final TagKey<Block> CABLE_CONNECTABLE =
            ForgeVersion.blockTag(
                    ResourceLocation.fromNamespaceAndPath("mhera", "cable_connectable"));
    static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final VoxelShape[][] SHAPES = {buildShapes(6), buildShapes(5), buildShapes(4)};
    private final int size;
    private final String path;

    @Override
    public boolean conducts(BlockState state) {
        return mode != Mode.SPLITTER || state.getValue(ACTIVE);
    }

    private final long rating;
    private final Mode mode;
    private final boolean exposed;

    CableBlock(String path) {
        this(path, Mode.NORMAL);
    }

    CableBlock(String path, Mode mode) {
        this(
                path,
                mode,
                ForgeVersion.metalProperties()
                        .strength(0.3F, 2)
                        .sound(SoundType.METAL)
                        .noOcclusion());
    }

    private CableBlock(String path, Mode mode, Properties settings) {
        this(path, mode, settings, PowerGrid.cableRating(path), 0);
    }

    /**
     * Constructs an insulated add-on cable during block registration. The bore is 6 or 8 pixels.
     */
    public static CableBlock insulated(Properties settings, String path, int limit, int diameter) {
        if (limit <= 0 || diameter != 6 && diameter != 8) throw new IllegalArgumentException();
        return new CableBlock(path, Mode.NORMAL, settings, limit, (diameter - 4) / 2);
    }

    @Override
    public long cableRating() {
        return rating;
    }

    private CableBlock(String path, Mode mode, Properties settings, long limit, int size) {
        super(settings);
        this.size = size;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
        this.path = path;
        rating = limit;
        this.mode = mode;
        exposed = !(this instanceof Foamed) && CableShock.isBare(path);
    }

    static CableBlock plain(String path) {
        return CableColors.paintable(path) ? new Colored(path) : new CableBlock(path);
    }

    static CableBlock foamed(String path) {
        return CableColors.paintable(path) ? new ColoredFoam(path) : new Foamed(path);
    }

    /** Applies a dye, refreshes the visible arms, and updates the installed conductor. */
    public static boolean paint(Level level, BlockPos pos, BlockState state, int color) {
        if (!(state.getBlock() instanceof CableBlock cable)
                || !state.hasProperty(CableColors.COLOR)
                || color == CableColors.color(state)) return false;
        if (!(level instanceof ServerLevel server)) return true;
        var painted = state.setValue(CableColors.COLOR, color);
        for (Direction side : Direction.values()) {
            var neighborPos = pos.relative(side);
            painted =
                    painted.setValue(
                            arm(side),
                            cable.connectsInWorld(
                                    level,
                                    painted,
                                    side,
                                    neighborPos,
                                    level.getBlockState(neighborPos)));
        }
        if (!server.setBlockAndUpdate(pos, painted)) return false;
        var conductor = server.getBlockEntity(pos);
        if (conductor != null) ForgePower.refresh(conductor);
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.WATERLOGGED);
        for (Direction side : Direction.values()) {
            builder.add(arm(side));
        }
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED)
                ? Fluids.WATER.getSource(false)
                : super.getFluidState(state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state =
                defaultBlockState()
                        .setValue(
                                BlockStateProperties.WATERLOGGED,
                                level.getFluidState(pos).getType() == Fluids.WATER);
        if (mode == Mode.SPLITTER) {
            state = state.setValue(ACTIVE, level.hasNeighborSignal(pos));
        }
        for (Direction side : Direction.values()) {
            var neighborPos = pos.relative(side);
            var neighbor = level.getBlockState(neighborPos);
            state =
                    state.setValue(
                            arm(side), connectsInWorld(level, state, side, neighborPos, neighbor));
        }
        return state;
    }

    @Override
    public BlockState updateShape(
            BlockState state,
            Direction side,
            BlockState neighbor,
            LevelAccessor level,
            BlockPos pos,
            BlockPos neighborPos) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return state.setValue(
                arm(side), connectsInWorld(level, state, side, neighborPos, neighbor));
    }

    final boolean connects(BlockState state, BlockState neighbor) {
        var block = neighbor.getBlock();
        if (block instanceof CableBlock) {
            return CableColors.compatible(state, neighbor);
        }
        return block instanceof WorldMachineBlock world && world.acceptsPower()
                || block instanceof WorkshopBlock workshop && workshop.acceptsPower()
                || block instanceof ChemicalPoolBlock pool && pool.acceptsPower()
                || block instanceof MachineBlock machine
                        && machine.kind != MachineKind.IRON_FURNACE;
    }

    final boolean connectsSide(BlockState state, Direction side, BlockState neighbor) {
        if (neighbor.getBlock() instanceof CableBlock) {
            return CableColors.compatible(state, neighbor);
        }
        if (connects(state, neighbor)) return true;
        Direction neighborFace = side == null ? null : side.getOpposite();
        return neighbor.getBlock() instanceof CableConnectable connectable
                && connectable.connectsCable(neighbor, neighborFace);
    }

    final boolean connectsInWorld(
            BlockGetter level, BlockState state, BlockPos neighborPos, BlockState neighbor) {
        return connectsInWorld(level, state, null, neighborPos, neighbor);
    }

    final boolean connectsInWorld(
            BlockGetter level,
            BlockState state,
            Direction side,
            BlockPos neighborPos,
            BlockState neighbor) {
        if (side != null && level instanceof ServerLevel server) {
            return com.machinera.mhera.power.CableSides.connects(
                    server,
                    neighborPos.relative(side.getOpposite()),
                    state,
                    side,
                    neighborPos,
                    neighbor);
        }
        if (neighbor.getBlock() instanceof CableBlock) {
            return CableColors.compatible(state, neighbor);
        }
        if (connectsSide(state, side, neighbor)) return true;
        if (level == null) return false;
        Direction neighborFace = side == null ? null : side.getOpposite();
        if (level.getBlockEntity(neighborPos) instanceof WorldPowerPort port && !port.isRemoved()) {
            var ports = port.energyPorts();
            if (neighborFace == null) {
                return !ports.inputs().isEmpty() || !ports.outputs().isEmpty() || port.conducts();
            }
            var face = Face.valueOf(neighborFace.name());
            return ports.inputs().contains(face) || ports.outputs().contains(face);
        }
        return level instanceof ServerLevel server
                && ForgePower.connectsFace(server, neighborPos, neighborFace);
    }

    @Override
    public BlockState refreshArm(
            ServerLevel level, BlockPos pos, BlockState state, Direction side) {
        var neighbor = pos.relative(side);
        boolean connected =
                level.hasChunkAt(neighbor)
                        && connectsInWorld(
                                level, state, side, neighbor, level.getBlockState(neighbor));
        return state.setValue(arm(side), connected);
    }

    @Override
    public void onRemove(
            BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (level instanceof ServerLevel server) {
            com.machinera.mhera.power.CableSides.cableChanged(server, pos, state, next);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    static void refreshNeighbors(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return;
        var self = level.getBlockState(pos);
        for (var side : Direction.values()) {
            var cablePos = pos.relative(side);
            if (!level.hasChunkAt(cablePos)) continue;
            var cableState = level.getBlockState(cablePos);
            if (cableState.getBlock() instanceof CableBlock cable) {
                Direction cableSide = side.getOpposite();
                var property = arm(cableSide);
                boolean connected = cable.connectsInWorld(level, cableState, cableSide, pos, self);
                if (cableState.getValue(property) != connected) {
                    level.setBlock(
                            cablePos,
                            cableState.setValue(property, connected),
                            Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = 0;
        for (Direction side : Direction.values()) {
            if (state.getValue(arm(side))) {
                mask |= 1 << side.ordinal();
            }
        }
        return SHAPES[size][mask];
    }

    private static BooleanProperty arm(Direction side) {
        return switch (side) {
            case DOWN -> BlockStateProperties.DOWN;
            case UP -> BlockStateProperties.UP;
            case NORTH -> BlockStateProperties.NORTH;
            case SOUTH -> BlockStateProperties.SOUTH;
            case WEST -> BlockStateProperties.WEST;
            case EAST -> BlockStateProperties.EAST;
        };
    }

    private static VoxelShape[] buildShapes(int lo) {
        int hi = 16 - lo;
        var core = box(lo, lo, lo, hi, hi, hi);
        VoxelShape[] arms = {
            box(lo, 0, lo, hi, lo, hi), box(lo, hi, lo, hi, 16, hi),
            box(lo, lo, 0, hi, hi, lo), box(lo, lo, hi, hi, hi, 16),
            box(0, lo, lo, lo, hi, hi), box(hi, lo, lo, 16, hi, hi)
        };
        var shapes = new VoxelShape[64];
        for (int mask = 0; mask < shapes.length; mask++) {
            VoxelShape shape = core;
            for (int side = 0; side < arms.length; side++) {
                if ((mask & (1 << side)) != 0) {
                    shape = Shapes.or(shape, arms[side]);
                }
            }
            shapes[mask] = shape;
        }
        return shapes;
    }

    @Override
    public void neighborChanged(
            BlockState state,
            Level level,
            BlockPos pos,
            Block neighbor,
            BlockPos source,
            boolean moving) {
        if (level instanceof ServerLevel server)
            com.machinera.mhera.power.FeNetwork.of(server).invalidate();
        if (mode == Mode.SPLITTER && !level.isClientSide) {
            updateSwitch(level, pos, state);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (mode == Mode.SPLITTER) {
            updateSwitch(level, pos, state);
        }
    }

    private static void updateSwitch(Level level, BlockPos pos, BlockState state) {
        boolean powered = level.hasNeighborSignal(pos);
        if (state.getValue(ACTIVE) != powered
                && level.setBlockAndUpdate(pos, state.setValue(ACTIVE, powered))) {
            var entity = level.getBlockEntity(pos);
            if (entity != null) {
                ForgePower.refresh(entity);
            }
        }
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return mode == Mode.DETECTOR;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return mode == Mode.DETECTOR && state.getValue(ACTIVE) ? 15 : 0;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || mode != Mode.DETECTOR || type != ForgeContent.CONDUCTOR.get()) {
            return null;
        }
        return (world, pos, blockState, entity) ->
                ((Conductor) entity).sample(world, pos, blockState);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Conductor(pos, state);
    }

    private static class Foamed extends CableBlock {
        Foamed(String path) {
            super(
                    path,
                    path.endsWith("detector_cable")
                            ? Mode.DETECTOR
                            : path.endsWith("splitter_cable") ? Mode.SPLITTER : Mode.NORMAL,
                    ForgeVersion.metalProperties()
                            .strength(1.5F, 8)
                            .sound(SoundType.STONE)
                            .randomTicks());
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
        Colored(String path) {
            super(path);
        }

        @Override
        protected void createBlockStateDefinition(
                StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(CableColors.COLOR);
        }
    }

    private static final class ColoredFoam extends Foamed {
        ColoredFoam(String path) {
            super(path);
        }

        @Override
        protected void createBlockStateDefinition(
                StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(CableColors.COLOR);
        }
    }

    static final class Special extends CableBlock {
        Special(String path) {
            super(path, path.endsWith("detector_cable") ? Mode.DETECTOR : Mode.SPLITTER);
            registerDefaultState(defaultBlockState().setValue(ACTIVE, false));
        }

        @Override
        protected void createBlockStateDefinition(
                StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(ACTIVE);
        }
    }

    enum Mode {
        NORMAL,
        DETECTOR,
        SPLITTER
    }

    static final class Conductor extends BlockEntity
            implements ForgePower.Endpoint, com.machinera.mhera.power.CableSides.Cache {
        private long lastTransfer = Long.MIN_VALUE;

        Conductor(BlockPos pos, BlockState state) {
            super(ForgeContent.CONDUCTOR.get(), pos, state);
        }

        private CableBlock cable() {
            return (CableBlock) getBlockState().getBlock();
        }

        private boolean connected() {
            return cable().mode != Mode.SPLITTER || getBlockState().getValue(ACTIVE);
        }

        @Override
        public boolean accepts(Direction face) {
            return connected()
                    && (!(level instanceof ServerLevel server)
                            || com.machinera.mhera.power.CableSides.open(
                                    server, getBlockPos(), face));
        }

        @Override
        public boolean emits(Direction face) {
            return connected()
                    && (!(level instanceof ServerLevel server)
                            || com.machinera.mhera.power.CableSides.open(
                                    server, getBlockPos(), face));
        }

        @Override
        public boolean conducts() {
            return true;
        }

        private final com.machinera.mhera.access.MachinePortCache cache =
                new com.machinera.mhera.access.MachinePortCache(this);

        @Override
        public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(
                net.minecraftforge.common.capabilities.Capability<T> capability, Direction side) {
            if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY)
                return cache.energy(side).cast();
            return super.getCapability(capability, side);
        }

        @Override
        public void invalidateCaps() {
            super.invalidateCaps();
            cache.invalidate();
        }

        @Override
        public void invalidateEnergy() {
            cache.invalidate();
        }

        private void sample(Level level, BlockPos pos, BlockState state) {
            if (Math.floorMod(level.getGameTime() - pos.hashCode(), 32) != 0) {
                return;
            }
            boolean active =
                    level instanceof ServerLevel server
                            && com.machinera.mhera.power.FeNetwork.of(server).active(pos, 32);
            if (state.getValue(ACTIVE) != active) {
                level.setBlockAndUpdate(pos, state.setValue(ACTIVE, active));
            }
        }

        @Override
        public void onLoad() {
            super.onLoad();
            ForgePower.attach(this);
            if (level instanceof ServerLevel server && cable().mode == Mode.SPLITTER) {
                server.scheduleTick(getBlockPos(), getBlockState().getBlock(), 1);
            }
        }

        @Override
        public void onChunkUnloaded() {
            ForgePower.detach(this);
            super.onChunkUnloaded();
        }

        @Override
        public void setRemoved() {
            ForgePower.detach(this);
            super.setRemoved();
        }
    }
}
