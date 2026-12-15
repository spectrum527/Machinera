package com.machinera.mhera.gametest;

import com.machinera.mhera.gameplay.IndustrialMachine;
import com.machinera.mhera.industrial.BoxNode;
import com.machinera.mhera.industrial.PowerNode;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;

/** Production-JAR acceptance of shell ports, portable boxes, shop settlement and game entities. */
final class UtilityChecks {
    private static final BlockPos SHELL = new BlockPos(6, 180, 6),
            STORE = new BlockPos(5, 190, 5),
            INJECTOR = new BlockPos(6, 200, 5),
            PAD = new BlockPos(4, 215, 7),
            PACK = new BlockPos(8, 225, 8),
            CHARGE = new BlockPos(3, 240, 11),
            TANK = new BlockPos(10, 235, 12);

    private static ItemStack stack(String path) {
        return new ItemStack(NativeGameplayFixture.item(path));
    }

    private static void block(ServerLevel world, BlockPos pos, String path) {
        world.setBlockAndUpdate(pos, NativeGameplayFixture.block(path).defaultBlockState());
    }

    private static PowerNode node(ServerLevel level, BlockPos pos) {
        return (PowerNode) level.getBlockEntity(pos);
    }

    private static IndustrialMachine storage(ServerLevel level, BlockPos pos) {
        return (IndustrialMachine) level.getBlockEntity(pos);
    }

    private static AbstractContainerMenu menu(ServerLevel level, BlockPos pos, FakePlayer player) {
        return ((MenuProvider) level.getBlockEntity(pos))
                .createMenu(42, player.getInventory(), player);
    }

    private static int quantity(Container c, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = 0; i < c.getContainerSize(); i++)
            if (c.getItem(i).is(item)) count += c.getItem(i).getCount();
        return count;
    }

    @SuppressWarnings("unchecked")
    private static ItemStack worn(String id, int wear) {
        var stack = stack(id);
        var prop =
                BuiltInRegistries.DATA_COMPONENT_TYPE.stream()
                        .filter(
                                type ->
                                        BuiltInRegistries.DATA_COMPONENT_TYPE
                                                .getKey(type)
                                                .toString()
                                                .equals("mhera:reactor_use"))
                        .findFirst()
                        .orElseThrow();
        stack.set((DataComponentType<Integer>) prop, wear);
        return stack;
    }

    private static boolean reactorTooltip(ItemStack stack, String key, int value, int max) {
        return stack.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL).stream()
                .anyMatch(
                        line ->
                                line.getContents() instanceof TranslatableContents text
                                        && text.getKey().equals("tooltip.mhera.reactor." + key)
                                        && java.util.Arrays.equals(
                                                text.getArgs(), new Object[] {value, max}));
    }

    private static void checkReactorItems(BiConsumer<String, Boolean> check) {
        var fresh = stack("uranium_fuel_rod");
        var rod = worn("uranium_fuel_rod", 5_000);
        var lastCycle = worn("quad_mox_fuel_rod", 9_999);
        check.accept(
                "reactor-fuel-durability",
                !fresh.isBarVisible()
                        && reactorTooltip(fresh, "fuel", 20_000, 20_000)
                        && rod.isBarVisible()
                        && rod.getBarWidth() == 10
                        && reactorTooltip(rod, "fuel", 15_000, 20_000)
                        && lastCycle.getBarWidth() == 1
                        && reactorTooltip(lastCycle, "fuel", 1, 10_000));
        var vent = worn("heat_vent", 750);
        var fullCell = worn("reactor_coolant_cell", 10_000);
        check.accept(
                "reactor-cooling-capacity",
                vent.isBarVisible()
                        && vent.getBarWidth() == 3
                        && vent.getBarColor() != rod.getBarColor()
                        && reactorTooltip(vent, "heat", 250, 1_000)
                        && reactorTooltip(worn("heat_exchanger", 400), "heat", 2_100, 2_500)
                        && fullCell.isBarVisible()
                        && fullCell.getBarWidth() == 0
                        && reactorTooltip(fullCell, "heat", 0, 10_000)
                        && reactorTooltip(
                                worn("lzh_condensator", 80_000), "heat", 20_000, 100_000));
        check.accept(
                "reactor-component-roles",
                !worn("component_heat_vent", 1).isBarVisible()
                        && !worn("iridium_neutron_reflector", 1).isBarVisible()
                        && !stack("depleted_uranium_fuel_rod").isBarVisible()
                        && reactorTooltip(worn("neutron_reflector", 1), "reflector", 29_999, 30_000)
                        && reactorTooltip(worn("lithium_fuel_rod", 1), "breeder", 1, 9_999));
    }

    private static void interact(
            ServerLevel world, FakePlayer player, BlockPos pos, ItemStack held) {
        player.setPos(pos.getX() + .5, pos.getY() + 1, pos.getZ() + 1.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.gameMode.useItemOn(
                player,
                world,
                held,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
    }

    void warm(ServerLevel level) {
        level.setChunkForced(0, 0, true);
        level.getChunk(0, 0);
    }

    void start(ServerLevel level, BiConsumer<String, Boolean> check) {
        checkReactorItems(check);
        for (int x = -2; x <= 2; x++)
            for (int y = -2; y <= 2; y++)
                for (int z = -2; z <= 2; z++)
                    if (Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) == 2)
                        block(level, SHELL.offset(x, y, z), "reactor_vessel");
        block(level, SHELL, "nuclear_reactor");
        for (var dir : Direction.values()) block(level, SHELL.relative(dir), "reactor_chamber");
        block(level, SHELL.west(2), "reactor_redstone_port");
        block(level, SHELL.east(2), "reactor_access_hatch");
        block(level, SHELL.above(2), "reactor_fluid_port");
        var player = FakePlayerFactory.getMinecraft(level);
        for (String fluid : new String[] {"heavy_water", "sodium_chlorate_solution"}) {
            var support = new BlockPos(11, 227, 7);
            var filled = stack(fluid + "_bucket");
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(support.above(), Blocks.AIR.defaultBlockState());
            player.setPos(support.getX() + .5, support.getY() + 2.2, support.getZ() + .5);
            player.setXRot(90);
            player.setYRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, filled);
            player.gameMode.useItem(player, level, filled, InteractionHand.MAIN_HAND);
            check.accept(
                    "survival-bucket-places-" + fluid,
                    level.getBlockState(support.above()).is(NativeGameplayFixture.block(fluid))
                            && level.getFluidState(support.above()).isSource()
                            && player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET));
            level.setBlockAndUpdate(support.above(), Blocks.AIR.defaultBlockState());
        }
        block(level, STORE, "trade_o_mat");
        level.setBlockAndUpdate(STORE.east(), Blocks.CHEST.defaultBlockState());
        var stock = (Container) level.getBlockEntity(STORE.east());
        stock.setItem(0, new ItemStack(Items.COAL, 4));
        var trade = menu(level, STORE, player);
        trade.getSlot(0).set(new ItemStack(Items.DIAMOND));
        trade.getSlot(1).set(new ItemStack(Items.COAL, 2));
        trade.getSlot(2).set(new ItemStack(Items.DIAMOND, 3));
        trade.getSlot(3).set(new ItemStack(Items.APPLE));
        var electrical = STORE.above(4);
        block(level, electrical, "energy_o_mat");
        level.setBlockAndUpdate(electrical.east(), Blocks.BARREL.defaultBlockState());
        var energyShop = menu(level, electrical, player);
        energyShop.getSlot(0).set(new ItemStack(Items.DIAMOND));
        energyShop.getSlot(2).set(new ItemStack(Items.DIAMOND));
        energyShop.getSlot(3).set(stack("re_battery"));
        var safe = STORE.south(4);
        block(level, safe, "personal_chest");
        interact(level, player, safe, ItemStack.EMPTY);
        var storage = (BoxNode) level.getBlockEntity(safe);
        var outsider =
                FakePlayerFactory.get(
                        level,
                        new com.mojang.authlib.GameProfile(
                                java.util.UUID.fromString("f09bb9c5-ee52-432e-bd5c-5d12e7542db1"),
                                "Guest"));
        check.accept(
                "personal-safe-two-players",
                storage.menu(12, player.getInventory(), 0) != null
                        && storage.menu(13, outsider.getInventory(), 0) == null);
        var outsiderShop = menu(level, STORE, outsider);
        check.accept(
                "customer-cannot-change-price",
                !outsiderShop.getSlot(0).mayPickup(outsider)
                        && !outsiderShop.getSlot(0).mayPlace(new ItemStack(Items.DIRT)));
        var tablet = stack("iodine_tablet");
        tablet.setCount(3);
        com.machinera.mhera.industrial.Radiation.clear(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, tablet);
        tablet.getItem().use(level, player, InteractionHand.MAIN_HAND);
        boolean retained = tablet.getCount() == 3;
        com.machinera.mhera.industrial.Radiation.expose(player, 40, 1);
        tablet.getItem().use(level, player, InteractionHand.MAIN_HAND);
        boolean first =
                tablet.getCount() == 2 && com.machinera.mhera.industrial.Radiation.has(player);
        tablet.getItem().use(level, player, InteractionHand.MAIN_HAND);
        check.accept(
                "native-tablet-twenty-ticks-and-healthy-no-consumption",
                retained
                        && first
                        && tablet.getCount() == 1
                        && !com.machinera.mhera.industrial.Radiation.has(player));
        block(level, INJECTOR.west(), "nuclear_reactor");
        level.setBlockAndUpdate(
                INJECTOR,
                NativeGameplayFixture.block("rci_rsh")
                        .defaultBlockState()
                        .setValue(BlockStateProperties.FACING, Direction.EAST));
        var injector = menu(level, INJECTOR, player);
        injector.getSlot(0).set(new ItemStack(Items.REDSTONE_BLOCK, 2));
        node(level, INJECTOR).receive(8000);
        var grid = menu(level, INJECTOR.west(), player);
        grid.getSlot(0).set(worn("rsh_condensator", 17000));
        grid.getSlot(1).set(worn("rsh_condensator", 17001));
        block(level, PAD, "teleporter");
        block(level, PAD.east(6), "teleporter");
        block(level, PAD.west(), "batbox");
        level.setBlockAndUpdate(
                PAD.west(),
                level.getBlockState(PAD.west())
                        .setValue(BlockStateProperties.FACING, Direction.EAST));
        storage(level, PAD.west()).receive(4_000);
        block(level, PAD.south(), "cesu");
        level.setBlockAndUpdate(
                PAD.south(),
                level.getBlockState(PAD.south())
                        .setValue(BlockStateProperties.FACING, Direction.NORTH));
        storage(level, PAD.south()).receive(10_800);
        var transmitter = stack("frequency_transmitter");
        interact(level, player, PAD, transmitter);
        interact(level, player, PAD.east(6), transmitter);
        level.setBlockAndUpdate(PAD.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var cargo =
                new ItemEntity(
                        level,
                        PAD.getX() + .5,
                        PAD.getY() + 1.02,
                        PAD.getZ() + .5,
                        new ItemStack(Items.IRON_NUGGET, 64));
        cargo.setNoGravity(true);
        cargo.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(cargo);
        NativeGameplayFixture.place(level, player, "iridium_storage_box", PACK);
        var box = (BoxNode) level.getBlockEntity(PACK);
        box.menu(3, player.getInventory(), 0).getSlot(0).set(new ItemStack(Items.EMERALD, 3));
        box.menu(4, player.getInventory(), 2).getSlot(35).set(new ItemStack(Items.DIAMOND, 7));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        var predicted =
                net.minecraft.world.level.block.Block.getDrops(
                        level.getBlockState(PACK),
                        level,
                        PACK,
                        box,
                        player,
                        player.getMainHandItem());
        check.accept(
                "portable-box-loot-table",
                predicted.size() == 1
                        && predicted.get(0).is(NativeGameplayFixture.item("iridium_storage_box")));
        check.accept("mined-portable-box", player.gameMode.destroyBlock(PACK));
        var drops =
                level.getEntitiesOfClass(
                        ItemEntity.class,
                        new AABB(PACK).inflate(2),
                        e -> e.getItem().is(NativeGameplayFixture.item("iridium_storage_box")));
        check.accept("single-box-drop", drops.size() == 1);
        var packed = drops.get(0).getItem().copy();
        drops.get(0).discard();
        NativeGameplayFixture.place(level, player, "iridium_storage_box", PACK, packed);
        var returned = (BoxNode) level.getBlockEntity(PACK);
        check.accept(
                "126-slot-box-first-last-replaced",
                returned.menu(5, player.getInventory(), 0).getSlot(0).getItem().getCount() == 3
                        && returned.menu(6, player.getInventory(), 2)
                                        .getSlot(35)
                                        .getItem()
                                        .getCount()
                                == 7);
        check.accept(
                "iridium-author-grid-18-columns-last-slot",
                returned.menu(7, player.getInventory(), 0).getSlot(125).x == 314
                        && returned.menu(7, player.getInventory(), 0)
                                        .getSlot(125)
                                        .getItem()
                                        .getCount()
                                == 7);
        var bench = PACK.above(3);
        block(level, bench, "industrial_workbench");
        var station = (BoxNode) level.getBlockEntity(bench);
        var work = station.menu(8, player.getInventory(), 0);
        work.getSlot(0).set(new ItemStack(Items.OAK_LOG));
        work.getSlot(9).set(stack("forge_hammer"));
        work.getSlot(10).set(new ItemStack(Items.IRON_INGOT, 2));
        work.getSlot(11).set(stack("cutter"));
        work.getSlot(12).set(stack("copper_plate"));
        work.getSlot(30).set(new ItemStack(Items.CARROT, 4));
        work.broadcastChanges();
        check.accept(
                "author-workbench-three-real-recipes-and-buffer",
                work.slots.size() == 70
                        && work.getSlot(31).getItem().is(Items.OAK_PLANKS)
                        && work.getSlot(32).getItem().is(NativeGameplayFixture.item("iron_plate"))
                        && work.getSlot(33).getItem().is(NativeGameplayFixture.item("copper_cable"))
                        && station.menu(9, player.getInventory(), 0)
                                        .getSlot(30)
                                        .getItem()
                                        .getCount()
                                == 4);
        var hammerResult = work.quickMoveStack(player, 32);
        check.accept(
                "authored-workbench-takes-iron-plate",
                hammerResult.is(NativeGameplayFixture.item("iron_plate")));
        check.accept(
                "authored-workbench-debits-single-ingot",
                work.getSlot(10).getItem().getCount() == 1);
        check.accept(
                "authored-workbench-preserves-tool",
                work.getSlot(9).getItem().is(NativeGameplayFixture.item("forge_hammer")));
        player.setPos(bench.getX() + .5, bench.getY() + 1, bench.getZ() + .5);
        check.accept(
                "author-workbench-clear-grid-reclaims-log",
                work.clickMenuButton(player, 0)
                        && work.getSlot(0).getItem().isEmpty()
                        && quantity(player.getInventory(), Items.OAK_LOG) >= 1);
        var tankPos = PACK.above(6);
        block(level, tankPos, "iridium_tank");
        var tank = (com.machinera.mhera.logistics.TransportNode) level.getBlockEntity(tankPos);
        var tankMenu = tank.createMenu(10, player.getInventory(), player);
        player.setPos(tankPos.getX() + .5, tankPos.getY() + 1, tankPos.getZ() + .5);
        tankMenu.setCarried(new ItemStack(Items.WATER_BUCKET));
        boolean put = tankMenu.clickMenuButton(player, 0) && tankMenu.getCarried().is(Items.BUCKET);
        boolean take =
                tankMenu.clickMenuButton(player, 0) && tankMenu.getCarried().is(Items.WATER_BUCKET);
        check.accept("authored-fluid-well-bucket-roundtrip", put && take);
        boolean refilled =
                tankMenu.clickMenuButton(player, 0) && tankMenu.getCarried().is(Items.BUCKET);
        boolean guiEmptied =
                refilled
                        && tankMenu.clickMenuButton(player, 1)
                        && tank.fluidContents().map(c -> c.amount() == 0).orElse(false)
                        && !tankMenu.clickMenuButton(player, 1);
        check.accept("tank-gui-empty-button-clears-fluid", guiEmptied);
        tankMenu.setCarried(new ItemStack(Items.WATER_BUCKET));
        boolean restocked = tankMenu.clickMenuButton(player, 0);
        level.destroyBlock(tankPos, true, player);
        var droppedTank =
                level.getEntitiesOfClass(ItemEntity.class, new AABB(tankPos).inflate(1.5)).stream()
                        .map(ItemEntity::getItem)
                        .filter(s -> s.is(NativeGameplayFixture.item("iridium_tank")))
                        .findFirst()
                        .orElse(ItemStack.EMPTY);
        boolean retainedOnDrop =
                restocked
                        && !droppedTank.isEmpty()
                        && com.machinera.mhera.logistics.TransportPlatform.tankContainsFluid(
                                droppedTank);
        block(level, tankPos, "iridium_tank");
        NativeGameplayFixture.block("iridium_tank")
                .setPlacedBy(
                        level, tankPos, level.getBlockState(tankPos), player, droppedTank.copy());
        var replacedTank =
                (com.machinera.mhera.logistics.TransportNode) level.getBlockEntity(tankPos);
        boolean restoredOnPlace =
                retainedOnDrop
                        && replacedTank != null
                        && replacedTank.fluidContents().map(c -> c.amount() == 1000).orElse(false);
        var filledInput =
                net.minecraft.world.item.crafting.CraftingInput.of(
                        1, 1, java.util.List.of(droppedTank.copy()));
        boolean craftedEmpty = false;
        if (restoredOnPlace && NativeArmorCheckAccess.hasCraft(level, filledInput)) {
            var emptied = NativeArmorCheckAccess.craft(level, filledInput);
            var emptyInput =
                    net.minecraft.world.item.crafting.CraftingInput.of(
                            1, 1, java.util.List.of(emptied));
            craftedEmpty =
                    emptied.is(NativeGameplayFixture.item("iridium_tank"))
                            && !com.machinera.mhera.logistics.TransportPlatform.tankContainsFluid(
                                    emptied)
                            && !NativeArmorCheckAccess.hasCraft(level, emptyInput);
        }
        level.getEntitiesOfClass(ItemEntity.class, new AABB(tankPos).inflate(1.5))
                .forEach(net.minecraft.world.entity.Entity::discard);
        check.accept("tank-retains-fluid-on-dismantle-and-empties-by-craft", craftedEmpty);
        block(level, TANK, "tank");
        block(level, TANK.below(), "bronze_tank");
        var upgradable =
                ((net.minecraft.world.MenuProvider) level.getBlockEntity(TANK))
                        .createMenu(11, player.getInventory(), player);
        player.setPos(TANK.getX() + .5, TANK.getY() + 1, TANK.getZ() + .5);
        upgradable.setCarried(new ItemStack(Items.WATER_BUCKET));
        var eject = stack("fluid_ejector_upgrade");
        check.accept(
                "standard-tank-four-upgrades-and-real-fluid",
                upgradable.slots.size() == 40
                        && upgradable.getSlot(0).x == 152
                        && upgradable.getSlot(3).y == 62
                        && upgradable.getSlot(0).mayPlace(eject)
                        && !upgradable.getSlot(0).mayPlace(new ItemStack(Items.DIRT))
                        && upgradable.clickMenuButton(player, 0)
                        && upgradable.getCarried().is(Items.BUCKET));
        upgradable.getSlot(0).set(eject);
        var transformer = PACK.above(9);
        block(level, transformer, "lv_transformer");
        player.setPos(transformer.getX() + .5, transformer.getY() + 1, transformer.getZ() + .5);
        var transform = menu(level, transformer, player);
        var previous = player.containerMenu;
        check.accept("inactive-splitter-menu-denied", !transform.clickMenuButton(player, 0));
        player.containerMenu = transform;
        try {
            check.accept(
                    "authored-splitter-control",
                    transform.clickMenuButton(player, 0)
                            && node(level, transformer).energyPorts().inputs().size() == 1
                            && transform.clickMenuButton(player, 0)
                            && node(level, transformer).energyPorts().inputs().size() == 5);
        } finally {
            player.containerMenu = previous;
        }
        var boxPos = PACK.above(11);
        block(level, boxPos, "cesu");
        player.setPos(boxPos.getX() + .5, boxPos.getY() + .5, boxPos.getZ() + .5);
        var storageMenu = menu(level, boxPos, player);
        for (int click = 0; click < 4; click++) storageMenu.clickMenuButton(player, 0);
        check.accept(
                "authored-mv-storage-equipment-and-redstone",
                storageMenu.getSlot(2).x == 8
                        && storageMenu.getSlot(5).x == 62
                        && level.getSignal(boxPos, Direction.NORTH) == 15);
        block(level, CHARGE, "itnt");
        block(level, CHARGE.east(5), "classic_nuke");
        block(level, CHARGE.east(10), "nuke");
        for (int i = 0; i < 3; i++)
            level.setBlockAndUpdate(
                    CHARGE.east(i * 5).below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    void coldTank(ServerLevel level, BiConsumer<String, Boolean> check) {
        var player = FakePlayerFactory.getMinecraft(level);
        player.setPos(TANK.getX() + .5, TANK.getY(), TANK.getZ() + .5);
        var upper =
                ((net.minecraft.world.MenuProvider) level.getBlockEntity(TANK))
                        .createMenu(7, player.getInventory(), player);
        var lower =
                ((net.minecraft.world.MenuProvider) level.getBlockEntity(TANK.below()))
                        .createMenu(8, player.getInventory(), player);
        lower.setCarried(new ItemStack(Items.BUCKET));
        check.accept(
                "standard-tank-ejects-full-bucket-and-keeps-upgrade-on-restart",
                upper.getSlot(0).getItem().is(NativeGameplayFixture.item("fluid_ejector_upgrade"))
                        && lower.clickMenuButton(player, 0)
                        && lower.getCarried().is(Items.WATER_BUCKET));
    }

    void sample(ServerLevel level, int tick, BiConsumer<String, Boolean> check) {
        var player = FakePlayerFactory.getMinecraft(level);
        if (tick == 5) {
            for (int x : new int[] {0, 5}) {
                var actors =
                        level.getEntitiesOfClass(
                                PrimedTnt.class, new AABB(CHARGE.east(x)).inflate(3));
                if (actors.size() != 1)
                    throw new AssertionError(
                            "Missing primed "
                                    + x
                                    + " in native chunk, block="
                                    + level.getBlockState(CHARGE.east(x))
                                    + " signal="
                                    + level.hasNeighborSignal(CHARGE.east(x))
                                    + " entities="
                                    + actors);
                check.accept(
                        "timed-game-entity-" + x,
                        actors.size() == 1
                                && actors.get(0).getFuse() >= (x == 0 ? 53 : 293)
                                && actors.get(0).getFuse() <= (x == 0 ? 60 : 300));
                actors.forEach(e -> e.discard());
            }
            check.accept(
                    "empty-game-charge-stays-placed",
                    level.getBlockState(CHARGE.east(10)).is(NativeGameplayFixture.block("nuke")));
        }
        if (tick == 12) {
            check.accept(
                    "one-payment-4000-fe-credit",
                    node(level, STORE.above(4)).receive(8000) == 4000);
        }
        if (tick == 40) {
            var core = node(level, SHELL);
            var hatch = SHELL.east(2);
            var port = SHELL.above(2);
            check.accept("six-chamber-fluid-mode", core.isFluidReactor() && core.coreWidth() == 9);
            var coolant =
                    new FluidStack(
                            NativeGameplayFixture.block("coolant")
                                    .defaultBlockState()
                                    .getFluidState()
                                    .getType(),
                            1000);
            check.accept(
                    "fluid-port-preview-then-fill",
                    NativeTransferAccess.fill(level, port, Direction.UP, coolant, true) == 1000
                            && core.coolantAmount(false) == 0
                            && NativeTransferAccess.fill(level, port, Direction.UP, coolant, false)
                                    == 1000
                            && core.coolantAmount(false) == 1000);
            check.accept(
                    "fluid-hatch-refuses-preheated-parts",
                    NativeTransferAccess.insert(
                                    level,
                                    hatch,
                                    Direction.EAST,
                                    worn("reactor_coolant_cell", 5000),
                                    false)
                            == 0);
            check.accept(
                    "access-hatch-loads-native-fuel",
                    NativeTransferAccess.insert(
                                    level, hatch, Direction.EAST, stack("uranium_fuel_rod"), false)
                            == 1);
            menu(level, SHELL, player).getSlot(1).set(stack("reactor_heat_vent"));
            level.setBlockAndUpdate(SHELL.west(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
            var forSale = menu(level, STORE.above(4), player).getSlot(3).getItem();
            check.accept(
                    "energy-shop-gives-only-purchased-fe",
                    com.machinera.mhera.gameplay.PortableGear.stored(forSale) == 4000
                            && node(level, STORE.above(4)).storedEu() == 0
                            && quantity(
                                            (Container) level.getBlockEntity(STORE.above(4).east()),
                                            Items.DIAMOND)
                                    == 1);
            var cashier = menu(level, STORE, player);
            check.accept(
                    "shop-refuses-delivery-on-full-output",
                    cashier.getSlot(2).getItem().getCount() == 3);
            cashier.getSlot(3).set(ItemStack.EMPTY);
            var i = menu(level, INJECTOR, player);
            check.accept(
                    "injector-exact-threshold-material-and-charge",
                    node(level, INJECTOR.west()).componentUse(0) == 17000
                            && node(level, INJECTOR.west()).componentUse(1) == 0
                            && node(level, INJECTOR).storedEu() == 4000
                            && i.getSlot(0).getItem().getCount() == 1);
            var moved =
                    level.getEntitiesOfClass(
                            ItemEntity.class,
                            new AABB(PAD.east(6)).inflate(2),
                            e -> e.getItem().is(Items.IRON_NUGGET));
            check.accept(
                    "teleporter-linked-pair-item-13928-fe",
                    moved.size() == 1
                            && storage(level, PAD.west()).energy() == 0
                            && storage(level, PAD.south()).energy() == 0
                            && node(level, PAD).storedEu() == 872);
        }
        if (tick == 55) {
            var single =
                    new ItemEntity(
                            level,
                            PAD.getX() + .5,
                            PAD.getY() + 1.02,
                            PAD.getZ() + .5,
                            new ItemStack(Items.REDSTONE));
            single.setNoGravity(true);
            single.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(single);
        }
        if (tick == 85) {
            check.accept(
                    "teleporter-single-item-costs-136-fe",
                    !level.getEntitiesOfClass(
                                            ItemEntity.class,
                                            new AABB(PAD.east(6)).inflate(2),
                                            e -> e.getItem().is(Items.REDSTONE))
                                    .isEmpty()
                            && storage(level, PAD.west()).energy() == 0
                            && storage(level, PAD.south()).energy() == 0
                            && node(level, PAD).storedEu() == 736);
        }
        if (tick == 160) {
            var core = node(level, SHELL);
            check.accept(
                    "fluid-reactor-reference-six-cycles",
                    core.componentUse(0) == 6
                            && core.hullHeat() == 0
                            && core.coolantAmount(false) == 952
                            && core.coolantAmount(true) == 48
                            && core.offer() == 0);
            var cashier = menu(level, STORE, player);
            var stock = (Container) level.getBlockEntity(STORE.east());
            check.accept(
                    "shop-two-complete-payments-out-of-stock-stops",
                    cashier.getSlot(2).getItem().getCount() == 1
                            && cashier.getSlot(3).getItem().getCount() == 4
                            && quantity(stock, Items.DIAMOND) == 2
                            && quantity(stock, Items.COAL) == 0);
            level.removeBlock(SHELL.offset(2, -2, 1), false);
        }
        if (tick == 195)
            check.accept(
                    "missing-shell-wall-disables-fluid-port",
                    !node(level, SHELL).isFluidReactor()
                            && NativeTransferAccess.fill(
                                            level,
                                            SHELL.above(2),
                                            Direction.UP,
                                            new FluidStack(
                                                    NativeGameplayFixture.block("coolant")
                                                            .defaultBlockState()
                                                            .getFluidState()
                                                            .getType(),
                                                    100),
                                            false)
                                    == 0);
    }
}
