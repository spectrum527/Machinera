package com.machinera.mhera.logistics;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.TransportSpec;
import com.machinera.mhera.content.TransportSpec.Kind;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.power.ConduitAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Physical contents, nozzles, pump covers and side valves belonging to one transport block. */
public final class TransportNode extends TransportSaveBase
        implements com.machinera.mhera.access.MachineAccessTarget,
                net.minecraft.world.MenuProvider {
    static final Direction[] SIDES = Direction.values();

    /** Default bronze travel time. Each pipe uses its own material speed. */
    public static final int ITEM_TRANSIT_TICKS = 3;

    private static final int SIDE_MASK = (1 << SIDES.length) - 1;

    /** A directional attachment viewed from the pipe. */
    public enum Nozzle {
        NONE(""),
        EXTRACTION("pipe_extraction_nozzle"),
        INJECTION("pipe_injection_nozzle");

        private final String path;

        Nozzle(String path) {
            this.path = path;
        }

        /** Item registry path, or the empty string for an unmodified face. */
        public String path() {
            return path;
        }
    }

    final TransportSpec spec;
    final PipeSettings settings;
    final ItemTransit transit;
    long lastFluidInput = Long.MIN_VALUE;
    ItemStack cargo = ItemStack.EMPTY;
    final net.minecraft.world.SimpleContainer upgrades;
    FluidKey liquid;
    int amount;
    int closed;
    int lv;
    int mv;
    int extractionNozzles;
    int injectionNozzles;
    private boolean pendingConnections = true;
    long lastFluidTick = Long.MIN_VALUE;
    Direction cargoFrom;
    Direction cargoTo;
    Direction externalIntakeFace;
    boolean cargoStalled;
    int cargoSeq;
    int fluidFlowMask;
    final FluidFlowTracker fluidFlow = new FluidFlowTracker();
    FluidKey lastTrackedFluid;
    boolean pendingItemVisualSync;
    boolean pendingFluidVisualSync;
    private FluidKey syncedFluid;
    private int syncedFluidBucket = -1;
    private int syncedFlowMask;
    int clientCargoSeq = -1;
    long clientCargoStartTick;
    Direction clientCargoFrom;
    Direction clientCargoTo;
    boolean clientCargoStalled;
    float clientFluidFill;
    long clientFluidRenderNanos;

    /** Constructs an empty node. Native load restores its complete contents and sides together. */
    public TransportNode(BlockPos pos, BlockState state) {
        super(TransportPlatform.type(), pos, state);
        spec = ((TransportBlock) state.getBlock()).spec;
        settings = spec.kind() == Kind.ITEM_PIPE ? new PipeSettings(spec) : null;
        transit = settings == null ? null : new ItemTransit(this);
        upgrades =
                new net.minecraft.world.SimpleContainer(spec.path().equals("tank") ? 4 : 0) {
                    @Override
                    public void setChanged() {
                        super.setChanged();
                        TransportNode.this.setChanged();
                    }
                };
    }

    @Override
    public boolean exposesMachineAccess() {
        return spec.kind() == Kind.TANK;
    }

    @Override
    public net.minecraft.network.chat.Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public boolean exchangeHeldFluid(Player player, InteractionHand hand, Direction side) {
        return spec.kind() != Kind.ITEM_PIPE
                && TransportPlatform.containerInteraction(this, side, player, hand);
    }

    @Override
    public net.minecraft.world.inventory.AbstractContainerMenu createMenu(
            int id,
            net.minecraft.world.entity.player.Inventory player,
            net.minecraft.world.entity.player.Player who) {
        if (spec.sorter()) return new PipeSorterMenu(id, player, this);
        return spec.kind() == Kind.TANK
                ? new TankMenu(id, player, this, upgrades.getContainerSize() > 0)
                : null;
    }

    /** Live capacity and fluid name for a tank or a fluid pipe, if present. */
    public java.util.Optional<FluidContents> fluidContents() {
        if (spec.kind() == Kind.ITEM_PIPE) return java.util.Optional.empty();
        return java.util.Optional.of(
                liquid == null
                        ? FluidContents.empty(spec.capacity())
                        : new FluidContents(
                                WorkshopPlatform.previewFluid(liquid.registryId()),
                                amount,
                                spec.capacity()));
    }

    void tick(ServerLevel world) {
        if (spec.kind() == Kind.FLUID_PIPE && !ConduitAccess.enabled(getBlockState())) return;
        if (upgrades.getContainerSize() > 0) {
            if (world.getGameTime() % 8 == 0 && !upgrades.isEmpty()) runUpgrades(world);
            return;
        }
        if (pendingConnections) {
            pendingConnections = false;
            TransportBlock.refreshConnections(world, worldPosition);
        }
        if (spec.kind() == Kind.ITEM_PIPE) {
            transit.tick(world, world.getGameTime());
        } else if (spec.kind() == Kind.FLUID_PIPE && lastFluidTick != world.getGameTime()) {
            LiquidNetwork.tick(world, this);
        }
    }

    @Override
    public void setRemoved() {
        if (transit != null && level instanceof ServerLevel server) {
            transit.unregister(server);
            ItemPipeRouter.invalidate(server);
        }
        super.setRemoved();
    }

    void flushCommittedVisualSync() {
        if (!(level instanceof ServerLevel world)) return;
        if (pendingItemVisualSync) {
            pendingItemVisualSync = false;
            syncVisual();
        }
        if (pendingFluidVisualSync) {
            pendingFluidVisualSync = false;
            syncFluidVisualIfNeeded();
        }
    }

    void syncVisual() {
        if (level instanceof ServerLevel world) {
            var state = getBlockState();
            world.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    void noteFluidFaceFlow(Direction face, int flow, long tick, int moved) {
        if (spec.kind() != Kind.FLUID_PIPE) return;
        if (liquid != null && moved > 0) lastTrackedFluid = liquid;
        fluidFlow.record(face, flow, tick, moved);
    }

    // A working segment can receive and forward its entire volume within the same tick.
    // The short-lived visual key is never used by tank capabilities or persistent storage.
    FluidKey visualFluid() {
        return liquid != null ? liquid : fluidFlowMask != 0 ? lastTrackedFluid : null;
    }

    void syncFluidVisualIfNeeded() {
        if (spec.kind() == Kind.ITEM_PIPE || !(level instanceof ServerLevel world)) return;
        pendingFluidVisualSync = false;
        int steps = spec.kind() == Kind.TANK ? 64 : 12;
        int bucket =
                (liquid == null || amount <= 0)
                        ? 0
                        : (amount >= spec.capacity()
                                ? steps
                                : Math.max(
                                        1,
                                        (int)
                                                (((long) amount * (steps - 1))
                                                        / Math.max(1, spec.capacity()))));
        int mask = (spec.kind() == Kind.FLUID_PIPE) ? fluidFlow.sampleMask(world.getGameTime()) : 0;
        fluidFlowMask = mask;
        if (!java.util.Objects.equals(visualFluid(), syncedFluid)
                || bucket != syncedFluidBucket
                || mask != syncedFlowMask) {
            syncedFluid = visualFluid();
            syncedFluidBucket = bucket;
            syncedFlowMask = mask;
            syncVisual();
        }
    }

    void applyClientSync(
            int extraction,
            int injection,
            ItemStack syncedCargo,
            Direction from,
            Direction to,
            int seq,
            boolean stalled,
            FluidKey syncedLiquid,
            int syncedAmount,
            int flowMask) {
        restoreNozzles(extraction, injection);
        if (spec.kind() == Kind.ITEM_PIPE) {
            if (syncedCargo.isEmpty()) {
                cargo = ItemStack.EMPTY;
                clientCargoFrom = null;
                clientCargoTo = null;
                clientCargoStalled = false;
            } else {
                cargo = syncedCargo;
                if (seq != clientCargoSeq) {
                    clientCargoSeq = seq;
                    clientCargoStartTick = level != null ? level.getGameTime() : 0L;
                }
                clientCargoFrom = from;
                clientCargoTo = to;
                clientCargoStalled = stalled;
            }
        } else if (spec.kind() == Kind.FLUID_PIPE || spec.kind() == Kind.TANK) {
            liquid = syncedLiquid;
            amount = syncedAmount;
            fluidFlowMask =
                    spec.kind() == Kind.FLUID_PIPE ? (flowMask & PipeVisuals.FLOW_MASK_ALL) : 0;
        }
    }

    /** Whether this block entity has nozzles, moving cargo, or visible fluid to render. */
    public boolean hasVisualRender() {
        if (hasNozzles() || (settings != null && settings.color != 0)) return true;
        if (spec.kind() == Kind.ITEM_PIPE) return !cargo.isEmpty();
        if (spec.kind() == Kind.FLUID_PIPE || spec.kind() == Kind.TANK) {
            return visualFluid() != null || clientFluidFill > 0.005F;
        }
        return false;
    }

    /** Live synced cargo stack visible inside this item pipe on the client. */
    public ItemStack clientCargo() {
        return cargo;
    }

    /** Smooth normalized transit progress in [0, 1] for the item moving through this pipe. */
    public float clientCargoProgress(float partialTick) {
        return PipeVisuals.itemProgress(this, partialTick);
    }

    /** Entry face of the synced cargo moving through this item pipe, if known. */
    public Direction clientCargoFrom() {
        return clientCargoFrom;
    }

    /** Exit face of the synced cargo moving through this item pipe, if known. */
    public Direction clientCargoTo() {
        return clientCargoTo;
    }

    /** Monotonic transit sequence number for client interpolation handoffs. */
    public int clientCargoSeq() {
        return clientCargoSeq;
    }

    /** Whether this fluid pipe or tank currently holds visible synced fluid. */
    public boolean hasFluidVisual() {
        return spec.kind() != Kind.ITEM_PIPE && visualFluid() != null;
    }

    /** Target fluid fill fraction in [0, 1] for this fluid pipe or tank. */
    public float clientFluidFillFraction() {
        if (spec.kind() == Kind.ITEM_PIPE || liquid == null || amount <= 0) return 0F;
        return Math.min(1F, (float) amount / Math.max(1, spec.capacity()));
    }

    /**
     * Unique dominant synced fluid flow direction for straight runs, or {@code null} at forks,
     * merges, bends, or stagnant pipes.
     */
    public Direction clientFluidFlowDirection() {
        return PipeVisuals.coreFlowDir(fluidFlowMask);
    }

    /** Packed 12-bit per-face fluid flow mask synced to the client (2 bits per face). */
    public int clientFluidFlowMask() {
        return fluidFlowMask;
    }

    static boolean isPipe(BlockEntity entity) {
        return entity instanceof TransportNode node && node.spec.kind() != Kind.TANK;
    }

    static boolean fluidInput(BlockEntity machine, Direction face) {
        return machine == null
                || MachineAccess.permits(machine, face, MachineAccess.Channel.FLUID, true);
    }

    static boolean fluidOutput(BlockEntity machine, Direction face) {
        return machine == null
                || MachineAccess.permits(machine, face, MachineAccess.Channel.FLUID, false);
    }

    static boolean machineInput(BlockEntity machine, Direction face) {
        return machine == null || MachineAccess.allowsInput(machine, face);
    }

    static boolean machineOutput(BlockEntity machine, Direction face) {
        return machine == null || MachineAccess.allowsOutput(machine, face);
    }

    boolean channelCompatible(TransportNode other) {
        return settings == null
                || other.settings == null
                || spec.sorter()
                || other.spec.sorter()
                || settings.color == 0
                || other.settings.color == 0
                || settings.color == other.settings.color;
    }

    boolean linksTo(Direction side, TransportNode other) {
        return spec.kind() == other.spec.kind()
                && spec.size() == other.spec.size()
                && channelCompatible(other)
                && exposesPipeFace(side)
                && other.exposesPipeFace(side.getOpposite());
    }

    boolean exposesPipeFace(Direction side) {
        return open(side) && nozzle(side) == Nozzle.NONE && pump(side) == 0;
    }

    /** Returns the configured attachment on a world face. */
    public Nozzle nozzle(Direction side) {
        if (side == null) return Nozzle.NONE;
        int mask = faceMask(side);
        if ((extractionNozzles & mask) != 0) return Nozzle.EXTRACTION;
        return (injectionNozzles & mask) != 0 ? Nozzle.INJECTION : Nozzle.NONE;
    }

    /** Whether this pipe has any attached nozzles. */
    public boolean hasNozzles() {
        return (extractionNozzles | injectionNozzles) != 0;
    }

    /** Whether automation may put the transported medium into this world face of the pipe. */
    public boolean permitsInbound(Direction side) {
        if (side == null) return spec.kind() == Kind.TANK;
        if (!open(side)) return false;
        return switch (nozzle(side)) {
            case EXTRACTION -> true;
            case INJECTION -> false;
            case NONE -> true;
        };
    }

    /** Whether automation may remove the transported medium from this world face of the pipe. */
    public boolean permitsOutbound(Direction side) {
        if (side == null) return spec.kind() == Kind.TANK;
        if (!open(side) || pump(side) > 0) return false;
        return switch (nozzle(side)) {
            case EXTRACTION -> false;
            case INJECTION -> true;
            case NONE -> true;
        };
    }

    /** Whether the fitting forbids an adjacent machine upgrade in its reverse direction. */
    public boolean blocksUpgrade(Direction pipeFace, boolean ejectFromMachine, boolean fluid) {
        if (spec.kind() != (fluid ? Kind.FLUID_PIPE : Kind.ITEM_PIPE)) return false;
        return switch (nozzle(pipeFace)) {
            case EXTRACTION -> !ejectFromMachine;
            case INJECTION -> ejectFromMachine;
            case NONE -> false;
        };
    }

    boolean installNozzle(Direction face, Nozzle mode) {
        if (spec.kind() == Kind.TANK
                || !open(face)
                || pump(face) != 0
                || nozzle(face) != Nozzle.NONE) return false;
        if (mode == Nozzle.EXTRACTION) extractionNozzles |= faceMask(face);
        else if (mode == Nozzle.INJECTION) injectionNozzles |= faceMask(face);
        else return false;
        setChanged();
        return true;
    }

    Nozzle removeNozzle(Direction face) {
        var mode = nozzle(face);
        if (mode != Nozzle.NONE) {
            int keep = ~faceMask(face);
            extractionNozzles &= keep;
            injectionNozzles &= keep;
            setChanged();
        }
        return mode;
    }

    void restoreNozzles(int extraction, int injection) {
        if (spec.kind() == Kind.TANK) return;
        int free = SIDE_MASK & ~(lv | mv);
        extractionNozzles = extraction & free;
        injectionNozzles = injection & free & ~extractionNozzles;
        pendingConnections = true;
    }

    private static int faceMask(Direction side) {
        return 1 << side.ordinal();
    }

    int insertItem(Direction side, ItemStack incoming, boolean simulate, long time) {
        return transit != null
                        && !isRemoved()
                        && level instanceof ServerLevel server
                        && side != null
                ? transit.insert(server, side, incoming, simulate, time)
                : 0;
    }

    int pump(Direction side) {
        if (side == null) return 0;
        int mask = 1 << side.ordinal();
        return (lv & mask) != 0 ? 32 : (mv & mask) != 0 ? 128 : 0;
    }

    boolean open(Direction side) {
        if (spec.kind() == Kind.FLUID_PIPE && !ConduitAccess.enabled(getBlockState())) return false;
        return side == null
                || ((closed & faceMask(side)) == 0 && (settings == null || settings.enabled(side)));
    }

    int fill(Direction side, FluidKey key, int offered, boolean simulate) {
        return fillInternal(side, key, offered, simulate, true);
    }

    int fillInternal(
            Direction side, FluidKey key, int offered, boolean simulate, boolean recordFlow) {
        if (offered <= 0
                || spec.kind() == Kind.ITEM_PIPE
                || !open(side)
                || (liquid != null && !liquid.equals(key))) return 0;
        int accepted = Math.min(offered, spec.capacity() - amount);
        if (!simulate && accepted > 0) {
            if (spec.kind() == Kind.FLUID_PIPE
                    && lastTrackedFluid != null
                    && !lastTrackedFluid.equals(key)) {
                fluidFlow.clear();
            }
            liquid = key;
            if (spec.kind() == Kind.FLUID_PIPE) {
                lastTrackedFluid = key;
            }
            amount += accepted;
            if (side != null) {
                if (recordFlow) {
                    long tick = level != null ? level.getGameTime() : 0L;
                    lastFluidInput = tick;
                    noteFluidFaceFlow(side, FluidFlowTracker.IN, tick, accepted);
                }
                pendingFluidVisualSync = true;
            } else if (spec.kind() == Kind.TANK) {
                pendingFluidVisualSync = true;
            }
            setChanged();
        }
        return accepted;
    }

    int drain(Direction side, FluidKey key, int requested, boolean simulate) {
        if (requested <= 0
                || liquid == null
                || !open(side)
                || pump(side) != 0
                || (key != null && !liquid.equals(key))) return 0;
        int drained = Math.min(amount, requested);
        if (!simulate && drained > 0) {
            if (side != null) {
                long tick = level != null ? level.getGameTime() : 0L;
                noteFluidFaceFlow(side, FluidFlowTracker.OUT, tick, drained);
                pendingFluidVisualSync = true;
            } else if (spec.kind() == Kind.TANK) {
                pendingFluidVisualSync = true;
            }
            debit(drained);
        }
        return drained;
    }

    void debit(int transferred) {
        if (transferred == 0) return;
        amount -= transferred;
        if (amount == 0) {
            liquid = null;
        }
        setChanged();
    }

    /** Empties all stored fluid in a tank and synchronizes the cleared state to nearby clients. */
    boolean clearFluid() {
        if (spec.kind() != Kind.TANK || (liquid == null && amount == 0)) return false;
        liquid = null;
        amount = 0;
        pendingFluidVisualSync = true;
        setChanged();
        flushCommittedVisualSync();
        return true;
    }

    boolean cover(Direction face, int rate) {
        if (spec.kind() != Kind.FLUID_PIPE
                || pump(face) != 0
                || nozzle(face) != Nozzle.NONE
                || !open(face)) return false;
        int mask = 1 << face.ordinal();
        if (rate == 32) lv |= mask;
        else if (rate == 128) mv |= mask;
        else return false;
        setChanged();
        return true;
    }

    int uncover(Direction side) {
        int rate = pump(side);
        if (rate != 0) {
            int mask = ~(1 << side.ordinal());
            lv &= mask;
            mv &= mask;
            setChanged();
        }
        return rate;
    }

    boolean toggle(Direction face) {
        if (spec.kind() == Kind.TANK || face == null) return false;
        if (open(face) && (nozzle(face) != Nozzle.NONE || pump(face) != 0)) return false;
        closed ^= 1 << face.ordinal();
        setChanged();
        return true;
    }

    static boolean isFluidUpgrade(ItemStack item) {
        String id = TransportPlatform.itemId(item);
        return id.equals("mhera:fluid_ejector_upgrade") || id.equals("mhera:fluid_pulling_upgrade");
    }

    private void runUpgrades(ServerLevel level) {
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            var upgrade = upgrades.getItem(i);
            if (!isFluidUpgrade(upgrade)) continue;
            boolean eject = TransportPlatform.itemId(upgrade).equals("mhera:fluid_ejector_upgrade");
            int remaining =
                    Math.min(
                            1000,
                            100
                                    * com.machinera.mhera.content.ProcessingUpgrades.transferLimit(
                                            upgrade.getCount()));
            for (var side : com.machinera.mhera.world.MachineAutomation.faces(upgrade)) {
                var neighbor = worldPosition.relative(side);
                if (remaining == 0) break;
                if (!level.hasChunkAt(neighbor)
                        || !MachineAccess.allowsUpgrade(this, side, eject, true)) continue;
                if (eject && liquid != null) {
                    int moved =
                            TransportPlatform.offerFluid(
                                    level,
                                    neighbor,
                                    side.getOpposite(),
                                    liquid,
                                    Math.min(amount, remaining),
                                    false);
                    debit(moved);
                    remaining -= moved;
                } else if (!eject && amount < spec.capacity()) {
                    var batch =
                            TransportPlatform.takeFluid(
                                    level,
                                    neighbor,
                                    side.getOpposite(),
                                    liquid,
                                    Math.min(remaining, spec.capacity() - amount));
                    if (batch != null) remaining -= fill(null, batch.key(), batch.amount(), false);
                }
            }
        }
        syncFluidVisualIfNeeded();
    }

    void dropContents(ServerLevel level) {
        if (!upgrades.isEmpty())
            net.minecraft.world.Containers.dropContents(level, worldPosition, upgrades);
        if (transit != null && !transit.items.isEmpty()) {
            transit.unregister(level);
            for (var parcel : transit.items)
                Block.popResource(level, worldPosition, parcel.stack());
            transit.items.clear();
            cargo = ItemStack.EMPTY;
        }
        if (!cargo.isEmpty()) {
            Block.popResource(level, worldPosition, cargo);
            cargo = ItemStack.EMPTY;
        }
        for (Direction side : SIDES) {
            int rate = uncover(side);
            if (rate > 0)
                Block.popResource(level, worldPosition, TransportPlatform.coverItem(rate));
            var nozzle = removeNozzle(side);
            if (nozzle != Nozzle.NONE)
                Block.popResource(level, worldPosition, TransportPlatform.nozzleItem(nozzle));
        }
    }
}
