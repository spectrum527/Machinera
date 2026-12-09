package com.machinera.mhera.world;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.CropMatronLogic;
import com.machinera.mhera.content.CropMatronLogic.HerbicideKind;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.logistics.FluidContents;
import com.machinera.mhera.logistics.FluidContentsProvider;
import com.machinera.mhera.logistics.TransportPlatform;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.power.EuBuffer;
import com.machinera.mhera.power.WorldEnergy;
import com.machinera.mhera.power.WorldPowerPort;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity backing Machinera world utility machines such as miners, crop harvesters, and
 * loaders.
 */
public final class WorldMachine extends WorldSaveBase
        implements com.machinera.mhera.access.MachineAccessTarget,
                WorldPowerPort,
                FluidContentsProvider,
                EuBuffer,
                MenuProvider {
    private static final Ports INPUT = new Ports(Set.of(Face.values()), Set.of(), false);
    private static final int[] FERTILIZER_SLOTS = {0, 14, 15};
    final WorldMachineBlock.Kind kind;
    final WorldInventory inventory;
    private long lastTick = Long.MIN_VALUE;
    private long lastWork = Long.MIN_VALUE;
    private boolean attached;
    private double energy;
    private int water;
    private int fertilizerSlurry;
    private int herbicide;
    private HerbicideKind herbicideKind = HerbicideKind.NONE;
    int cursor;
    int pipeDepth;
    int scanDepth = 1;
    boolean blacklist;
    boolean withdrawing;
    int ticketX = 1;
    int ticketZ;
    boolean chunkEnabled = true;
    private net.minecraft.world.level.ChunkPos hostTicket;
    private net.minecraft.world.level.ChunkPos targetTicket;

    WorldMachine(BlockPos pos, BlockState state) {
        super(WorldPlatform.machineType(), pos, state);
        kind = ((WorldMachineBlock) state.getBlock()).kind;
        inventory = new WorldInventory(this, kind.size());
    }

    void interact(Player player, Direction face) {
        if (player.isShiftKeyDown()) {
            if (kind == WorldMachineBlock.Kind.CHUNK_LOADER) {
                configureChunks(player, face);
                return;
            }
            if (kind == WorldMachineBlock.Kind.ADVANCED_MINER) {
                blacklist = !blacklist;
                cursor = 0;
                scanDepth = 1;
            } else if (kind == WorldMachineBlock.Kind.MINER) {
                withdrawing = !withdrawing;
            }
            setChanged();
            String state =
                    switch (kind) {
                        case MINER -> withdrawing ? "mhera.world.withdraw" : "mhera.world.mine";
                        case ADVANCED_MINER ->
                                blacklist ? "mhera.world.blacklist" : "mhera.world.whitelist";
                        default -> "mhera.world.no_mode";
                    };
            WorldNative.reply(
                    player,
                    Component.translatable(
                            "mhera.world.status",
                            Component.translatable("block.mhera." + kind.path),
                            (int) energy,
                            Component.translatable(state)));
        } else {
            player.openMenu(this);
        }
    }

    @Override
    public Component getDisplayName() {
        String name =
                switch (kind) {
                    case CROPMATRON -> "mhera.world.menu.care";
                    case TERRAFORMER -> "mhera.world.menu.blueprint";
                    case MINER -> "mhera.world.menu.miner";
                    case ADVANCED_MINER -> "mhera.world.menu.advanced_miner";
                    case BATCH_CRAFTER -> "mhera.world.menu.batch";
                    case ITEM_BUFFER -> "mhera.world.menu.buffer";
                    case SORTING_MACHINE -> "mhera.world.menu.sort";
                    case WEIGHTED_DISTRIBUTOR -> "mhera.world.menu.distribute";
                    default -> "block.mhera." + kind.path;
                };
        return Component.translatable(name);
    }

    @Override
    public boolean exchangeHeldFluid(Player player, InteractionHand hand, Direction side) {
        return kind == WorldMachineBlock.Kind.CROPMATRON
                && WorldFluidAccess.handFluid(this, player, hand);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory slots, Player player) {
        return new WorldMenu(id, slots, this);
    }

    void tick(ServerLevel server) {
        long time = server.getGameTime();
        if (lastTick == time) return;
        lastTick = time;
        if (!attached && kind.packet > 0) {
            attached = true;
            WorldEnergy.connect(this);
        }
        var battery = inventory.getItem(kind.batterySlot());
        if (kind.packet > 0
                && !battery.isEmpty()
                && receive(
                                WorldNative.discharge(
                                        battery, capacity() - energy, capacity(), itemTier()))
                        > 0) {
            inventory.setChanged();
        }
        if (kind == WorldMachineBlock.Kind.CROPMATRON) {
            refillFromBuckets();
            if (time % 4 == 0) drawMatronFluids(server);
        }
        boolean running =
                switch (kind) {
                    case CROP_HARVESTER, CROPMATRON -> cropWork(server, time);
                    case TERRAFORMER -> Terraforming.tick(this, server, time);
                    case MINER, ADVANCED_MINER -> Mining.tick(this, server, time);
                    default -> WorldAutomation.tick(this, server, time);
                };
        if (running) lastWork = time;
        boolean active = lastWork != Long.MIN_VALUE && time - lastWork < 20;
        var state = getBlockState();
        if (state.getValue(WorldMachineBlock.ACTIVE) != active)
            server.setBlock(
                    worldPosition,
                    state.setValue(WorldMachineBlock.ACTIVE, active),
                    Block.UPDATE_CLIENTS);
    }

    private void configureChunks(Player player, Direction face) {
        if (face == Direction.DOWN) {
            chunkEnabled = !chunkEnabled;
        } else if (face == Direction.UP) {
            ticketX = 0;
            ticketZ = 0;
        } else {
            ticketX = Math.max(-4, Math.min(4, ticketX + face.getStepX()));
            ticketZ = Math.max(-4, Math.min(4, ticketZ + face.getStepZ()));
        }
        WorldNative.reply(
                player,
                Component.translatable(
                        chunkEnabled ? "mhera.world.chunk_selected" : "mhera.world.chunk_off",
                        (worldPosition.getX() >> 4) + ticketX,
                        (worldPosition.getZ() >> 4) + ticketZ));
        setChanged();
    }

    boolean loadChunks(ServerLevel level) {
        if (!chunkEnabled || level.hasNeighborSignal(worldPosition) || !pay(8)) {
            releaseChunks(level);
            return false;
        }
        int x = worldPosition.getX() >> 4;
        int z = worldPosition.getZ() >> 4;
        if (hostTicket == null) {
            hostTicket = new net.minecraft.world.level.ChunkPos(x, z);
            WorldChunkTickets.hold(level, hostTicket);
        }
        var requested = new net.minecraft.world.level.ChunkPos(x + ticketX, z + ticketZ);
        if (!requested.equals(targetTicket)) {
            if (targetTicket != null && !targetTicket.equals(hostTicket))
                WorldChunkTickets.release(level, targetTicket);
            targetTicket = requested;
            if (!targetTicket.equals(hostTicket)) WorldChunkTickets.hold(level, targetTicket);
        }
        return true;
    }

    private void releaseChunks(ServerLevel level) {
        releaseChunks(level, true);
    }

    private void releaseChunks(ServerLevel level, boolean unforce) {
        if (targetTicket != null && !targetTicket.equals(hostTicket))
            WorldChunkTickets.release(level, targetTicket, unforce);
        if (hostTicket != null) WorldChunkTickets.release(level, hostTicket, unforce);
        targetTicket = null;
        hostTicket = null;
    }

    private boolean cropWork(ServerLevel level, long time) {
        if (energy < 1 || Math.floorMod(time, 4) != 0) return false;
        boolean changed = false;
        for (int step = 0; step < 12; step++) {
            int next = cursor++ % 243;
            BlockPos pos = worldPosition.offset(next % 9 - 4, next / 81 - 1, next / 9 % 9 - 4);
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof CropPlot crop))
                continue;
            boolean worked =
                    kind == WorldMachineBlock.Kind.CROP_HARVESTER
                            ? harvest(level, crop)
                            : cultivate(level, crop);
            changed |= worked;
            if (energy < 1) break;
        }
        cursor %= 243;
        return changed;
    }

    private boolean harvest(ServerLevel level, CropPlot crop) {
        if (!crop.ripe() || crop.species() == CropSpecies.WEED || energy < 31) return false;
        var stack = crop.harvestOutput();
        if (stack.isEmpty() || !inventory.store(List.of(stack))) return false;
        crop.harvest(level);
        pay(31);
        return true;
    }

    private boolean cultivate(ServerLevel level, CropPlot crop) {
        boolean work = false;
        var species = crop.species();
        boolean isWeed = species == CropSpecies.WEED;
        if (CropMatronLogic.shouldNourish(species != null, isWeed)) {
            if (crop.nutrients < CropMatronLogic.NUTRIENT_THRESHOLD
                    && energy >= CropMatronLogic.ACTION_ENERGY_EU) {
                int solidSlot = findFertilizerSlot();
                var mode =
                        CropMatronLogic.selectFertilizerMode(
                                fertilizerSlurry, solidSlot >= 0, water);
                if (mode == CropMatronLogic.FertilizerMode.SLURRY) {
                    fertilizerSlurry -= CropMatronLogic.FERTILIZER_SLURRY_COST_MB;
                    pay(CropMatronLogic.ACTION_ENERGY_EU);
                    crop.nutrients = Math.min(200, crop.nutrients + 100);
                    work = true;
                } else if (mode == CropMatronLogic.FertilizerMode.SOLID_AND_WATER) {
                    inventory.removeItem(solidSlot, 1);
                    water -= CropMatronLogic.SOLID_FERTILIZER_WATER_COST_MB;
                    pay(CropMatronLogic.ACTION_ENERGY_EU);
                    crop.nutrients = Math.min(200, crop.nutrients + 100);
                    work = true;
                }
            }
            if (crop.hydration < CropMatronLogic.HYDRATION_THRESHOLD
                    && energy >= CropMatronLogic.ACTION_ENERGY_EU
                    && water >= CropMatronLogic.HYDRATION_WATER_COST_MB) {
                water -= CropMatronLogic.HYDRATION_WATER_COST_MB;
                pay(CropMatronLogic.ACTION_ENERGY_EU);
                crop.hydration = Math.min(200, crop.hydration + 200);
                work = true;
            }
        }
        boolean replacedPlot = false;
        if (CropMatronLogic.shouldApplyHerbicide(isWeed, crop.protection)
                && energy >= CropMatronLogic.ACTION_ENERGY_EU
                && consumeHerbicide()) {
            pay(CropMatronLogic.ACTION_ENERGY_EU);
            BlockPos cropPos = crop.getBlockPos();
            if (crop.clearWeed(level)) {
                replacedPlot = true;
                if (level.getBlockEntity(cropPos) instanceof CropPlot refreshed) {
                    refreshed.protection = CropMatronLogic.APPLIED_PROTECTION;
                    refreshed.setChanged();
                }
            } else {
                crop.protection = CropMatronLogic.APPLIED_PROTECTION;
            }
            work = true;
        }
        if (work && !replacedPlot) crop.setChanged();
        return work;
    }

    private int findFertilizerSlot() {
        for (int slot : FERTILIZER_SLOTS) {
            if (WorldInventory.isFertilizer(inventory.getItem(slot))) return slot;
        }
        return -1;
    }

    private boolean consumeHerbicide() {
        if (!CropMatronLogic.canApplyHerbicide(herbicideKind, herbicide)) return false;
        herbicide -= herbicideKind.costMb();
        if (herbicide <= 0) {
            herbicide = 0;
            herbicideKind = HerbicideKind.NONE;
        }
        setChanged();
        return true;
    }

    private void drawMatronFluids(ServerLevel level) {
        for (int slot = 9; slot < 13; slot++) {
            var upgrade = inventory.getItem(slot);
            if (!inventory.has(slot, "mhera:fluid_pulling_upgrade")) continue;
            int limit =
                    100
                            * com.machinera.mhera.content.ProcessingUpgrades.transferLimit(
                                    upgrade.getCount());
            for (Direction face : MachineAutomation.faces(upgrade)) {
                if (!MachineAccess.allowsUpgrade(this, face, false, true)) continue;
                var source = worldPosition.relative(face);
                if (worldPosition.equals(source)) continue;
                fillWater(
                        WorldFluidAccess.drain(
                                level,
                                source,
                                face.getOpposite(),
                                CropMatronLogic.WATER_ID,
                                Math.min(limit, CropMatronLogic.TANK_CAPACITY_MB - water)),
                        true);
                fillFertilizerSlurry(
                        WorldFluidAccess.drain(
                                level,
                                source,
                                face.getOpposite(),
                                CropMatronLogic.FERTILIZER_SLURRY_ID,
                                Math.min(
                                        limit,
                                        CropMatronLogic.TANK_CAPACITY_MB - fertilizerSlurry)),
                        true);
                int herbicideRoom = CropMatronLogic.TANK_CAPACITY_MB - herbicide;
                if (herbicideRoom > 0) {
                    if (herbicideKind == HerbicideKind.SODIUM_CHLORATE
                            || herbicideKind == HerbicideKind.NONE) {
                        int pulled =
                                WorldFluidAccess.drain(
                                        level,
                                        source,
                                        face.getOpposite(),
                                        CropMatronLogic.SODIUM_CHLORATE_ID,
                                        Math.min(limit, herbicideRoom));
                        if (pulled > 0) {
                            fillHerbicide(HerbicideKind.SODIUM_CHLORATE, pulled, true);
                            continue;
                        }
                    }
                    if (herbicideKind == HerbicideKind.ORGANIC_HERBICIDE
                            || herbicideKind == HerbicideKind.NONE) {
                        int pulled =
                                WorldFluidAccess.drain(
                                        level,
                                        source,
                                        face.getOpposite(),
                                        CropMatronLogic.ORGANIC_HERBICIDE_ID,
                                        Math.min(limit, herbicideRoom));
                        if (pulled > 0) {
                            fillHerbicide(HerbicideKind.ORGANIC_HERBICIDE, pulled, true);
                        }
                    }
                }
            }
        }
    }

    private void refillFromBuckets() {
        if (water <= CropMatronLogic.TANK_CAPACITY_MB - 1000) {
            if (replaceMatching(1, WorldInventory::isWaterBucket, new ItemStack(Items.BUCKET))
                    || replaceContainer(
                            1,
                            "mhera:water_cell",
                            TransportPlatform.emptyUniversalCell(inventory.getItem(1)))) {
                water += 1000;
                setChanged();
            }
        }
        if (fertilizerSlurry <= CropMatronLogic.TANK_CAPACITY_MB - 1000) {
            if (replaceMatching(
                            13,
                            WorldInventory::isFertilizerSlurryBucket,
                            new ItemStack(Items.BUCKET))
                    || replaceContainer(
                            13,
                            "mhera:fertilizer_slurry_cell",
                            TransportPlatform.emptyUniversalCell(inventory.getItem(13)))) {
                fertilizerSlurry += 1000;
                setChanged();
            }
        }
        if (herbicide <= CropMatronLogic.TANK_CAPACITY_MB - 1000) {
            var stack = inventory.getItem(2);
            var incoming = WorldInventory.herbicideKindOf(stack);
            if (incoming != HerbicideKind.NONE
                    && (herbicideKind == HerbicideKind.NONE || herbicideKind == incoming)) {
                ItemStack remainder =
                        WorldInventory.isHerbicideBucket(stack)
                                ? new ItemStack(Items.BUCKET)
                                : TransportPlatform.emptyUniversalCell(stack);
                if (inventory.store(List.of(remainder))) {
                    inventory.removeItem(2, 1);
                    herbicide += 1000;
                    herbicideKind = incoming;
                    setChanged();
                }
            }
        }
    }

    private boolean replaceMatching(
            int slot, java.util.function.Predicate<ItemStack> match, ItemStack result) {
        if (!match.test(inventory.getItem(slot)) || !inventory.store(List.of(result))) return false;
        inventory.removeItem(slot, 1);
        return true;
    }

    private boolean replaceContainer(int slot, String used, ItemStack result) {
        if (!inventory.has(slot, used) || !inventory.store(List.of(result))) return false;
        inventory.removeItem(slot, 1);
        return true;
    }

    int water() {
        return water;
    }

    int fertilizerSlurry() {
        return fertilizerSlurry;
    }

    int herbicide() {
        return herbicide;
    }

    HerbicideKind herbicideKind() {
        return herbicide > 0 ? herbicideKind : HerbicideKind.NONE;
    }

    void setMatronTanks(int waterMb, int slurryMb, int herbicideMb, HerbicideKind kind) {
        water = Math.max(0, Math.min(CropMatronLogic.TANK_CAPACITY_MB, waterMb));
        fertilizerSlurry = Math.max(0, Math.min(CropMatronLogic.TANK_CAPACITY_MB, slurryMb));
        herbicide = Math.max(0, Math.min(CropMatronLogic.TANK_CAPACITY_MB, herbicideMb));
        herbicideKind = herbicide > 0 && kind != null ? kind : HerbicideKind.NONE;
    }

    int fillWater(int offered, boolean commit) {
        if (kind != WorldMachineBlock.Kind.CROPMATRON || offered <= 0) return 0;
        int accepted = Math.min(offered, CropMatronLogic.TANK_CAPACITY_MB - water);
        if (commit && accepted > 0) {
            water += accepted;
            setChanged();
        }
        return accepted;
    }

    int fillFertilizerSlurry(int offered, boolean commit) {
        if (kind != WorldMachineBlock.Kind.CROPMATRON || offered <= 0) return 0;
        int accepted = Math.min(offered, CropMatronLogic.TANK_CAPACITY_MB - fertilizerSlurry);
        if (commit && accepted > 0) {
            fertilizerSlurry += accepted;
            setChanged();
        }
        return accepted;
    }

    int fillHerbicide(HerbicideKind incoming, int offered, boolean commit) {
        if (kind != WorldMachineBlock.Kind.CROPMATRON
                || incoming == null
                || incoming == HerbicideKind.NONE
                || offered <= 0) return 0;
        if (herbicide > 0 && herbicideKind != incoming) return 0;
        int accepted = Math.min(offered, CropMatronLogic.TANK_CAPACITY_MB - herbicide);
        if (commit && accepted > 0) {
            herbicide += accepted;
            herbicideKind = incoming;
            setChanged();
        }
        return accepted;
    }

    @Override
    public List<FluidContents> fluidContents() {
        if (kind != WorldMachineBlock.Kind.CROPMATRON) return List.of();
        var list = new ArrayList<FluidContents>(3);
        if (water > 0) {
            list.add(
                    new FluidContents(
                            WorkshopPlatform.previewFluid(
                                    WorkshopPlatform.previewFluidId(CropMatronLogic.WATER_ID)),
                            water,
                            CropMatronLogic.TANK_CAPACITY_MB));
        }
        if (fertilizerSlurry > 0) {
            list.add(
                    new FluidContents(
                            WorkshopPlatform.previewFluid(
                                    WorkshopPlatform.previewFluidId(
                                            CropMatronLogic.FERTILIZER_SLURRY_ID)),
                            fertilizerSlurry,
                            CropMatronLogic.TANK_CAPACITY_MB));
        }
        if (herbicide > 0 && herbicideKind != HerbicideKind.NONE) {
            list.add(
                    new FluidContents(
                            WorkshopPlatform.previewFluid(
                                    WorkshopPlatform.previewFluidId(herbicideKind.fluidId())),
                            herbicide,
                            CropMatronLogic.TANK_CAPACITY_MB));
        }
        return list;
    }

    @Override
    public EuBuffer.Reading bufferedEu() {
        return new EuBuffer.Reading(storedEnergy(), kind.packet > 0 ? capacity() : 0);
    }

    double storedEnergy() {
        return energy;
    }

    boolean canPay(double cost) {
        return energy >= cost;
    }

    boolean pay(double cost) {
        if (!canPay(cost)) return false;
        energy -= cost;
        setChanged();
        return true;
    }

    private double capacity() {
        return kind.packet <= 32 ? 10_000 : 60_000;
    }

    int itemTier() {
        return kind.packet <= 32 ? 1 : kind.packet <= 128 ? 2 : 3;
    }

    @Override
    public Ports energyPorts() {
        return INPUT;
    }

    @Override
    public double packetLimit() {
        return kind.packet;
    }

    @Override
    public double receive(double offered) {
        if (kind.packet == 0) return 0;
        if (!Double.isFinite(offered) || offered <= 0) return 0;
        double accepted = Math.min(offered, capacity() - energy);
        if (accepted > 0) {
            energy += accepted;
            setChanged();
        }
        return accepted;
    }

    @Override
    public boolean ranThisTick(ServerLevel level) {
        return !isRemoved() && lastTick == level.getGameTime();
    }

    @Override
    public void setRemoved() {
        unlink(true);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        unlink(false);
        super.onChunkUnloaded();
    }

    private void unlink(boolean unforceChunks) {
        if (getLevel() instanceof ServerLevel level) releaseChunks(level, unforceChunks);
        if (attached) {
            WorldEnergy.disconnect(this);
            attached = false;
        }
        lastTick = Long.MIN_VALUE;
    }

    @Override
    WorldInventory savedInventory() {
        return inventory;
    }

    @Override
    void writeFields(BiConsumer<String, Double> state) {
        number(state, "eu", energy);
        number(state, "water", water);
        number(state, "fertilizer_slurry", fertilizerSlurry);
        number(state, "herbicide", herbicide);
        number(state, "herbicide_kind", herbicide > 0 ? herbicideKind.code() : 0);
        number(state, "target", cursor);
        number(state, "pipe_depth", pipeDepth);
        number(state, "scan_depth", scanDepth);
        number(state, "blacklist", blacklist ? 1 : 0);
        number(state, "withdrawing", withdrawing ? 1 : 0);
        if (kind == WorldMachineBlock.Kind.CHUNK_LOADER) {
            number(state, "chunk_x", ticketX + 5);
            number(state, "chunk_z", ticketZ + 5);
            number(state, "chunk_disabled", chunkEnabled ? 0 : 1);
        }
    }

    @Override
    void readFields(ToDoubleFunction<String> state) {
        double saved = state.applyAsDouble("eu");
        energy = Double.isFinite(saved) ? Math.max(0, Math.min(capacity(), saved)) : 0;
        water = Math.min(CropMatronLogic.TANK_CAPACITY_MB, integer(state, "water"));
        fertilizerSlurry =
                Math.min(CropMatronLogic.TANK_CAPACITY_MB, integer(state, "fertilizer_slurry"));
        herbicide = Math.min(CropMatronLogic.TANK_CAPACITY_MB, integer(state, "herbicide"));
        herbicideKind =
                herbicide > 0
                        ? HerbicideKind.byCode(integer(state, "herbicide_kind"))
                        : HerbicideKind.NONE;
        if (herbicideKind == HerbicideKind.NONE) {
            herbicide = 0;
        }
        cursor = Math.min(100000, integer(state, "target"));
        pipeDepth = Math.min(2048, integer(state, "pipe_depth"));
        scanDepth = Math.max(1, Math.min(2048, integer(state, "scan_depth")));
        blacklist = integer(state, "blacklist") != 0;
        withdrawing = integer(state, "withdrawing") != 0;
        if (state.applyAsDouble("chunk_x") > 0) {
            ticketX = Math.max(-4, Math.min(4, integer(state, "chunk_x") - 5));
            ticketZ = Math.max(-4, Math.min(4, integer(state, "chunk_z") - 5));
        }
        chunkEnabled = integer(state, "chunk_disabled") == 0;
    }
}
