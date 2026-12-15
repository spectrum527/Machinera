package com.machinera.mhera.industrial;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.content.ChemicalOutputRouting;
import com.machinera.mhera.content.ChemicalPoolLogic;
import com.machinera.mhera.content.ChemicalPoolLogic.ItemView;
import com.machinera.mhera.content.ChemicalPoolLogic.MatchResult;
import com.machinera.mhera.content.ChemicalPoolLogic.TankView;
import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.content.HeatTier;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.logistics.FluidContents;
import com.machinera.mhera.logistics.FluidContentsProvider;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import com.machinera.mhera.power.EuBuffer;
import com.machinera.mhera.power.PowerOutputProvider;
import com.machinera.mhera.power.WorldEnergy;
import com.machinera.mhera.power.WorldPowerPort;
import com.machinera.mhera.world.MachineAutomation;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BlockEntity driving the Chemical Reaction Pool: up to 3 input + 3 output fluid tanks, up to 6
 * input + 6 output item slots, 1 or 2 independent reaction channels, Magnetizer-driven wireless
 * magnetic stirring, and per-face fine-grained fluid/item output routing.
 */
public final class ChemicalPoolNode extends ChemicalPoolSaveBase
        implements com.machinera.mhera.access.MachineAccessTarget,
                WorldPowerPort,
                FluidContentsProvider,
                PowerOutputProvider,
                EuBuffer,
                MenuProvider {
    private static final Set<Face> ALL_FACES = Set.copyOf(EnumSet.allOf(Face.class));
    private static final Ports SINK_PORTS = new Ports(ALL_FACES, Set.of(), false);
    private static final int AUTO_PUSH_FLUID_BASE = 250;
    private static final int AUTO_PUSH_ITEM_BASE = 4;

    final ChemicalPoolInventory inventory = new ChemicalPoolInventory(this);
    final WorkshopNode.Tank[] inputTanks =
            new WorkshopNode.Tank[ChemicalPoolLogic.EXPANDED_FLUID_SLOTS];
    final WorkshopNode.Tank[] outputTanks =
            new WorkshopNode.Tank[ChemicalPoolLogic.EXPANDED_FLUID_SLOTS];
    final Channel[] channels = new Channel[] {new Channel(), new Channel()};
    final ChemicalOutputRouting routing = new ChemicalOutputRouting();

    double energy;
    int magneticDepth;
    HeatTier activeHeatTier = HeatTier.NONE;
    long activeEuPerTick;
    private long lastServerTick = Long.MIN_VALUE;
    private boolean lastHadItemTray;
    private boolean lastHadRapidReaction;

    static final class Channel {
        boolean enabled = true;
        String selectedRecipeId = "";
        String activeRecipeId = "";
        int progress;
        int duration;
    }

    /** Constructs the placed Chemical Reaction Pool state. */
    public ChemicalPoolNode(BlockPos pos, BlockState state) {
        super(ChemicalPoolPlatform.type(), pos, state);
        for (int i = 0; i < ChemicalPoolLogic.EXPANDED_FLUID_SLOTS; i++) {
            inputTanks[i] = new WorkshopNode.Tank(ChemicalPoolLogic.TANK_CAPACITY_MB);
            outputTanks[i] = new WorkshopNode.Tank(ChemicalPoolLogic.TANK_CAPACITY_MB);
        }
    }

    @Override
    public java.util.OptionalDouble displayedEuOutput(ServerLevel level) {
        return java.util.OptionalDouble.empty();
    }

    boolean hasFluidExpansion() {
        return inventory.hasDedicatedUpgrade(ChemicalPoolLogic.FLUID_TANK_EXPANSION_UPGRADE);
    }

    boolean hasItemTray() {
        return inventory.hasDedicatedUpgrade(ChemicalPoolLogic.ITEM_TRAY_UPGRADE);
    }

    boolean hasRapidReaction() {
        return inventory.hasDedicatedUpgrade(ChemicalPoolLogic.RAPID_REACTION_UPGRADE);
    }

    boolean hasMagneticStirring() {
        return inventory.hasDedicatedUpgrade(ChemicalPoolLogic.MAGNETIC_STIRRING_UPGRADE);
    }

    int activeFluidSlots() {
        return ChemicalPoolLogic.activeFluidSlots(hasFluidExpansion());
    }

    int activeItemSlots() {
        return ChemicalPoolLogic.activeItemSlots(hasItemTray());
    }

    int activeChannelCount() {
        return ChemicalPoolLogic.activeChannels(hasRapidReaction());
    }

    boolean canRemoveFluidExpansion() {
        return ChemicalPoolLogic.canRemoveFluidExpansion(
                inputTanks[2].amount, outputTanks[2].amount);
    }

    ProcessingUpgrades generalUpgrades() {
        return MachineAutomation.installed(generalUpgradeStacks());
    }

    private List<ItemStack> generalUpgradeStacks() {
        return List.of(
                inventory.getItem(ChemicalPoolInventory.GENERAL_START),
                inventory.getItem(ChemicalPoolInventory.GENERAL_START + 1),
                inventory.getItem(ChemicalPoolInventory.GENERAL_START + 2),
                inventory.getItem(ChemicalPoolInventory.GENERAL_START + 3));
    }

    boolean isHeated() {
        return getBlockState().getBlock() instanceof ChemicalPoolBlock block && block.heated;
    }

    int energyTier() {
        var upgrades = generalUpgrades();
        int base = ChemicalPoolLogic.baseTier(isHeated());
        int tier = base + upgrades.transformers();
        if (!upgrades.modifierCounts().isEmpty()) {
            tier = 1;
            for (int i = 0; i < activeChannelCount(); i++) {
                tier = Math.max(tier, laneStats(channels[i], upgrades, true).tier());
            }
        }
        return Math.min(5, tier);
    }

    @Override
    public long maxReceive() {
        long power = 0;
        for (int i = 0; i < activeChannelCount(); i++) power += plannedBase(channels[i]);
        return generalUpgrades().inputLimit(power);
    }

    private ChemicalReactionRecipe plannedRecipe(Channel lane) {
        return ChemicalReactionRecipes.byId(
                lane.activeRecipeId.isEmpty() ? lane.selectedRecipeId : lane.activeRecipeId);
    }

    private int plannedBase(Channel lane) {
        var recipe = plannedRecipe(lane);
        return recipe == null ? (isHeated() ? 416 : 64) : recipe.effectiveEnergyPerTick();
    }

    private ProcessingUpgrades.Stats laneStats(
            Channel lane, ProcessingUpgrades upgrades, boolean modified) {
        var recipe = plannedRecipe(lane);
        int duration = recipe == null ? 100 : recipe.duration();
        int power = recipe == null ? (isHeated() ? 416 : 64) : recipe.effectiveEnergyPerTick();
        int reserve = ChemicalPoolLogic.baseCapacity(isHeated());
        int tier = ChemicalPoolLogic.baseTier(isHeated());
        return modified
                ? upgrades.installedStats(duration, power, reserve, tier)
                : upgrades.stats(duration, power, reserve, tier);
    }

    double energyCapacity() {
        var upgrades = generalUpgrades();
        long base = ChemicalPoolLogic.baseCapacity(isHeated()) + 40_000L * upgrades.storage();
        long cap = 0;
        for (int i = 0; i < activeChannelCount(); i++) {
            var stats = laneStats(channels[i], upgrades, true);
            if (!stats.operable()) continue;
            // Pools have a fixed buffer. Only apply the modifier's change to that buffer.
            long delta =
                    upgrades.modifierCounts().isEmpty()
                            ? 0L
                            : (long) stats.capacity()
                                    - laneStats(channels[i], upgrades, false).capacity();
            cap = Math.max(cap, Math.max(base + delta, stats.energyPerTick()));
        }
        return Math.max(cap == 0 ? base : cap, energy);
    }

    int relativeFace(Direction worldSide) {
        if (worldSide == null) return -1;
        var front = MachineAccess.front(this);
        for (int f = 0; f < ChemicalOutputRouting.FACE_COUNT; f++) {
            if (MachineAccess.worldSide(front, f) == worldSide) return f;
        }
        return -1;
    }

    void onInventoryChanged() {
        boolean trayNow = hasItemTray();
        if (lastHadItemTray && !trayNow && level instanceof ServerLevel server) {
            ejectOverflowItems(server, null);
        }
        lastHadItemTray = trayNow;
        boolean rapidNow = hasRapidReaction();
        if (lastHadRapidReaction && !rapidNow) {
            channels[1].progress = 0;
            channels[1].duration = 0;
            channels[1].activeRecipeId = "";
        }
        lastHadRapidReaction = rapidNow;
        setChanged();
    }

    void ejectOverflowItems(ServerLevel server, Player receiver) {
        int[] extraSlots = {4, 5, 10, 11};
        for (int slot : extraSlots) {
            var stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            inventory.setItem(slot, ItemStack.EMPTY);
            if (receiver != null) {
                if (!receiver.getInventory().add(stack) && !stack.isEmpty()) {
                    Block.popResource(server, worldPosition, stack);
                }
            } else {
                Block.popResource(server, worldPosition, stack);
            }
        }
    }

    void restoreUpgradeFlags() {
        lastHadItemTray = hasItemTray();
        lastHadRapidReaction = hasRapidReaction();
    }

    void syncToClients() {
        setChanged();
        if (level instanceof ServerLevel server) {
            var state = getBlockState();
            server.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    void tick(ServerLevel level) {
        lastServerTick = level.getGameTime();
        servicePowerItem();
        if (!hasRapidReaction() && channels[1].progress > 0) {
            channels[1].progress = 0;
            channels[1].duration = 0;
            channels[1].activeRecipeId = "";
            setChanged();
        }
        if (!hasItemTray()) {
            for (int slot : new int[] {4, 5, 10, 11}) {
                if (!inventory.getItem(slot).isEmpty()) {
                    ejectOverflowItems(level, null);
                    break;
                }
            }
        }

        // Evaluate magnetic stirring availability (powered Magnetizer 1..5 blocks directly below).
        PowerNode magnetizer = findPoweredMagnetizer(level);
        int newDepth =
                magnetizer == null ? 0 : worldPosition.getY() - magnetizer.getBlockPos().getY();
        if (newDepth != magneticDepth) {
            magneticDepth = newDepth;
        }

        boolean heated = isHeated();
        int baseCap = ChemicalPoolLogic.baseCapacity(heated);
        int baseTier = ChemicalPoolLogic.baseTier(heated);
        var upgrades = generalUpgrades();
        int channelCount = activeChannelCount();
        ChemicalReactionRecipe[] plannedRecipes = new ChemicalReactionRecipe[2];
        ProcessingUpgrades.Stats[] plannedStats = new ProcessingUpgrades.Stats[2];
        int[] plannedHeatOnlyCost = new int[2];
        boolean[] ready = new boolean[2];

        for (int lane = 0; lane < channelCount; lane++) {
            var ch = channels[lane];
            if (!ch.enabled) {
                ch.progress = 0;
                ch.activeRecipeId = "";
                continue;
            }
            var recipe = resolveRecipeForChannel(ch);
            if (recipe == null) {
                ch.progress = 0;
                ch.activeRecipeId = "";
                continue;
            }
            var match = evaluateMatch(recipe);
            if (!match.ready()) {
                ch.progress = 0;
                ch.activeRecipeId = "";
                continue;
            }
            if (!recipe.id().equals(ch.activeRecipeId)) {
                ch.progress = 0;
                ch.activeRecipeId = recipe.id();
                setChanged();
            }
            var stats =
                    upgrades.installedStats(
                            recipe.duration(), recipe.effectiveEnergyPerTick(), baseCap, baseTier);
            if (!stats.operable()) continue;
            if (ch.duration != stats.duration()) {
                if (ch.duration > 0) {
                    ch.progress =
                            ProcessingUpgrades.progress(ch.progress, ch.duration, stats.duration());
                }
                ch.duration = stats.duration();
                setChanged();
            }
            plannedRecipes[lane] = recipe;
            plannedStats[lane] = stats;
            plannedHeatOnlyCost[lane] =
                    heated && recipe.heatTier().isHeated()
                            ? Math.min(
                                    stats.energyPerTick(),
                                    upgrades.installedStats(
                                                    recipe.duration(),
                                                    recipe.heatTier().heatingEnergyPerTick(),
                                                    baseCap,
                                                    baseTier)
                                            .energyPerTick())
                            : 0;
            ready[lane] = true;
        }

        boolean anyWorking = false;
        boolean anyReady = ready[0] || ready[1];
        long euDrawnThisTick = 0;
        HeatTier workingTier = HeatTier.NONE;
        if (anyReady) {
            boolean magneticPowered =
                    magnetizer != null
                            && magnetizer.energy >= ChemicalPoolLogic.MAGNETIZER_MAINTENANCE_EU;
            if (magneticPowered) {
                long totalHeatCost = 0;
                for (int lane = 0; lane < channelCount; lane++) {
                    if (ready[lane]) totalHeatCost += plannedHeatOnlyCost[lane];
                }
                if (energy >= totalHeatCost) {
                    // Magnetizer covers mechanical stirring; heated pool still pays heating EU/t.
                    magnetizer.energy -= ChemicalPoolLogic.MAGNETIZER_MAINTENANCE_EU;
                    magnetizer.magneticStirTick = level.getGameTime();
                    magnetizer.setChanged();
                    if (totalHeatCost > 0) {
                        energy -= totalHeatCost;
                        euDrawnThisTick += totalHeatCost;
                    }
                    for (int lane = 0; lane < channelCount; lane++) {
                        if (!ready[lane]) continue;
                        advanceChannel(lane, plannedRecipes[lane], plannedStats[lane]);
                        workingTier =
                                ChemicalPoolLogic.highestHeatTier(
                                        heated, workingTier, plannedRecipes[lane].heatTier());
                        anyWorking = true;
                    }
                } else {
                    boolean usedMagnet = false;
                    for (int lane = 0; lane < channelCount; lane++) {
                        if (!ready[lane]) continue;
                        int heatCost = plannedHeatOnlyCost[lane];
                        if (energy >= heatCost) {
                            if (!usedMagnet) {
                                magnetizer.energy -= ChemicalPoolLogic.MAGNETIZER_MAINTENANCE_EU;
                                magnetizer.magneticStirTick = level.getGameTime();
                                magnetizer.setChanged();
                                usedMagnet = true;
                            }
                            if (heatCost > 0) {
                                energy -= heatCost;
                                euDrawnThisTick += heatCost;
                            }
                            advanceChannel(lane, plannedRecipes[lane], plannedStats[lane]);
                            workingTier =
                                    ChemicalPoolLogic.highestHeatTier(
                                            heated, workingTier, plannedRecipes[lane].heatTier());
                            anyWorking = true;
                        }
                    }
                }
            } else {
                // Normal EU mode: concurrent channels sum their effective EU/t requirements.
                long totalCost = 0;
                for (int lane = 0; lane < channelCount; lane++) {
                    if (ready[lane]) totalCost += plannedStats[lane].energyPerTick();
                }
                if (energy >= totalCost) {
                    energy -= totalCost;
                    euDrawnThisTick += totalCost;
                    for (int lane = 0; lane < channelCount; lane++) {
                        if (!ready[lane]) continue;
                        advanceChannel(lane, plannedRecipes[lane], plannedStats[lane]);
                        workingTier =
                                ChemicalPoolLogic.highestHeatTier(
                                        heated, workingTier, plannedRecipes[lane].heatTier());
                        anyWorking = true;
                    }
                } else {
                    // Fallback: if buffer can afford channel 0 (or channel 1) alone, run that lane.
                    for (int lane = 0; lane < channelCount; lane++) {
                        if (!ready[lane]) continue;
                        int cost = plannedStats[lane].energyPerTick();
                        if (energy >= cost) {
                            energy -= cost;
                            euDrawnThisTick += cost;
                            advanceChannel(lane, plannedRecipes[lane], plannedStats[lane]);
                            workingTier =
                                    ChemicalPoolLogic.highestHeatTier(
                                            heated, workingTier, plannedRecipes[lane].heatTier());
                            anyWorking = true;
                        }
                    }
                }
            }
        }

        if (!anyWorking && heated) {
            for (int lane = 0; lane < channelCount; lane++) {
                var ch = channels[lane];
                if (!ch.enabled || ch.selectedRecipeId.isEmpty()) continue;
                var selected = ChemicalReactionRecipes.byId(ch.selectedRecipeId);
                if (selected != null && selected.isHeated()) {
                    workingTier =
                            ChemicalPoolLogic.highestHeatTier(
                                    true, workingTier, selected.heatTier());
                }
            }
        }
        activeHeatTier = workingTier;
        activeEuPerTick = euDrawnThisTick;

        tickAutomation(level);
        setActive(level, anyWorking);
    }

    private void advanceChannel(
            int lane, ChemicalReactionRecipe recipe, ProcessingUpgrades.Stats stats) {
        var ch = channels[lane];
        ch.progress++;
        if (ch.progress >= stats.duration()) {
            int ops = Math.min(8192, stats.operations());
            for (int op = 0; op < ops; op++) {
                var match = evaluateMatch(recipe);
                if (!match.ready()) break;
                commitMatch(match);
            }
            ch.progress = 0;
        }
        setChanged();
    }

    private PowerNode findPoweredMagnetizer(ServerLevel level) {
        if (!hasMagneticStirring()) return null;
        for (int depth = ChemicalPoolLogic.MAGNETIZER_MIN_DEPTH;
                depth <= ChemicalPoolLogic.MAGNETIZER_MAX_DEPTH;
                depth++) {
            var pos = worldPosition.below(depth);
            if (!level.hasChunkAt(pos)) continue;
            if (level.getBlockEntity(pos) instanceof PowerNode power
                    && power.kind == PowerKind.MAGNETIZER
                    && power.energy >= ChemicalPoolLogic.MAGNETIZER_MAINTENANCE_EU) {
                return power;
            }
        }
        return null;
    }

    private void servicePowerItem() {
        var stack = inventory.getItem(ChemicalPoolInventory.POWER_SLOT);
        if (stack.isEmpty()) return;
        com.machinera.mhera.power.FeTransfer.discharge(this, stack, maxReceive());
    }

    private ChemicalReactionRecipe resolveRecipeForChannel(Channel channel) {
        boolean heated = isHeated();
        if (!channel.selectedRecipeId.isEmpty()) {
            var selected = ChemicalReactionRecipes.byId(channel.selectedRecipeId);
            return selected != null && selected.isHeated() == heated ? selected : null;
        }
        for (var candidate : ChemicalReactionRecipes.all(heated)) {
            if (evaluateMatch(candidate).ready()) {
                return candidate;
            }
        }
        return null;
    }

    MatchResult evaluateMatch(ChemicalReactionRecipe recipe) {
        int fluidSlots = activeFluidSlots();
        int itemSlots = activeItemSlots();
        var inTanks = new ArrayList<TankView>(fluidSlots);
        var outTanks = new ArrayList<TankView>(fluidSlots);
        for (int i = 0; i < fluidSlots; i++) {
            inTanks.add(
                    new TankView(inputTanks[i].id, inputTanks[i].amount, inputTanks[i].capacity));
            outTanks.add(
                    new TankView(
                            outputTanks[i].id, outputTanks[i].amount, outputTanks[i].capacity));
        }
        var inItems = new ArrayList<ItemView>(itemSlots);
        var outItems = new ArrayList<ItemView>(itemSlots);
        for (int i = 0; i < itemSlots; i++) {
            inItems.add(itemView(inventory.getItem(ChemicalPoolInventory.INPUT_START + i)));
            outItems.add(itemView(inventory.getItem(ChemicalPoolInventory.OUTPUT_START + i)));
        }
        return ChemicalPoolLogic.match(
                recipe,
                fluidSlots,
                itemSlots,
                inTanks,
                outTanks,
                inItems,
                outItems,
                WorkshopThermal::matchesCanonical,
                (slotIdx, tag) ->
                        matchesInputTag(
                                inventory.getItem(ChemicalPoolInventory.INPUT_START + slotIdx),
                                tag),
                this::outputLimit);
    }

    private int outputLimit(int index, String id) {
        var product = WorkshopPlatform.stack(id, 1);
        if (product.isEmpty()) return 0;
        int slot = ChemicalPoolInventory.OUTPUT_START + index;
        var existing = inventory.getItem(slot);
        if (!existing.isEmpty() && !WorkshopPlatform.sameItem(existing, product)) return 0;
        return Math.min(inventory.getMaxStackSize(), inventory.automationLimit(slot, product));
    }

    private ItemView itemView(ItemStack stack) {
        if (stack.isEmpty()) return new ItemView("", 0, inventory.getMaxStackSize());
        return new ItemView(
                WorkshopPlatform.itemId(stack), stack.getCount(), stack.getMaxStackSize());
    }

    private static boolean matchesInputTag(ItemStack stack, String tag) {
        if (stack.isEmpty()) return false;
        return WorkshopPlatform.tagged(stack, tag)
                || WorkshopPlatform.knownTagMember(tag, WorkshopPlatform.itemId(stack));
    }

    private void commitMatch(MatchResult match) {
        for (var debit : match.fluidDebits()) {
            inputTanks[debit.tankIndex()].drain(debit.amountMb(), false);
        }
        for (var debit : match.itemDebits()) {
            inventory.removeItem(
                    ChemicalPoolInventory.INPUT_START + debit.slotIndex(), debit.count());
        }
        for (var credit : match.fluidCredits()) {
            outputTanks[credit.tankIndex()].fill(credit.fluidId(), credit.amountMb(), false);
        }
        for (var credit : match.itemCredits()) {
            int slot = ChemicalPoolInventory.OUTPUT_START + credit.slotIndex();
            var existing = inventory.getItem(slot);
            if (existing.isEmpty()) {
                inventory.setItem(slot, WorkshopPlatform.stack(credit.itemId(), credit.count()));
            } else {
                existing.grow(credit.count());
            }
        }
        setChanged();
    }

    private void tickAutomation(ServerLevel level) {
        var installed = generalUpgradeStacks();
        int activeItems = activeItemSlots();
        int activeFluids = activeFluidSlots();
        long tick = level.getGameTime();
        var front = MachineAccess.front(this);

        // Compute max ejector bonus rates from installed general upgrades.
        int itemEjectorBoost = 0;
        int fluidEjectorBoost = 0;
        for (var upgrade : installed) {
            if (upgrade.isEmpty()) continue;
            String id = WorkshopPlatform.itemId(upgrade);
            if (id.equals("mhera:ejector_upgrade") || id.equals("mhera:advanced_ejector_upgrade")) {
                itemEjectorBoost =
                        Math.max(
                                itemEjectorBoost,
                                ProcessingUpgrades.transferLimit(upgrade.getCount()));
                pushItemsByUpgrade(level, upgrade, activeItems);
            } else if (id.equals("mhera:pulling_upgrade")
                    || id.equals("mhera:advanced_pulling_upgrade")) {
                int inputSlot =
                        ChemicalPoolInventory.INPUT_START + Math.floorMod(tick, activeItems);
                MachineAutomation.transfer(
                        level,
                        worldPosition,
                        inventory,
                        inputSlot,
                        -1,
                        List.of(upgrade),
                        incoming ->
                                !incoming.isEmpty()
                                        && !PowerPlatform.canDischarge(incoming, energyTier()));
            } else if (id.equals("mhera:fluid_ejector_upgrade")) {
                int rate =
                        Math.min(1000, 100 * ProcessingUpgrades.transferLimit(upgrade.getCount()));
                fluidEjectorBoost = Math.max(fluidEjectorBoost, rate);
                pushFluidsByUpgrade(level, upgrade, rate, activeFluids);
            } else if (id.equals("mhera:fluid_pulling_upgrade")) {
                int rate =
                        Math.min(1000, 100 * ProcessingUpgrades.transferLimit(upgrade.getCount()));
                pullFluidsByUpgrade(level, upgrade, rate, activeFluids);
            }
        }

        // Built-in per-face Auto-Output routing push (respects whitelists & MachineAccess).
        boolean pushItemsThisTick = itemEjectorBoost > 0 || (tick & 3L) == 0;
        int fluidRate = Math.max(AUTO_PUSH_FLUID_BASE, fluidEjectorBoost);
        int itemRate = Math.max(AUTO_PUSH_ITEM_BASE, itemEjectorBoost);
        for (int relFace = 0; relFace < ChemicalOutputRouting.FACE_COUNT; relFace++) {
            if (!routing.isAutoOutput(relFace)) continue;
            Direction worldSide = MachineAccess.worldSide(front, relFace);
            boolean fluids =
                    MachineAccess.permits(this, worldSide, MachineAccess.Channel.FLUID, false);
            BlockPos neighbor = worldPosition.relative(worldSide);
            if (!level.hasChunkAt(neighbor)) continue;

            // Push matching output fluids
            for (int t = 0; fluids && t < activeFluids; t++) {
                var tank = outputTanks[t];
                if (tank.amount <= 0) continue;
                if (!routing.allowsFluidOutput(
                        relFace, tank.id, WorkshopThermal::matchesCanonical)) {
                    continue;
                }
                int pushed =
                        WorkshopPlatform.pushFluid(
                                level,
                                neighbor,
                                worldSide.getOpposite(),
                                tank.id,
                                Math.min(fluidRate, tank.amount));
                if (pushed > 0) {
                    tank.drain(pushed, false);
                    setChanged();
                }
            }

            // Push matching output items
            if (pushItemsThisTick && MachineAccess.allowsOutput(this, worldSide)) {
                int budget = itemRate;
                for (int i = 0; i < activeItems && budget > 0; i++) {
                    int slot = ChemicalPoolInventory.OUTPUT_START + i;
                    var stack = inventory.getItem(slot);
                    if (stack.isEmpty()) continue;
                    if (!routing.allowsItemOutput(relFace, WorkshopPlatform.itemId(stack)))
                        continue;
                    var offer = stack.copy();
                    offer.setCount(Math.min(stack.getCount(), budget));
                    int moved =
                            MachineAutomation.pushItem(
                                    level, neighbor, worldSide.getOpposite(), offer);
                    if (moved > 0) {
                        inventory.removeItem(slot, moved);
                        budget -= moved;
                    }
                }
            }
        }
    }

    private void pushItemsByUpgrade(ServerLevel level, ItemStack upgrade, int activeItems) {
        int limit = ProcessingUpgrades.transferLimit(upgrade.getCount());
        for (var side : MachineAutomation.faces(upgrade)) {
            if (!MachineAccess.allowsUpgrade(this, side, true, false)) continue;
            var neighbor = worldPosition.relative(side);
            if (!level.hasChunkAt(neighbor)) continue;
            int relFace = relativeFace(side);
            int budget = limit;
            for (int i = 0; i < activeItems && budget > 0; i++) {
                int slot = ChemicalPoolInventory.OUTPUT_START + i;
                var stack = inventory.getItem(slot);
                if (stack.isEmpty()) continue;
                if (!MachineAutomation.matchesFilter(upgrade, stack)) continue;
                if (!routing.allowsItemOutput(relFace, WorkshopPlatform.itemId(stack))) continue;
                var offer = stack.copy();
                offer.setCount(Math.min(stack.getCount(), budget));
                int moved = MachineAutomation.pushItem(level, neighbor, side.getOpposite(), offer);
                if (moved > 0) {
                    inventory.removeItem(slot, moved);
                    budget -= moved;
                }
            }
        }
    }

    private void pushFluidsByUpgrade(
            ServerLevel level, ItemStack upgrade, int rate, int activeFluids) {
        for (var side : MachineAutomation.faces(upgrade)) {
            if (!MachineAccess.allowsUpgrade(this, side, true, true)) continue;
            var neighbor = worldPosition.relative(side);
            if (!level.hasChunkAt(neighbor)) continue;
            int relFace = relativeFace(side);
            for (int t = 0; t < activeFluids; t++) {
                var tank = outputTanks[t];
                if (tank.amount <= 0) continue;
                if (!routing.allowsFluidOutput(
                        relFace, tank.id, WorkshopThermal::matchesCanonical)) {
                    continue;
                }
                int moved =
                        WorkshopPlatform.pushFluid(
                                level,
                                neighbor,
                                side.getOpposite(),
                                tank.id,
                                Math.min(rate, tank.amount));
                if (moved > 0) {
                    tank.drain(moved, false);
                    setChanged();
                    break;
                }
            }
        }
    }

    private void pullFluidsByUpgrade(
            ServerLevel level, ItemStack upgrade, int rate, int activeFluids) {
        var port = new ChemicalPoolFluidPort(this, null);
        for (var side : MachineAutomation.faces(upgrade)) {
            if (!MachineAccess.allowsUpgrade(this, side, false, true)) continue;
            var neighbor = worldPosition.relative(side);
            if (!level.hasChunkAt(neighbor)) continue;
            // Probe what fluid the neighbor offers and check if we have space in an active input
            // tank.
            var advertised =
                    WorkshopPlatform.pullFluid(level, neighbor, side.getOpposite(), "", rate, true);
            if (advertised.amount() <= 0) continue;
            int canTake = 0;
            for (int i = 0; i < activeFluids; i++) {
                var tank = inputTanks[i];
                if (tank.amount > 0 && tank.id.equals(advertised.id())) {
                    canTake = Math.min(advertised.amount(), tank.capacity - tank.amount);
                    break;
                }
            }
            if (canTake == 0) {
                boolean alreadyElsewhere = false;
                for (int i = 0; i < activeFluids; i++) {
                    if (inputTanks[i].amount > 0 && inputTanks[i].id.equals(advertised.id())) {
                        alreadyElsewhere = true;
                        break;
                    }
                }
                if (!alreadyElsewhere) {
                    for (int i = 0; i < activeFluids; i++) {
                        if (inputTanks[i].amount == 0) {
                            canTake = Math.min(advertised.amount(), inputTanks[i].capacity);
                            break;
                        }
                    }
                }
            }
            if (canTake <= 0) continue;
            var moved =
                    WorkshopPlatform.pullFluid(
                            level, neighbor, side.getOpposite(), advertised.id(), canTake, false);
            if (moved.amount() > 0) {
                port.insertAny(moved.id(), moved.amount(), false);
            }
        }
    }

    boolean interactWorldFluid(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (held.isEmpty()) return false;
        var single = held.copy();
        single.setCount(1);
        int active = activeFluidSlots();
        // 1. Try draining held fluid container into an active input tank.
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < active; i++) {
                var tank = inputTanks[i];
                if (pass == 0 && tank.amount == 0) continue;
                if (pass == 1 && tank.amount > 0) continue;
                var drained = WorkshopPlatform.drainWholeContainer(tank, single);
                if (drained != null && drained.liquid().amount() > 0) {
                    // Ensure no duplicate fluid across input tanks on pass 1.
                    if (pass == 1 && hasInputFluidElsewhere(i, drained.liquid().id())) {
                        continue;
                    }
                    if (level instanceof ServerLevel) {
                        tank.fill(drained.liquid().id(), drained.liquid().amount(), false);
                        replaceHeldContainer(player, hand, held, drained.stack());
                        setChanged();
                    }
                    return true;
                }
            }
        }
        // 2. Try filling held empty container from an active output tank (fallback: input tank).
        for (int i = 0; i < active; i++) {
            var filled = WorkshopPlatform.fillContainer(outputTanks[i], single);
            if (filled != null && filled.liquid().amount() > 0) {
                if (level instanceof ServerLevel) {
                    outputTanks[i].drain(filled.liquid().amount(), false);
                    replaceHeldContainer(player, hand, held, filled.stack());
                    setChanged();
                }
                return true;
            }
        }
        return false;
    }

    boolean interactGuiTank(
            ServerPlayer player, boolean inputTank, int tankIndex, boolean clearAction) {
        if (tankIndex < 0 || tankIndex >= activeFluidSlots()) return false;
        var tank = inputTank ? inputTanks[tankIndex] : outputTanks[tankIndex];
        if (clearAction) {
            if (tank.amount > 0) {
                tank.drain(tank.amount, false);
                setChanged();
            }
            return true;
        }
        var carried = player.containerMenu.getCarried();
        if (carried.isEmpty()) return false;
        var single = carried.copy();
        single.setCount(1);
        if (inputTank) {
            var drained = WorkshopPlatform.drainWholeContainer(tank, single);
            if (drained != null
                    && drained.liquid().amount() > 0
                    && !hasInputFluidElsewhere(tankIndex, drained.liquid().id())) {
                tank.fill(drained.liquid().id(), drained.liquid().amount(), false);
                applyCarriedContainerResult(player, carried, drained.stack());
                setChanged();
                return true;
            }
        }
        var filled = WorkshopPlatform.fillContainer(tank, single);
        if (filled != null && filled.liquid().amount() > 0) {
            tank.drain(filled.liquid().amount(), false);
            applyCarriedContainerResult(player, carried, filled.stack());
            setChanged();
            return true;
        }
        return false;
    }

    private boolean hasInputFluidElsewhere(int skipIndex, String fluidId) {
        int active = activeFluidSlots();
        for (int i = 0; i < active; i++) {
            if (i != skipIndex && inputTanks[i].amount > 0 && inputTanks[i].id.equals(fluidId)) {
                return true;
            }
        }
        return false;
    }

    private static void replaceHeldContainer(
            Player player, InteractionHand hand, ItemStack held, ItemStack remainder) {
        if (player.getAbilities().instabuild) return;
        if (held.getCount() == 1) {
            player.setItemInHand(hand, remainder);
        } else {
            held.shrink(1);
            if (!remainder.isEmpty() && !player.getInventory().add(remainder)) {
                player.drop(remainder, false);
            }
        }
    }

    private static void applyCarriedContainerResult(
            ServerPlayer player, ItemStack carried, ItemStack remainder) {
        if (player.getAbilities().instabuild) return;
        if (carried.getCount() == 1) {
            player.containerMenu.setCarried(remainder);
        } else {
            carried.shrink(1);
            if (!remainder.isEmpty() && !player.getInventory().add(remainder)) {
                player.drop(remainder, false);
            }
        }
        player.containerMenu.broadcastChanges();
    }

    private void setActive(ServerLevel level, boolean active) {
        var state = getBlockState();
        if (state.hasProperty(ChemicalPoolBlock.ACTIVE)
                && state.getValue(ChemicalPoolBlock.ACTIVE) != active) {
            level.setBlockAndUpdate(
                    worldPosition, state.setValue(ChemicalPoolBlock.ACTIVE, active));
        }
    }

    /** Synchronized fluid tank contents for Jade, WTHIT, and The One Probe. */
    public List<FluidContents> fluidContents() {
        int active = activeFluidSlots();
        var list = new ArrayList<FluidContents>(active * 2);
        for (int i = 0; i < active; i++) {
            if (inputTanks[i].amount > 0) list.add(readTank(inputTanks[i]));
        }
        for (int i = 0; i < active; i++) {
            if (outputTanks[i].amount > 0) list.add(readTank(outputTanks[i]));
        }
        return list;
    }

    private static FluidContents readTank(WorkshopNode.Tank tank) {
        return new FluidContents(
                WorkshopPlatform.previewFluid(WorkshopPlatform.previewFluidId(tank.id)),
                tank.amount,
                tank.capacity);
    }

    @Override
    public boolean ranThisTick(ServerLevel world) {
        return !isRemoved() && world == getLevel() && lastServerTick == world.getGameTime();
    }

    @Override
    public Ports energyPorts() {
        return SINK_PORTS;
    }

    double demand() {
        return Math.max(0, energyCapacity() - energy);
    }

    @Override
    public double receive(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) return 0;
        double accepted = Math.min(amount, demand());
        if (accepted > 0) {
            energy += accepted;
            setChanged();
        }
        return accepted;
    }

    @Override
    public Reading bufferedEu() {
        return new Reading(energy, energyCapacity());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(
                isHeated()
                        ? "block.mhera.heated_chemical_reaction_pool"
                        : "block.mhera.chemical_reaction_pool");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new ChemicalPoolMenu(id, playerInventory, this);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        WorldEnergy.connect(this);
    }

    @Override
    public void onChunkUnloaded() {
        WorldEnergy.disconnect(this);
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        WorldEnergy.disconnect(this);
        super.setRemoved();
    }
}
