package com.machinera.mhera.compatqa;

import com.machinera.mhera.compat.CuriosBack;
import com.machinera.mhera.content.CreativeCategory;
import com.machinera.mhera.gameplay.PortableGear;
import com.machinera.mhera.industrial.PowerNode;
import com.machinera.mhera.industrial.WorkshopNode;
import com.machinera.mhera.power.EuBuffer;
import com.machinera.mhera.power.WorldPowerStorage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Exercises installed optional mods and the production Machinera JAR on a dedicated server. */
@Mod("mhera_compat_qa")
public final class OptionalCompatFixture {
    private static final BlockPos PAD = new BlockPos(8, 70, 8);
    private static final BlockPos BATBOX = PAD.east(2);
    private static final BlockPos TANK = BATBOX.east(2);
    private static final BlockPos WASHER = TANK.east(2);
    private static final BlockPos GEO = PAD.south(2);
    private static final BlockPos CABLE = BATBOX.south(2);

    private int startupTicks;

    /** Registers the dedicated test entry point. */
    public OptionalCompatFixture() {
        if (System.getProperty("mhera.compat.mode") == null) return;
        NeoForge.EVENT_BUS.addListener(
                ServerStartedEvent.class,
                event -> event.getServer().overworld().setChunkForced(0, 0, true));
        NeoForge.EVENT_BUS.addListener(
                ServerTickEvent.Post.class,
                event -> {
                    int tick = ++startupTicks;
                    if (tick == 10) {
                        EcosystemLiveChecks.setup(event.getServer().overworld());
                    } else if (tick == 35) {
                        run(event.getServer());
                    }
                });
    }

    private void run(MinecraftServer server) {
        var level = server.overworld();
        var report = new ArrayList<String>();
        try {
            var mode = System.getProperty("mhera.compat.mode");
            boolean top = mode.equals("both") || mode.equals("top");
            boolean curios = mode.equals("both") || mode.equals("curios");
            verifyMod("mhera", true, report);
            verifyMod("theoneprobe", top, report);
            verifyMod("curios", curios, report);
            level.getChunkAt(PAD);
            var player = CompatHost.player(level);
            place(level, PAD, "batbox_chargepad");
            player.setPos(PAD.getX() + 0.5, PAD.getY() + 1, PAD.getZ() + 0.5);
            level.addNewPlayer(player);
            player.setOnGround(true);
            var pack = new ItemStack(CompatHost.item("batpack"));
            if (curios) {
                CuriosChecks.equip(player, pack);
                report.add("Curios validates all seven Machinera packs and rejects diamond");
                require(CuriosBack.slots(player).get(0) == pack, "live Curios item reference");
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
            } else {
                require(CuriosBack.slots(player).isEmpty(), "no Curios stacks");
                player.setItemSlot(EquipmentSlot.CHEST, pack);
            }
            var pad = (WorldPowerStorage) level.getBlockEntity(PAD);
            require(pad.exchangeStoredEnergy(701, false), "seed pad");
            CompatHost.tick(level, PAD);
            require(
                    PortableGear.stored(pack) == 128 && pad.availableStoredEnergy() == 573,
                    "native pad transfers exactly 128 FE into one equipped stack; pack="
                            + PortableGear.stored(pack)
                            + ", pad="
                            + pad.availableStoredEnergy()
                            + ", nearby="
                            + level.getEntitiesOfClass(
                                            net.minecraft.server.level.ServerPlayer.class,
                                            new net.minecraft.world.phys.AABB(PAD.above()))
                                    .size());
            report.add(
                    curios
                            ? "Curios pack charge 0 -> 128 FE; pad 701 -> 573 FE"
                            : "Chest pack charge 0 -> 128 FE; pad 701 -> 573 FE");

            var boat = CompatHost.boat(level);
            boat.setPos(8.5, 70, 12.5);
            level.addFreshEntity(boat);
            if (top) TopReply.entity(level, player, boat, "top.mhera.no_rider_battery");
            require(player.startRiding(boat), "mount electric boat");
            require(boat.getControllingPassenger() == player, "native controlling rider");
            require(PortableGear.boatPack(player) == pack, "boat uses live equipped battery");
            if (top) {
                TopReply.entity(
                        level,
                        player,
                        boat,
                        "top.mhera.rider_battery",
                        pack.getHoverName(),
                        "128",
                        "240000");
                report.add("TOP boat rider battery 128 / 240000 FE");
                place(level, CABLE, "copper_cable");
                TopReply.block(level, player, CABLE, "top.mhera.conductor");
                report.add("TOP conductor reports 0 FE local buffer");
                place(level, BATBOX, "batbox");
                var box = (WorldPowerStorage) level.getBlockEntity(BATBOX);
                require(box.exchangeStoredEnergy(723, false), "seed box");
                TopReply.block(level, player, BATBOX, "top.mhera.energy", "723", "160000");
                require(box.exchangeStoredEnergy(-128, false), "discharge box");
                TopReply.block(level, player, BATBOX, "top.mhera.energy", "595", "160000");
                report.add("TOP LV Storage Unit 723 -> 595 / 160000 FE");
                place(level, TANK, "tank");
                TopReply.block(
                        level,
                        player,
                        TANK,
                        "top.mhera.fluid",
                        net.minecraft.network.chat.Component.translatable("top.mhera.empty"),
                        0,
                        24000);
                require(CompatHost.water(level, TANK, 1234) == 1234, "fill water tank");
                TopReply.block(level, player, TANK, "top.mhera.fluid", "Water", 1234, 24000);
                report.add("TOP tank empty -> Water 1234 / 24000 mB");
                place(level, WASHER, "ore_washing_plant");
                var washer = (WorkshopNode) level.getBlockEntity(WASHER);
                require(washer.receive(2269) == 2269, "seed washer");
                require(CompatHost.water(level, WASHER, 321) == 321, "fill washer");
                TopReply.block(level, player, WASHER, "top.mhera.energy", "2269", "64000");
                TopReply.block(level, player, WASHER, "top.mhera.fluid", "Water", 321, 8000);
                report.add("TOP washer 2269 / 64000 FE and Water 321 / 8000 mB");
                washer.receive(1);
                TopReply.block(level, player, WASHER, "top.mhera.energy", "2270", "64000");
                report.add("TOP whole FE including the last unit");
                place(level, GEO, "geo_generator");
                var geo = (PowerNode) level.getBlockEntity(GEO);
                require(geo.fillLava(765, false) == 765, "seed geothermal lava");
                TopReply.block(level, player, GEO, "top.mhera.fluid", "Lava", 765, 8000);
                TopReply.block(level, player, GEO, "top.mhera.energy", "0", "9600");
                report.add("TOP geothermal Lava 765 / 8000 mB and 0 / 9600 FE");
            }
            if (curios) {
                var removed = CuriosChecks.unequip(player);
                require(
                        CuriosBack.slots(player).isEmpty() && PortableGear.stored(removed) == 128,
                        "the original stack retains FE after unequipping");
                report.add("Curios retained 128 FE after unequipping");
            }
            player.stopRiding();
            if (curios) {
                CuriosChecks.jetpackFallback(level, player);
                report.add(
                        "High-speed flight used the chest first, then the Curios backup in hover mode");
            }
            dischargeBatteries(level, player, report);
            verifyCreativeCatalog(report);
            chargeQuantumSuit(level, player, report);
            WorkshopToolChecks.run(level, player, report);
            MachineSideChecks.run(level, player, report);
            MachineSlotRoleChecks.run(level, player, report);
            PipeUpgradeChecks.run(level, player, report);
            FixedMenuCensus.run(level, player, report);
            MachineSlotFlowChecks.run(level, player, report);
            EcosystemLiveChecks.verify(level, player, report);
            player.discard();
            Files.writeString(
                    Path.of("compat-checks.txt"), "passed\n" + String.join("\n", report) + "\n");
        } catch (Throwable problem) {
            try {
                var details = new java.io.StringWriter();
                problem.printStackTrace(new java.io.PrintWriter(details));
                Files.writeString(
                        Path.of("compat-checks.txt"),
                        "failed\n" + String.join("\n", report) + "\n" + details);
            } catch (java.io.IOException io) {
                problem.addSuppressed(io);
                throw new IllegalStateException(problem);
            }
        } finally {
            server.halt(false);
        }
    }

    // These QA tickers run synchronously without waiting for the real server loop.
    static void nextTick(ServerLevel level) {
        level.getServer().getWorldData().overworldData().setGameTime(level.getGameTime() + 1);
    }

    private static void dischargeBatteries(
            ServerLevel level, ServerPlayer player, List<String> report) {
        var boxPosition = PAD.offset(3, 4, 0);
        var furnacePosition = PAD.offset(0, 4, 3);
        place(level, boxPosition, "batbox");
        place(level, furnacePosition, "electric_furnace");
        var box = (WorldPowerStorage) level.getBlockEntity(boxPosition);
        require(
                box.exchangeStoredEnergy(155_201, false),
                "seed LV Storage Unit to 4799 FE of room");
        var boxSlot = insertThreeBatteries(level, boxPosition, player);
        CompatHost.tick(level, boxPosition);
        require(
                box.availableStoredEnergy() == 155_201 && boxSlot.getItem().getCount() == 3,
                "wait for a whole battery");
        require(box.exchangeStoredEnergy(-1, false), "make 4800 FE of space");
        CompatHost.tick(level, boxPosition);
        require(
                box.availableStoredEnergy() == 160_000 && boxSlot.getItem().getCount() == 2,
                "consume one at exactly 4800 FE");
        require(box.exchangeStoredEnergy(-9_600, false), "make room for two batteries");
        CompatHost.tick(level, boxPosition);
        require(
                box.availableStoredEnergy() == 150_400 && boxSlot.getItem().getCount() == 2,
                "a repeated same-tick call cannot consume another battery");
        nextTick(level);
        CompatHost.tick(level, boxPosition);
        require(
                box.availableStoredEnergy() == 155_200 && boxSlot.getItem().getCount() == 1,
                "one battery per machine tick");
        nextTick(level);
        CompatHost.tick(level, boxPosition);
        require(
                box.availableStoredEnergy() == 160_000 && boxSlot.getItem().isEmpty(),
                "second battery on the following tick");
        var furnace = (EuBuffer) level.getBlockEntity(furnacePosition);
        var furnaceSlot = insertThreeBatteries(level, furnacePosition, player);
        CompatHost.tick(level, furnacePosition);
        require(
                furnace.bufferedEu().stored() == 2400 && furnaceSlot.getItem().getCount() == 2,
                "small buffer retains 2400 FE from one battery");
        CompatHost.tick(level, furnacePosition);
        require(
                furnace.bufferedEu().stored() == 2400 && furnaceSlot.getItem().getCount() == 2,
                "full small buffer keeps the remaining stack");
        report.add(
                "Disposable battery: 4799 FE free holds three, 4800 uses one, 9600 uses two on distinct ticks, full 2400 FE furnace keeps the stack.");
    }

    private static Slot insertThreeBatteries(ServerLevel level, BlockPos pos, ServerPlayer player) {
        var provider = (MenuProvider) level.getBlockEntity(pos);
        var menu = provider.createMenu(67, player.getInventory(), player);
        var battery = new ItemStack(CompatHost.item("single_use_battery"), 3);
        player.getInventory().setItem(9, battery);
        menu.quickMoveStack(player, menu.slots.size() - 36);
        var discharge =
                menu.slots.stream()
                        .filter(slot -> slot.x == 56 && slot.y == 53)
                        .findFirst()
                        .orElseThrow();
        require(
                discharge.getItem().getCount() == 3 && player.getInventory().getItem(9).isEmpty(),
                "shift-click a stack of three into the discharge slot");
        return discharge;
    }

    private static void verifyCreativeCatalog(List<String> report) {
        var registered = new java.util.HashSet<String>();
        for (var id : net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet()) {
            if (id.getNamespace().equals("mhera")) registered.add(id.getPath());
        }
        var catalog = new java.util.HashSet<String>();
        for (var category : CreativeCategory.values()) {
            require(
                    category.entries().contains(category.icon()),
                    "tab icon belongs to " + category);
            for (var path : category.entries()) {
                require(
                        catalog.add(path) && CreativeCategory.forItem(path) == category,
                        "unique creative category for " + path);
            }
        }
        require(catalog.equals(registered), "creative catalog equals registered Machinera items");
        report.add(
                "Creative catalog: "
                        + catalog.size()
                        + " registered items in "
                        + CreativeCategory.values().length
                        + " categories.");
    }

    private static void chargeQuantumSuit(
            ServerLevel level, ServerPlayer player, List<String> report) {
        var slots =
                List.of(
                        EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS,
                        EquipmentSlot.FEET);
        var pieces = List.of("helmet", "chestplate", "leggings", "boots");
        for (int i = 0; i < slots.size(); i++) {
            player.setItemSlot(
                    slots.get(i), new ItemStack(CompatHost.item("quantum_" + pieces.get(i))));
        }
        var hand = new ItemStack(CompatHost.item("quantum_helmet"));
        var offhand = new ItemStack(CompatHost.item("quantum_boots"));
        var hotbar = new ItemStack(CompatHost.item("quantum_chestplate"));
        var inventory = new ItemStack(CompatHost.item("quantum_leggings"));
        player.setItemSlot(EquipmentSlot.MAINHAND, hand);
        player.setItemSlot(EquipmentSlot.OFFHAND, offhand);
        player.getInventory().setItem(3, hotbar);
        player.getInventory().setItem(18, inventory);
        player.setPos(PAD.getX() + 0.5, PAD.getY() + 1, PAD.getZ() + 0.5);
        player.setOnGround(true);
        long expected = 0;
        for (var charger : List.of("mfe_chargepad", "mfsu_chargepad", "uhv_storage_chargepad")) {
            place(level, PAD, charger);
            var pad = (WorldPowerStorage) level.getBlockEntity(PAD);
            require(pad.exchangeStoredEnergy(96_007, false), "seed " + charger);
            CompatHost.tick(level, PAD);
            long total = 0;
            for (var slot : slots) total += PortableGear.stored(player.getItemBySlot(slot));
            for (var item : List.of(hand, offhand, hotbar, inventory))
                total += PortableGear.stored(item);
            long accepted =
                    com.machinera.mhera.content.PowerGrid.storage(
                                    charger.substring(0, charger.length() - "_chargepad".length()))
                            .rate();
            expected += accepted;
            require(total == expected, charger + " shared output across equipped stacks: " + total);
            require(
                    pad.availableStoredEnergy() == 96_007 - accepted,
                    charger + " energy conservation");
        }
        report.add("HV, EV and UHV pads share their rated output across all equipped stacks.");
    }

    private static void place(ServerLevel level, BlockPos pos, String path) {
        require(
                level.setBlockAndUpdate(pos, CompatHost.block(path).defaultBlockState()),
                "place " + path);
    }

    private static void verifyMod(String mod, boolean expected, List<String> report)
            throws Exception {
        var loaded = ModList.get().getModContainerById(mod);
        require(loaded.isPresent() == expected, "correct optional mod presence for " + mod);
        if (loaded.isEmpty()) return;
        var file = loaded.get().getModInfo().getOwningFile().getFile().getFilePath();
        require(
                Files.isSameFile(file, Path.of("mods", file.getFileName().toString())),
                "installed " + mod + " artifact");
        report.add(mod + " " + loaded.get().getModInfo().getVersion() + " / " + file.getFileName());
    }

    static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
