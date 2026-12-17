package com.machinera.mhera.industrial;

import com.machinera.mhera.content.ChemicalOutputRouting;
import com.machinera.mhera.content.ChemicalPoolLogic;
import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.content.HeatTier;
import com.machinera.mhera.content.IndustrialFluid;
import com.machinera.mhera.gui.DeviceAccessMenu;
import com.machinera.mhera.gui.MenuTransfer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container menu for the Chemical Reaction Pool, synchronizing 6 tanks, 2 reaction channels,
 * upgrade expansion states, magnetic stirring depth, and per-face output routing across all four
 * loader targets.
 */
public final class ChemicalPoolMenu extends DeviceAccessMenu {
    static final int PANEL_WIDTH = 250;
    static final int PANEL_HEIGHT = 210;
    static final int PLAYER_INV_X = 44;
    static final int PLAYER_INV_Y = 128;
    static final int PLAYER_HOTBAR_Y = 186;
    static final int MACHINE_SLOTS = ChemicalPoolInventory.SIZE;

    // DeviceAccessMenu owns 224..250. IDs 251..255 extend the next indexed click.
    static final int BTN_TOGGLE_CHANNEL_BASE = 0; // 0..1
    static final int BTN_AUTO_CHANNEL_BASE = 2; // 2..3
    static final int BTN_PREV_RECIPE_BASE = 4; // 4..5
    static final int BTN_NEXT_RECIPE_BASE = 6; // 6..7
    static final int BTN_TANK_INTERACT_BASE = 8; // 8..10 in, 11..13 out
    static final int BTN_TANK_CLEAR_BASE = 14; // 14..16 in, 17..19 out
    static final int BTN_TOGGLE_AUTO_OUT_BASE = 20; // 20..25
    static final int BTN_CLEAR_FLUID_ROUTE_BASE = 26; // 26..31
    static final int BTN_CLEAR_ITEM_ROUTE_BASE = 32; // 32..37
    static final int BTN_ADD_CARRIED_ROUTE_BASE = 38; // 38..43
    static final int BTN_SET_EDIT_CHANNEL_BASE = 44; // 44..45
    static final int BTN_SET_EDIT_FACE_BASE = 46; // 46..51
    static final int BTN_REMOVE_FLUID_WL_BASE = 52; // 52..57
    static final int BTN_REMOVE_ITEM_WL_BASE = 58; // 58..63
    static final int BTN_TOGGLE_CAND_FLUID_BASE = 64; // 64..95 (32)
    static final int BTN_TOGGLE_CAND_ITEM_BASE = 96; // 96..127 (32)
    static final int BTN_SELECT_RECIPE_BASE = 128; // 128..223 (96)

    private static final int PAGE_PREFIX = 251;
    private static final int INDEX_PAGES = 1 + (256 - PAGE_PREFIX);
    static final int MAX_CANDIDATES = 32;
    static final int MAX_DIRECT_RECIPES = 96;
    private int pendingPage;

    // Keep all existing first-page IDs. A prefix applies only to the next button on this menu.
    static void sendIndex(IntConsumer send, int base, int index) {
        int width = base == BTN_SELECT_RECIPE_BASE ? MAX_DIRECT_RECIPES : MAX_CANDIDATES;
        if (index < 0 || index >= width * INDEX_PAGES) return;
        int page = index / width;
        if (page != 0) send.accept(PAGE_PREFIX + page - 1);
        send.accept(base + index % width);
    }

    // ContainerData indices
    private static final int D_ENERGY_LO = 0;
    private static final int D_ENERGY_HI = 1;
    private static final int D_CAP_LO = 2;
    private static final int D_CAP_HI = 3;
    private static final int D_TIER = 4;
    private static final int D_FLAGS = 5;
    private static final int D_MAGNETIC_DEPTH = 6;
    private static final int D_AUTO_OUT_MASK = 7;
    private static final int D_CH0_PROGRESS = 8;
    private static final int D_CH0_DURATION = 9;
    private static final int D_CH0_SELECTED = 10;
    private static final int D_CH0_ACTIVE = 11;
    private static final int D_CH1_PROGRESS = 12;
    private static final int D_CH1_DURATION = 13;
    private static final int D_CH1_SELECTED = 14;
    private static final int D_CH1_ACTIVE = 15;
    private static final int D_TANKS_START =
            16; // 6 tanks * 2 (fluidId, amount) = 12 ints -> 16..27
    private static final int D_HEAT_TIER = 28;
    private static final int D_ACTIVE_EU = 29;
    private static final int DATA_SIZE = 33;

    private static final int FLAG_ACTIVE = 1;
    private static final int FLAG_FLUID_EXP = 1 << 1;
    private static final int FLAG_ITEM_TRAY = 1 << 2;
    private static final int FLAG_RAPID = 1 << 3;
    private static final int FLAG_MAGNETIC = 1 << 4;
    private static final int FLAG_CH0_ENABLED = 1 << 5;
    private static final int FLAG_CH1_ENABLED = 1 << 6;
    private static final int FLAG_HEATED = 1 << 7;

    private static final int[][] SLOT_COORDS = {
        // Input items 0..5
        {31, 79},
        {49, 79},
        {31, 97},
        {49, 97},
        {67, 79},
        {67, 97},
        // Output items 6..11
        {149, 79},
        {167, 79},
        {149, 97},
        {167, 97},
        {185, 79},
        {185, 97},
        // Power discharge 12
        {8, 92},
        // Dedicated upgrades 13..16
        {208, 27},
        {208, 45},
        {208, 63},
        {208, 81},
        // General upgrades 17..20
        {226, 27},
        {226, 45},
        {226, 63},
        {226, 81}
    };

    private final ChemicalPoolNode machine;
    private final ChemicalPoolNode clientNode;
    private final ChemicalOutputRouting fallbackRouting;
    private final Container inventory;
    private final ContainerData data;
    private int editingChannel;
    private int editingFace;

    ChemicalPoolMenu(int id, Inventory player, ChemicalPoolNode machine) {
        this(id, player, machine, machine, null, machine.inventory, live(machine));
    }

    /** Reconstructs the client container from the open-menu network buffer. */
    public static ChemicalPoolMenu fromNetwork(int id, Inventory player, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        String initialRouting = buffer.readUtf(8192);
        ChemicalPoolNode found = ChemicalPoolPlatform.clientNode(player.player, pos);
        if (found != null) {
            found.routing.deserialize(initialRouting);
        }
        var fallback = new ChemicalOutputRouting();
        fallback.deserialize(initialRouting);
        return new ChemicalPoolMenu(
                id,
                player,
                null,
                found,
                fallback,
                new SimpleContainer(MACHINE_SLOTS),
                new SimpleContainerData(DATA_SIZE));
    }

    private ChemicalPoolMenu(
            int id,
            Inventory player,
            ChemicalPoolNode serverMachine,
            ChemicalPoolNode clientNode,
            ChemicalOutputRouting fallbackRouting,
            Container inventory,
            ContainerData data) {
        super(ChemicalPoolPlatform.menuType(), id, player, serverMachine);
        this.machine = serverMachine;
        this.clientNode = clientNode;
        this.fallbackRouting = fallbackRouting;
        this.inventory = inventory;
        this.data = data;

        for (int index = 0; index < MACHINE_SLOTS; index++) {
            final int slot = index;
            int x = SLOT_COORDS[index][0];
            int y = SLOT_COORDS[index][1];
            addSlot(
                    new Slot(inventory, index, x, y) {
                        @Override
                        public boolean isActive() {
                            return isSlotActive(slot);
                        }

                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            if (!isSlotActive(slot)) return false;
                            if (slot >= ChemicalPoolInventory.OUTPUT_START
                                    && slot
                                            < ChemicalPoolInventory.OUTPUT_START
                                                    + ChemicalPoolInventory.OUTPUT_MAX) {
                                return false;
                            }
                            if (machine != null) {
                                return machine.inventory.canPlaceItem(slot, stack);
                            }
                            return acceptsClient(slot, stack);
                        }

                        @Override
                        public boolean mayPickup(Player picker) {
                            if (!isSlotActive(slot)) return false;
                            if (slot >= ChemicalPoolInventory.DEDICATED_START
                                    && slot < ChemicalPoolInventory.DEDICATED_END) {
                                var held = getItem();
                                if (!held.isEmpty()
                                        && WorkshopPlatform.itemId(held)
                                                .equals(
                                                        ChemicalPoolLogic
                                                                .FLUID_TANK_EXPANSION_UPGRADE)
                                        && !canRemoveFluidExpansion()) {
                                    if (picker instanceof ServerPlayer serverPlayer) {
                                        ChemicalPoolPlatform.announce(
                                                serverPlayer,
                                                Component.translatable(
                                                        "gui.mhera.chemical_pool.drain_third_tank"));
                                    }
                                    return false;
                                }
                            }
                            return true;
                        }

                        @Override
                        public void onTake(Player taker, ItemStack taken) {
                            super.onTake(taker, taken);
                            if (machine != null
                                    && slot >= ChemicalPoolInventory.DEDICATED_START
                                    && slot < ChemicalPoolInventory.DEDICATED_END
                                    && WorkshopPlatform.itemId(taken)
                                            .equals(ChemicalPoolLogic.ITEM_TRAY_UPGRADE)
                                    && machine.getLevel() instanceof ServerLevel server) {
                                machine.ejectOverflowItems(server, taker);
                            }
                        }

                        @Override
                        public int getMaxStackSize(ItemStack stack) {
                            if (slot == ChemicalPoolInventory.POWER_SLOT) {
                                return Math.min(
                                        super.getMaxStackSize(stack),
                                        PowerPlatform.powerSlotLimit(stack));
                            }
                            if (slot >= ChemicalPoolInventory.DEDICATED_START
                                    && slot < ChemicalPoolInventory.DEDICATED_END) {
                                return 1;
                            }
                            return super.getMaxStackSize(stack);
                        }

                        @Override
                        public int getMaxStackSize() {
                            if (slot >= ChemicalPoolInventory.DEDICATED_START
                                    && slot < ChemicalPoolInventory.DEDICATED_END) {
                                return 1;
                            }
                            return super.getMaxStackSize();
                        }
                    });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(
                        new Slot(
                                player,
                                9 + row * 9 + col,
                                PLAYER_INV_X + col * 18,
                                PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(player, col, PLAYER_INV_X + col * 18, PLAYER_HOTBAR_Y));
        }
        addDataSlots(data);
        addAccessData();
    }

    private boolean isSlotActive(int slot) {
        if (slot == 4 || slot == 5 || slot == 10 || slot == 11) {
            return hasItemTray();
        }
        return true;
    }

    private boolean acceptsClient(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == ChemicalPoolInventory.POWER_SLOT) {
            return PowerPlatform.canDischarge(stack, energyTier());
        }
        if (slot >= ChemicalPoolInventory.DEDICATED_START
                && slot < ChemicalPoolInventory.DEDICATED_END) {
            String id = WorkshopPlatform.itemId(stack);
            if (!ChemicalPoolLogic.isDedicatedUpgrade(id)) return false;
            for (int s = ChemicalPoolInventory.DEDICATED_START;
                    s < ChemicalPoolInventory.DEDICATED_END;
                    s++) {
                if (s == slot) continue;
                var other = inventory.getItem(s);
                if (!other.isEmpty() && WorkshopPlatform.itemId(other).equals(id)) return false;
            }
            return true;
        }
        if (slot >= ChemicalPoolInventory.GENERAL_START
                && slot < ChemicalPoolInventory.GENERAL_END) {
            return ChemicalPoolLogic.isGeneralUpgrade(WorkshopPlatform.itemId(stack));
        }
        return slot >= ChemicalPoolInventory.INPUT_START
                && slot < ChemicalPoolInventory.INPUT_START + activeItemSlots();
    }

    static int[] slotCoords(int slot) {
        return SLOT_COORDS[slot];
    }

    private int flagBits() {
        return data.get(D_FLAGS) & 0xffff;
    }

    boolean isActive() {
        return (flagBits() & FLAG_ACTIVE) != 0;
    }

    boolean isHeated() {
        if (machine != null) return machine.isHeated();
        if (clientNode != null) return clientNode.isHeated();
        return (flagBits() & FLAG_HEATED) != 0;
    }

    HeatTier heatTier() {
        return isHeated() ? HeatTier.byLevel(data.get(D_HEAT_TIER)) : HeatTier.NONE;
    }

    long activeEuPerTick() {
        long result = 0;
        for (int i = 0; i < 4; i++)
            result |= (long) (data.get(D_ACTIVE_EU + i) & 0xffff) << (16 * i);
        return result;
    }

    boolean hasFluidExpansion() {
        return (flagBits() & FLAG_FLUID_EXP) != 0;
    }

    boolean hasItemTray() {
        return (flagBits() & FLAG_ITEM_TRAY) != 0;
    }

    boolean hasRapidReaction() {
        return (flagBits() & FLAG_RAPID) != 0;
    }

    boolean hasMagneticStirring() {
        return (flagBits() & FLAG_MAGNETIC) != 0;
    }

    int activeFluidSlots() {
        return ChemicalPoolLogic.activeFluidSlots(hasFluidExpansion());
    }

    int activeItemSlots() {
        return ChemicalPoolLogic.activeItemSlots(hasItemTray());
    }

    int activeChannels() {
        return ChemicalPoolLogic.activeChannels(hasRapidReaction());
    }

    boolean canRemoveFluidExpansion() {
        return ChemicalPoolLogic.canRemoveFluidExpansion(tankAmount(true, 2), tankAmount(false, 2));
    }

    int energy() {
        return (data.get(D_ENERGY_LO) & 0xffff) | ((data.get(D_ENERGY_HI) & 0xffff) << 16);
    }

    int capacity() {
        return (data.get(D_CAP_LO) & 0xffff) | ((data.get(D_CAP_HI) & 0xffff) << 16);
    }

    int energyTier() {
        return Math.max(1, data.get(D_TIER));
    }

    int magneticDepth() {
        return Math.max(0, data.get(D_MAGNETIC_DEPTH));
    }

    boolean channelEnabled(int channel) {
        int bit = channel == 0 ? FLAG_CH0_ENABLED : FLAG_CH1_ENABLED;
        return (flagBits() & bit) != 0;
    }

    int channelProgress(int channel) {
        return Math.max(0, data.get(channel == 0 ? D_CH0_PROGRESS : D_CH1_PROGRESS));
    }

    int channelDuration(int channel) {
        return Math.max(0, data.get(channel == 0 ? D_CH0_DURATION : D_CH1_DURATION));
    }

    int channelSelectedIndex(int channel) {
        return data.get(channel == 0 ? D_CH0_SELECTED : D_CH1_SELECTED);
    }

    int channelActiveIndex(int channel) {
        return data.get(channel == 0 ? D_CH0_ACTIVE : D_CH1_ACTIVE);
    }

    ChemicalReactionRecipe channelDisplayRecipe(int channel) {
        int selected = channelSelectedIndex(channel);
        if (selected >= 0) return ChemicalReactionRecipes.at(selected);
        int running = channelActiveIndex(channel);
        return running >= 0 ? ChemicalReactionRecipes.at(running) : null;
    }

    int tankFluidId(boolean input, int index) {
        int slot = (input ? 0 : 3) + index;
        return data.get(D_TANKS_START + slot * 2);
    }

    int tankAmount(boolean input, int index) {
        int slot = (input ? 0 : 3) + index;
        return Math.max(0, data.get(D_TANKS_START + slot * 2 + 1));
    }

    boolean isAutoOutputFace(int relativeFace) {
        return ((data.get(D_AUTO_OUT_MASK) >>> relativeFace) & 1) != 0;
    }

    ChemicalOutputRouting routingView() {
        if (machine != null) return machine.routing;
        if (clientNode != null) return clientNode.routing;
        return fallbackRouting;
    }

    /** Client-side input satisfaction check for the recipe selector's "available only" filter. */
    boolean inputsAvailableClient(ChemicalReactionRecipe recipe) {
        if (recipe == null) return false;
        int fluidSlots = activeFluidSlots();
        int itemSlots = activeItemSlots();
        var inTanks = new ArrayList<ChemicalPoolLogic.TankView>(fluidSlots);
        var outTanks = new ArrayList<ChemicalPoolLogic.TankView>(fluidSlots);
        for (int i = 0; i < fluidSlots; i++) {
            String inId = ChemicalPoolPlatform.fluidIdByRegistry(tankFluidId(true, i));
            String outId = ChemicalPoolPlatform.fluidIdByRegistry(tankFluidId(false, i));
            inTanks.add(
                    new ChemicalPoolLogic.TankView(
                            inId, tankAmount(true, i), ChemicalPoolLogic.TANK_CAPACITY_MB));
            outTanks.add(
                    new ChemicalPoolLogic.TankView(
                            outId, tankAmount(false, i), ChemicalPoolLogic.TANK_CAPACITY_MB));
        }
        var inItems = new ArrayList<ChemicalPoolLogic.ItemView>(itemSlots);
        var outItems = new ArrayList<ChemicalPoolLogic.ItemView>(itemSlots);
        for (int i = 0; i < itemSlots; i++) {
            inItems.add(clientItemView(inventory.getItem(ChemicalPoolInventory.INPUT_START + i)));
            outItems.add(clientItemView(inventory.getItem(ChemicalPoolInventory.OUTPUT_START + i)));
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
                        (slotIdx, tag) -> {
                            var stack =
                                    inventory.getItem(ChemicalPoolInventory.INPUT_START + slotIdx);
                            return !stack.isEmpty()
                                    && (WorkshopPlatform.tagged(stack, tag)
                                            || WorkshopPlatform.knownTagMember(
                                                    tag, WorkshopPlatform.itemId(stack)));
                        })
                .inputsSatisfied();
    }

    private static ChemicalPoolLogic.ItemView clientItemView(ItemStack stack) {
        if (stack.isEmpty()) return new ChemicalPoolLogic.ItemView("", 0, 64);
        return new ChemicalPoolLogic.ItemView(
                WorkshopPlatform.itemId(stack), stack.getCount(), stack.getMaxStackSize());
    }

    /**
     * Deterministic list of candidate fluids shared between client and server (32 per button page).
     */
    static List<String> candidateFluids() {
        var set = new LinkedHashSet<String>();
        for (var recipe : ChemicalReactionRecipes.all()) {
            for (var out : recipe.fluidOutputs()) set.add(out.fluidId());
        }
        set.add("minecraft:water");
        set.add("minecraft:lava");
        for (var fluid : IndustrialFluid.ALL) {
            set.add("mhera:" + fluid.path());
        }
        var list = new ArrayList<>(set);
        return list.size() > MAX_CANDIDATES * INDEX_PAGES
                ? List.copyOf(list.subList(0, MAX_CANDIDATES * INDEX_PAGES))
                : List.copyOf(list);
    }

    /**
     * Deterministic list of candidate output items shared between client and server (32 per button
     * page).
     */
    static List<String> candidateItems() {
        var set = new LinkedHashSet<String>();
        for (var recipe : ChemicalReactionRecipes.all()) {
            for (var out : recipe.itemOutputs()) set.add(out.itemId());
        }
        var list = new ArrayList<>(set);
        return list.size() > MAX_CANDIDATES * INDEX_PAGES
                ? List.copyOf(list.subList(0, MAX_CANDIDATES * INDEX_PAGES))
                : List.copyOf(list);
    }

    @Override
    protected boolean clickDeviceButton(Player player, int rawButton) {
        if (machine == null
                || !(player instanceof ServerPlayer serverPlayer)
                || !stillValid(player)) {
            return false;
        }
        int id = rawButton < 0 ? rawButton + 256 : rawButton;
        int page = pendingPage;
        pendingPage = 0;
        if (id >= PAGE_PREFIX && id <= 255) {
            pendingPage = id - PAGE_PREFIX + 1;
            return true;
        }

        // 0..1 Toggle channel enabled
        if (id >= BTN_TOGGLE_CHANNEL_BASE && id < BTN_TOGGLE_CHANNEL_BASE + 2) {
            int ch = id - BTN_TOGGLE_CHANNEL_BASE;
            if (ch == 1 && !machine.hasRapidReaction()) return false;
            machine.channels[ch].enabled = !machine.channels[ch].enabled;
            if (!machine.channels[ch].enabled) machine.channels[ch].progress = 0;
            machine.syncToClients();
            return true;
        }
        // 2..3 Set channel to auto-match
        if (id >= BTN_AUTO_CHANNEL_BASE && id < BTN_AUTO_CHANNEL_BASE + 2) {
            int ch = id - BTN_AUTO_CHANNEL_BASE;
            if (ch == 1 && !machine.hasRapidReaction()) return false;
            machine.channels[ch].selectedRecipeId = "";
            machine.channels[ch].progress = 0;
            machine.syncToClients();
            return true;
        }
        // 4..5 Previous recipe / 6..7 Next recipe
        if (id >= BTN_PREV_RECIPE_BASE && id < BTN_NEXT_RECIPE_BASE + 2) {
            boolean next = id >= BTN_NEXT_RECIPE_BASE;
            int ch = id - (next ? BTN_NEXT_RECIPE_BASE : BTN_PREV_RECIPE_BASE);
            if (ch == 1 && !machine.hasRapidReaction()) return false;
            cycleChannelRecipe(ch, next ? 1 : -1);
            machine.syncToClients();
            return true;
        }
        // 8..13 Tank container interaction
        if (id >= BTN_TANK_INTERACT_BASE && id < BTN_TANK_INTERACT_BASE + 6) {
            int rel = id - BTN_TANK_INTERACT_BASE;
            boolean inputTank = rel < 3;
            int idx = inputTank ? rel : rel - 3;
            return machine.interactGuiTank(serverPlayer, inputTank, idx, false);
        }
        // 14..19 Tank clear/empty
        if (id >= BTN_TANK_CLEAR_BASE && id < BTN_TANK_CLEAR_BASE + 6) {
            int rel = id - BTN_TANK_CLEAR_BASE;
            boolean inputTank = rel < 3;
            int idx = inputTank ? rel : rel - 3;
            return machine.interactGuiTank(serverPlayer, inputTank, idx, true);
        }
        // 20..25 Toggle auto-output for face 0..5
        if (id >= BTN_TOGGLE_AUTO_OUT_BASE && id < BTN_TOGGLE_AUTO_OUT_BASE + 6) {
            int face = id - BTN_TOGGLE_AUTO_OUT_BASE;
            if (machine.routing.toggleAutoOutput(face)) {
                machine.syncToClients();
                return true;
            }
            return false;
        }
        // 26..31 Clear fluid whitelist for face 0..5
        if (id >= BTN_CLEAR_FLUID_ROUTE_BASE && id < BTN_CLEAR_FLUID_ROUTE_BASE + 6) {
            int face = id - BTN_CLEAR_FLUID_ROUTE_BASE;
            if (machine.routing.clearFluids(face)) {
                machine.syncToClients();
                return true;
            }
            return true;
        }
        // 32..37 Clear item whitelist for face 0..5
        if (id >= BTN_CLEAR_ITEM_ROUTE_BASE && id < BTN_CLEAR_ITEM_ROUTE_BASE + 6) {
            int face = id - BTN_CLEAR_ITEM_ROUTE_BASE;
            if (machine.routing.clearItems(face)) {
                machine.syncToClients();
                return true;
            }
            return true;
        }
        // 38..43 Toggle carried item or carried fluid container into face 0..5 whitelist
        if (id >= BTN_ADD_CARRIED_ROUTE_BASE && id < BTN_ADD_CARRIED_ROUTE_BASE + 6) {
            int face = id - BTN_ADD_CARRIED_ROUTE_BASE;
            return toggleCarriedOnFace(face);
        }
        // 44..45 Set per-player editingChannel
        if (id >= BTN_SET_EDIT_CHANNEL_BASE && id < BTN_SET_EDIT_CHANNEL_BASE + 2) {
            editingChannel = id - BTN_SET_EDIT_CHANNEL_BASE;
            return true;
        }
        // 46..51 Set per-player editingFace
        if (id >= BTN_SET_EDIT_FACE_BASE && id < BTN_SET_EDIT_FACE_BASE + 6) {
            editingFace = id - BTN_SET_EDIT_FACE_BASE;
            return true;
        }
        // 52..57 Remove whitelisted fluid index 0..5 on editingFace
        if (id >= BTN_REMOVE_FLUID_WL_BASE && id < BTN_REMOVE_FLUID_WL_BASE + 6) {
            if (machine.routing.removeFluidAt(editingFace, id - BTN_REMOVE_FLUID_WL_BASE)) {
                machine.syncToClients();
                return true;
            }
            return false;
        }
        // 58..63 Remove whitelisted item index 0..5 on editingFace
        if (id >= BTN_REMOVE_ITEM_WL_BASE && id < BTN_REMOVE_ITEM_WL_BASE + 6) {
            if (machine.routing.removeItemAt(editingFace, id - BTN_REMOVE_ITEM_WL_BASE)) {
                machine.syncToClients();
                return true;
            }
            return false;
        }
        // 64..95 Toggle candidate fluid 0..31 on editingFace
        if (id >= BTN_TOGGLE_CAND_FLUID_BASE && id < BTN_TOGGLE_CAND_FLUID_BASE + MAX_CANDIDATES) {
            var candidates = candidateFluids();
            int idx = page * MAX_CANDIDATES + id - BTN_TOGGLE_CAND_FLUID_BASE;
            if (idx < candidates.size()
                    && machine.routing.toggleFluid(editingFace, candidates.get(idx))) {
                machine.syncToClients();
                return true;
            }
            return false;
        }
        // 96..127 Toggle candidate item 0..31 on editingFace
        if (id >= BTN_TOGGLE_CAND_ITEM_BASE && id < BTN_TOGGLE_CAND_ITEM_BASE + MAX_CANDIDATES) {
            var candidates = candidateItems();
            int idx = page * MAX_CANDIDATES + id - BTN_TOGGLE_CAND_ITEM_BASE;
            if (idx < candidates.size()
                    && machine.routing.toggleItem(editingFace, candidates.get(idx))) {
                machine.syncToClients();
                return true;
            }
            return false;
        }
        // 128..223 Select a recipe on the requested page for editingChannel.
        if (id >= BTN_SELECT_RECIPE_BASE && id < BTN_SELECT_RECIPE_BASE + MAX_DIRECT_RECIPES) {
            int ch = editingChannel == 1 && machine.hasRapidReaction() ? 1 : 0;
            var recipe =
                    ChemicalReactionRecipes.at(
                            page * MAX_DIRECT_RECIPES + id - BTN_SELECT_RECIPE_BASE);
            if (recipe == null || recipe.isHeated() != machine.isHeated()) return false;
            machine.channels[ch].selectedRecipeId = recipe.id();
            machine.channels[ch].progress = 0;
            machine.syncToClients();
            return true;
        }
        return false;
    }

    private void cycleChannelRecipe(int channel, int delta) {
        var matching = ChemicalReactionRecipes.all(machine.isHeated());
        if (matching.isEmpty()) return;
        int current = -1;
        String selectedId = machine.channels[channel].selectedRecipeId;
        for (int i = 0; i < matching.size(); i++) {
            if (matching.get(i).id().equals(selectedId)) {
                current = i;
                break;
            }
        }
        // Cycle: -1 (Auto) <-> 0 .. matching.size()-1
        int span = matching.size() + 1;
        int shifted = Math.floorMod((current + 1) + delta, span);
        int nextIdx = shifted - 1;
        machine.channels[channel].selectedRecipeId = nextIdx < 0 ? "" : matching.get(nextIdx).id();
        machine.channels[channel].progress = 0;
    }

    private boolean toggleCarriedOnFace(int face) {
        var carried = getCarried();
        if (carried.isEmpty()) return false;
        // If carried item holds fluid (bucket or fluid cell), toggle that fluid in fluid whitelist!
        var probeTank = new WorkshopNode.Tank(ChemicalPoolLogic.TANK_CAPACITY_MB);
        var single = carried.copy();
        single.setCount(1);
        var fluidProbe = WorkshopPlatform.drainWholeContainer(probeTank, single);
        boolean changed;
        if (fluidProbe != null && fluidProbe.liquid().amount() > 0) {
            changed = machine.routing.toggleFluid(face, fluidProbe.liquid().id());
        } else {
            changed = machine.routing.toggleItem(face, WorkshopPlatform.itemId(carried));
        }
        if (changed) {
            machine.syncToClients();
        }
        return changed;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int playerStart = MACHINE_SLOTS;
        int playerEnd = slots.size();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved =
                    MenuTransfer.move(
                            stack, slots, playerStart, playerEnd, true, WorkshopPlatform::sameItem);
            if (moved) {
                slot.onTake(player, copy);
            }
        } else {
            String id = WorkshopPlatform.itemId(stack);
            if (ChemicalPoolLogic.isDedicatedUpgrade(id)) {
                moved =
                        MenuTransfer.move(
                                stack,
                                slots,
                                ChemicalPoolInventory.DEDICATED_START,
                                ChemicalPoolInventory.DEDICATED_END,
                                false,
                                WorkshopPlatform::sameItem);
            } else if (ChemicalPoolLogic.isGeneralUpgrade(id)) {
                moved =
                        MenuTransfer.move(
                                stack,
                                slots,
                                ChemicalPoolInventory.GENERAL_START,
                                ChemicalPoolInventory.GENERAL_END,
                                false,
                                WorkshopPlatform::sameItem);
            } else if (PowerPlatform.canDischarge(stack, energyTier())) {
                moved =
                        MenuTransfer.move(
                                stack,
                                slots,
                                ChemicalPoolInventory.POWER_SLOT,
                                ChemicalPoolInventory.POWER_SLOT + 1,
                                false,
                                WorkshopPlatform::sameItem);
            } else {
                moved =
                        MenuTransfer.move(
                                stack,
                                slots,
                                ChemicalPoolInventory.INPUT_START,
                                ChemicalPoolInventory.INPUT_START + ChemicalPoolInventory.INPUT_MAX,
                                false,
                                WorkshopPlatform::sameItem);
            }
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return machine == null || ChemicalPoolPlatform.canOpen(machine, player);
    }

    private static ContainerData live(ChemicalPoolNode node) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index >= D_TANKS_START && index < D_TANKS_START + 12) {
                    int rel = index - D_TANKS_START;
                    int tankSlot = rel / 2;
                    boolean isAmount = (rel & 1) == 1;
                    var tank =
                            tankSlot < 3
                                    ? node.inputTanks[tankSlot]
                                    : node.outputTanks[tankSlot - 3];
                    if (isAmount) return tank.amount;
                    return tank.amount <= 0 ? 0 : WorkshopPlatform.previewFluidId(tank.id);
                }
                return switch (index) {
                    case D_ENERGY_LO -> (int) Math.floor(node.energy) & 0xffff;
                    case D_ENERGY_HI -> ((int) Math.floor(node.energy) >>> 16) & 0xffff;
                    case D_CAP_LO -> (int) Math.floor(node.energyCapacity()) & 0xffff;
                    case D_CAP_HI -> ((int) Math.floor(node.energyCapacity()) >>> 16) & 0xffff;
                    case D_TIER -> node.energyTier();
                    case D_FLAGS -> packFlags(node);
                    case D_MAGNETIC_DEPTH -> node.magneticDepth;
                    case D_AUTO_OUT_MASK -> node.routing.autoOutputMask();
                    case D_CH0_PROGRESS -> node.channels[0].progress;
                    case D_CH0_DURATION -> node.channels[0].duration;
                    case D_CH0_SELECTED ->
                            ChemicalReactionRecipes.indexOf(node.channels[0].selectedRecipeId);
                    case D_CH0_ACTIVE ->
                            ChemicalReactionRecipes.indexOf(node.channels[0].activeRecipeId);
                    case D_CH1_PROGRESS -> node.channels[1].progress;
                    case D_CH1_DURATION -> node.channels[1].duration;
                    case D_CH1_SELECTED ->
                            ChemicalReactionRecipes.indexOf(node.channels[1].selectedRecipeId);
                    case D_CH1_ACTIVE ->
                            ChemicalReactionRecipes.indexOf(node.channels[1].activeRecipeId);
                    case D_HEAT_TIER -> node.activeHeatTier.level();
                    case D_ACTIVE_EU, 30, 31, 32 ->
                            (int) (node.activeEuPerTick >>> (16 * (index - D_ACTIVE_EU))) & 0xffff;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA_SIZE;
            }
        };
    }

    private static int packFlags(ChemicalPoolNode node) {
        int bits = 0;
        if (node.getBlockState().hasProperty(ChemicalPoolBlock.ACTIVE)
                && node.getBlockState().getValue(ChemicalPoolBlock.ACTIVE)) {
            bits |= FLAG_ACTIVE;
        }
        if (node.hasFluidExpansion()) bits |= FLAG_FLUID_EXP;
        if (node.hasItemTray()) bits |= FLAG_ITEM_TRAY;
        if (node.hasRapidReaction()) bits |= FLAG_RAPID;
        if (node.hasMagneticStirring()) bits |= FLAG_MAGNETIC;
        if (node.channels[0].enabled) bits |= FLAG_CH0_ENABLED;
        if (node.channels[1].enabled) bits |= FLAG_CH1_ENABLED;
        if (node.isHeated()) bits |= FLAG_HEATED;
        return bits;
    }
}
