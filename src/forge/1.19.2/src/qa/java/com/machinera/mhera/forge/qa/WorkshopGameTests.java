package com.machinera.mhera.forge.qa;

import static com.machinera.mhera.forge.qa.PlayableGameTests.check;
import static com.machinera.mhera.forge.qa.PlayableGameTests.machine;
import static com.machinera.mhera.forge.qa.PlayableGameTests.place;
import static com.machinera.mhera.forge.qa.PlayableGameTests.player;
import static com.machinera.mhera.forge.qa.PlayableGameTests.stack;

import com.machinera.mhera.forge.equipment.ForgeGear;
import com.machinera.mhera.industrial.WorkshopMenu;
import com.machinera.mhera.power.WorldPowerPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/** Exercises advanced recipes with actual Forge world inputs. */
@GameTestHolder("mhera_qa")
@PrefixGameTestTemplate(false)
public final class WorkshopGameTests {
    private WorkshopGameTests() {}

    /** Opens a scrap box by hand and with a real dispenser powered by redstone. */
    @GameTest(template = "smoke")
    public static void scrapBoxOpensByHandAndDispenser(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = helper.absolutePos(new BlockPos(2, 3, 2));
        var owner = player(helper, base);
        var box = stack("scrap_box");
        box.setCount(2);
        owner.setItemInHand(InteractionHand.MAIN_HAND, box);
        box.getItem().use(level, owner, InteractionHand.MAIN_HAND);
        var handArea = AABB.ofSize(owner.position(), 3, 5, 3);
        var manual = level.getEntitiesOfClass(ItemEntity.class, handArea);
        check(
                helper,
                owner.getMainHandItem().getCount() == 1
                        && manual.size() == 1
                        && manual.get(0).getItem().getCount() == 1
                        && !manual.get(0).getItem().is(box.getItem()),
                "Native item use consumed one box and dropped one real reward");
        for (var entity : manual) {
            entity.discard();
        }
        level.setBlockAndUpdate(
                base,
                Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
        var dispenser = (DispenserBlockEntity) level.getBlockEntity(base);
        dispenser.setItem(0, new ItemStack(box.getItem(), 2));
        level.setBlockAndUpdate(base.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.succeedWhen(
                () -> {
                    var output =
                            level.getEntitiesOfClass(
                                    ItemEntity.class,
                                    AABB.ofSize(Vec3.atCenterOf(base.above()), 3, 4, 3));
                    check(
                            helper,
                            dispenser.getItem(0).getCount() == 1
                                    && output.size() == 1
                                    && output.get(0).getItem().getCount() == 1
                                    && !output.get(0).getItem().is(box.getItem()),
                            "Redstone caused the vanilla dispenser to spend one box and eject one reward");
                });
    }

    /**
     * Sends exactly one coal's production through installed copper cable and extrudes a real ingot.
     */
    @GameTest(template = "smoke", timeoutTicks = 440)
    public static void metalFormerWithNativeGrid(GameTestHelper helper) {
        var source = helper.absolutePos(new BlockPos(0, 2, 0));
        var cable = source.relative(Direction.EAST);
        var former = cable.relative(Direction.EAST);
        var player = player(helper, cable);
        place(helper, player, source, stack("generator"));
        place(helper, player, cable, stack("insulated_copper_cable"));
        place(helper, player, former, stack("metal_former"));
        check(
                helper,
                items(helper, former, Direction.UP)
                        .insertItem(0, new ItemStack(Items.COPPER_INGOT), false)
                        .isEmpty(),
                "Former accepted an ingot");
        check(
                helper,
                items(helper, source, Direction.UP)
                        .insertItem(0, new ItemStack(Items.COAL), false)
                        .isEmpty(),
                "Generator accepted coal");
        helper.succeedWhen(
                () -> {
                    var sourceTag =
                            machine(helper, source).saveWithoutMetadata().getCompound("generator");
                    check(helper, sourceTag.getInt("fuel_ticks") == 0, "Await final burned tick");
                    var output = items(helper, former, Direction.DOWN).getStackInSlot(0);
                    check(
                            helper,
                            output.is(stack("copper_cable").getItem()) && output.getCount() == 3,
                            "Default extrusion produced three uninsulated copper cables");
                    check(
                            helper,
                            sourceTag.getLong("fe") == 0
                                    && machine(helper, former).saveWithoutMetadata().getLong("fe")
                                            == 8000,
                            "One 16000-FE coal paid exactly 8000 FE for the 200-tick metal former job");
                });
    }

    /** Validates a water gate and all three ore-washing outputs. */
    @GameTest(template = "smoke", timeoutTicks = 560)
    public static void oreWasherNativeWaterGate(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        place(helper, player(helper, pos), pos, stack("ore_washing_plant"));
        var washer = machine(helper, pos);
        var loaded = washer.saveWithoutMetadata();
        loaded.putLong("fe", 64_000L);
        washer.load(loaded);
        check(
                helper,
                items(helper, pos, Direction.UP)
                        .insertItem(0, stack("crushed_copper"), false)
                        .isEmpty(),
                "First input accepted crushed copper");
        helper.runAfterDelay(
                3,
                () -> {
                    var dry = washer.saveWithoutMetadata();
                    check(
                            helper,
                            dry.getInt("mhera_progress") == 0 && dry.getLong("fe") == 64_000,
                            "Dry washer preserved energy and input");
                    var port =
                            washer.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH)
                                    .orElseThrow(
                                            () -> new AssertionError("Washer has no water port"));
                    check(
                            helper,
                            port.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.SIMULATE) == 0,
                            "Washer rejected lava");
                    check(
                            helper,
                            port.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE)
                                    == 1000,
                            "Native port filled 1000 mB of water");
                });
        helper.succeedWhen(
                () -> {
                    var output = items(helper, pos, Direction.DOWN);
                    check(
                            helper,
                            output.getStackInSlot(0).is(stack("purified_copper").getItem())
                                    && output.getStackInSlot(0).getCount() == 1,
                            "One purified copper");
                    check(
                            helper,
                            output.getStackInSlot(1).is(stack("small_copper_dust").getItem())
                                    && output.getStackInSlot(1).getCount() == 2,
                            "Two small copper dust");
                    check(
                            helper,
                            output.getStackInSlot(2).is(stack("stone_dust").getItem())
                                    && output.getStackInSlot(2).getCount() == 1,
                            "One stone dust");
                    check(
                            helper,
                            washer.saveWithoutMetadata()
                                            .getCompound("mhera_input_fluid")
                                            .getInt("Amount")
                                    == 900,
                            "Job consumed 100 mB and left 900 mB");
                });
    }

    /** Single transfers must remain visible briefly without repeating the transfer. */
    @GameTest(template = "smoke", timeoutTicks = 30)
    public static void machineActivityPulses(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = helper.absolutePos(new BlockPos(1, 4, 1));
        level.setBlockAndUpdate(
                generator, PlayableGameTests.block("creative_generator").defaultBlockState());
        var source = (WorldPowerPort) machine(helper, generator);
        var active = BooleanProperty.create("active");
        check(helper, source.extractFe(1, true) == 1, "Simulation reports the available FE");

        var valve = helper.absolutePos(new BlockPos(3, 4, 2));
        var menu = menu(helper, valve, "fluid_regulator");
        var output =
                valve.relative(level.getBlockState(valve).getValue(BlockStateProperties.FACING));
        level.setBlockAndUpdate(output, PlayableGameTests.block("iron_tank").defaultBlockState());
        var node = machine(helper, valve);
        var data = node.saveWithoutMetadata();
        var water = new CompoundTag();
        water.putString("FluidName", "minecraft:water");
        water.putInt("Amount", 50);
        data.put("mhera_input_fluid", water);
        data.putInt("mhera_mode", 1);
        data.putLong("fe", 100);
        node.load(data);
        helper.runAfterDelay(
                4,
                () -> {
                    check(
                            helper,
                            !level.getBlockState(generator).getValue(active),
                            "A simulated draw cannot animate the source");
                    check(helper, source.extractFe(1, false) == 1, "A real draw supplies FE");
                    check(
                            helper,
                            menu.active() && menu.energy() == 60 && menu.tank(0).amount() == 0,
                            "A single valve pulse is visible after dispensing the last 50 mB");
                });
        helper.runAfterDelay(
                7,
                () ->
                        check(
                                helper,
                                level.getBlockState(generator).getValue(active),
                                "Supply remains visible after a real draw"));
        helper.runAfterDelay(
                15,
                () -> {
                    check(
                            helper,
                            !level.getBlockState(generator).getValue(active)
                                    && !menu.active()
                                    && menu.energy() == 60,
                            "Both stop without another transfer or energy charge");
                    helper.succeed();
                });
    }

    /** Exercises real redstone, the heater limit, a hot batch and both ways to lose standby. */
    @GameTest(template = "smoke", timeoutTicks = 40)
    public static void centrifugeRedstoneStandby(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 4, 1));
        var menu = menu(helper, pos, "centrifuge");
        var node = machine(helper, pos);
        var level = helper.getLevel();
        setEnergy(helper, pos, 100);
        level.setBlockAndUpdate(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.runAfterDelay(
                4,
                () -> {
                    check(
                            helper,
                            menu.heat() > 0
                                    && menu.energy() == 100 - 4 * menu.heat()
                                    && menu.progress() == 0,
                            "Redstone preheats an empty centrifuge for 4 FE per HU");
                    var state = node.saveWithoutMetadata();
                    state.putInt("mhera_heat", 5000);
                    state.putLong("fe", 432);
                    node.load(state);
                });
        helper.runAfterDelay(
                8,
                () -> {
                    check(
                            helper,
                            menu.heat() == 5001 && menu.energy() == 416,
                            "Reaching and holding one HU above the hottest recipe costs 4 FE/t");
                    menu.getSlot(0).set(stack("crushed_tin"));
                    var state = node.saveWithoutMetadata();
                    state.putString("mhera_recipe", "centrifuge/crushed_tin_to_tin_dust");
                    state.putInt("mhera_progress", 498);
                    state.putInt("mhera_work_duration", 500);
                    node.load(state);
                });
        helper.runAfterDelay(
                12,
                () -> {
                    check(
                            helper,
                            menu.heat() == 5001
                                    && menu.energy() == 20
                                    && menu.getSlot(0).getItem().isEmpty()
                                    && menu.getSlot(9).getItem().is(stack("tin_dust").getItem()),
                            "Two tin ticks (196 + 192 FE) and two standby ticks preserve full heat");
                    level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                });
        helper.runAfterDelay(
                14,
                () -> {
                    check(
                            helper,
                            menu.heat() == 4999 && menu.energy() == 20,
                            "Removing redstone cools the idle machine without charging it");
                    setEnergy(helper, pos, 3);
                    level.setBlockAndUpdate(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                });
        helper.runAfterDelay(
                16,
                () -> {
                    check(
                            helper,
                            menu.heat() == 4997 && menu.energy() == 3,
                            "Redstone alone cannot heat or hold temperature with less than 4 FE");
                    helper.succeed();
                });
    }

    /** A blocked centrifuge and an inverted induction furnace share one real redstone input. */
    @GameTest(template = "smoke", timeoutTicks = 20)
    public static void blockedCentrifugeAndInvertedFurnace(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(0, 4, 1));
        var centrifuge = menu(helper, pos, "centrifuge");
        var furnace = menu(helper, pos.east(2), "induction_furnace");
        setEnergy(helper, pos, 100);
        setEnergy(helper, pos.east(2), 100);
        centrifuge.getSlot(0).set(stack("crushed_tin"));
        for (int slot = 9; slot <= 11; slot++) {
            centrifuge.getSlot(slot).set(new ItemStack(Items.STONE, 64));
        }
        var inverter = stack("redstone_inverter_upgrade");
        check(helper, furnace.getSlot(18).mayPlace(inverter), "Induction accepts the inverter");
        furnace.getSlot(18).set(inverter);
        helper.runAfterDelay(
                3,
                () -> {
                    check(
                            helper,
                            centrifuge.heat() == 0
                                    && centrifuge.energy() == 100
                                    && furnace.heat() > 0,
                            "Only the inverted furnace preheats without a signal");
                    helper.getLevel()
                            .setBlockAndUpdate(
                                    pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                });
        helper.runAfterDelay(
                8,
                () -> {
                    check(
                            helper,
                            centrifuge.heat() == 5
                                    && centrifuge.energy() == 80
                                    && centrifuge.progress() == 0
                                    && centrifuge
                                            .getSlot(0)
                                            .getItem()
                                            .is(stack("crushed_tin").getItem())
                                    && furnace.heat() == 0,
                            "Redstone warms only the centrifuge, leaving its blocked input intact");
                    helper.succeed();
                });
    }

    /** Samples one centrifuge batch against the independently measured preheated FE ledger. */
    @GameTest(template = "smoke", timeoutTicks = 530)
    public static void preheatedCentrifugeBatch(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 4, 1));
        place(helper, player(helper, pos), pos, stack("centrifuge"));
        var centrifuge = machine(helper, pos);
        var state = centrifuge.saveWithoutMetadata();
        state.putLong("fe", 192_000L);
        state.putInt("mhera_heat", 1000);
        centrifuge.load(state);
        check(
                helper,
                items(helper, pos, Direction.UP)
                        .insertItem(0, stack("crushed_tin"), false)
                        .isEmpty(),
                "Centrifuge accepted crushed tin");
        helper.succeedWhen(
                () -> {
                    var output = items(helper, pos, Direction.DOWN);
                    check(
                            helper,
                            output.getStackInSlot(0).is(stack("tin_dust").getItem()),
                            "Centrifuge tin dust");
                    check(
                            helper,
                            output.getStackInSlot(1).is(stack("small_iron_dust").getItem()),
                            "Small iron dust");
                    check(
                            helper,
                            output.getStackInSlot(2).is(stack("stone_dust").getItem()),
                            "Stone dust");
                    var saved = centrifuge.saveWithoutMetadata();
                    check(
                            helper,
                            saved.getLong("fe") == 94_004 && saved.getInt("mhera_heat") == 1001,
                            "500 native job ticks used exactly 97996 FE including heat support");
                });
    }

    /** Fits an actual native upgrade item and checks its duration and exact paid FE balance. */
    @GameTest(template = "smoke", timeoutTicks = 165)
    public static void overclockedFormerPaysRealFe(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 4, 1));
        var owner = player(helper, pos);
        place(helper, owner, pos, stack("metal_former"));
        var former = machine(helper, pos);
        var saved = former.saveWithoutMetadata();
        saved.putLong("fe", 16_000L);
        former.load(saved);
        var menu = ((MenuProvider) former).createMenu(4, owner.getInventory(), owner);
        var upgrade = stack("overclocker_upgrade");
        check(
                helper,
                menu.getSlot(18).mayPlace(upgrade),
                "Allows the speed upgrade in its native menu");
        check(
                helper,
                !menu.getSlot(18).mayPlace(stack("fluid_ejector_upgrade")),
                "Dry processor rejects the fluid upgrade");
        menu.getSlot(18).set(upgrade);
        check(
                helper,
                items(helper, pos, Direction.UP)
                        .insertItem(0, new ItemStack(Items.COPPER_INGOT), false)
                        .isEmpty(),
                "Native ingot accepted");
        helper.succeedWhen(
                () -> {
                    var result = items(helper, pos, Direction.DOWN).getStackInSlot(0);
                    check(
                            helper,
                            result.is(stack("copper_cable").getItem()) && result.getCount() == 3,
                            "One overclocker yields the actual job before tick 165");
                    check(
                            helper,
                            former.saveWithoutMetadata().getLong("fe") == 7040,
                            "Paid exactly 140 ticks at 64 FE");
                });
    }

    /** Tracks completed native coal conversion into 8,000 stored heat and one observed ash. */
    @GameTest(template = "smoke", timeoutTicks = 430)
    public static void nativeSolidHeatWithoutConsumer(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 4, 1));
        place(helper, player(helper, pos), pos, stack("solid_heat_generator"));
        var source = machine(helper, pos);
        check(
                helper,
                ItemHandlerHelper.insertItemStacked(
                                items(helper, pos, Direction.NORTH),
                                new ItemStack(Items.COAL),
                                false)
                        .isEmpty(),
                "Heat source accepted coal");
        helper.succeedWhen(
                () -> {
                    var saved = source.saveWithoutMetadata();
                    var ash = items(helper, pos, Direction.DOWN).getStackInSlot(0);
                    check(
                            helper,
                            saved.getInt("mhera_heat") == 8000
                                    && saved.getInt("mhera_heat_fuel") == 0
                                    && ash.is(stack("ashes").getItem())
                                    && ash.getCount() == 1,
                            "One coal supplied 400 work ticks and 8000 buffered heat");
                });
    }

    /** Verifies live GUI heat output synchronization and Q = I^2 * R * t current gear scaling. */
    @GameTest(template = "smoke", timeoutTicks = 40)
    public static void electricHeaterJouleModesAndLiveGuiSync(GameTestHelper helper) {
        var heaterPos = helper.absolutePos(new BlockPos(1, 2, 1));
        var furnacePos = heaterPos.east();
        var owner = player(helper, heaterPos);
        var world = helper.getLevel();
        place(helper, owner, heaterPos, stack("electric_heat_generator"));
        place(helper, owner, furnacePos, stack("blast_furnace"));
        world.setBlockAndUpdate(
                heaterPos,
                world.getBlockState(heaterPos)
                        .setValue(BlockStateProperties.FACING, Direction.EAST));
        world.setBlockAndUpdate(
                furnacePos,
                world.getBlockState(furnacePos)
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        setEnergy(helper, heaterPos, 40_000);
        var menu =
                (WorkshopMenu)
                        ((MenuProvider) machine(helper, heaterPos))
                                .createMenu(1, owner.getInventory(), owner);
        check(
                helper,
                menu.heatOutput() == 0 && menu.maxHeatOutput() == 0 && menu.heaterCoils() == 0,
                "Open-circuit heater with zero coils reports 0 / 0 HU/t");
        var coils = stack("coil");
        coils.setCount(5);
        menu.getSlot(4).set(coils);
        check(
                helper,
                menu.heaterCoils() == 5 && menu.maxHeatOutput() == 40,
                "5 coils (10 ohms) at default 2 A report 40 HU/t rated output");
        helper.runAfterDelay(
                4,
                () -> {
                    check(
                            helper,
                            menu.heatOutput() == 40 && menu.maxHeatOutput() == 40,
                            "Active 2 A heater syncs 40 / 40 HU/t to its GUI menu");
                    check(
                            helper,
                            menu.clickMenuButton(owner, 0),
                            "Mode button switches current gear from 2 A to 3 A");
                    check(
                            helper,
                            menu.maxHeatOutput() == 90,
                            "5 coils (10 ohms) at 3 A report 90 HU/t rated output");
                    helper.runAfterDelay(
                            4,
                            () -> {
                                check(
                                        helper,
                                        menu.heatOutput() == 90 && menu.maxHeatOutput() == 90,
                                        "Active 3 A heater syncs 90 / 90 HU/t to its GUI menu");
                                helper.succeed();
                            });
                });
    }

    /**
     * Exercises the actual discharge and generator charge slots, including cross-battery
     * compatibility and capacity.
     */
    @GameTest(template = "smoke")
    public static void portableEnergyThroughWorkshopMenus(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        var former = menu(helper, pos, "metal_former");
        var induction = menu(helper, pos.east(), "induction_furnace");
        var generator = menu(helper, pos.above(3), "semifluid_generator");
        var owner = player(helper, pos);
        setEnergy(helper, pos, 15_840);
        setEnergy(helper, pos.above(3), 1400);
        put(owner, former, 26, battery("advanced_re_battery", 4000));
        check(
                helper,
                former.getSlot(26).getItem().is(stack("advanced_re_battery").getItem())
                        && former.getCarried().isEmpty(),
                "An advanced FE battery can supply a metal former without a tier gate");
        put(owner, induction, 26, battery("advanced_re_battery", 1000));
        put(owner, generator, 26, battery("re_battery", 39_920));
        helper.runAfterDelay(
                4,
                () -> {
                    check(
                            helper,
                            former.energy() == 16_000 && batteryEnergy(former) == 3840,
                            "Metal former stopped exactly at its 16000 FE capacity");
                    check(
                            helper,
                            induction.energy() == 1000 && batteryEnergy(induction) == 0,
                            "Induction furnace received the exact FE battery debit");
                    check(
                            helper,
                            generator.energy() == 1320 && batteryEnergy(generator) == 40_000,
                            "Generator charged its battery to capacity with an exact 80 FE debit");
                    var formerBlock = machine(helper, pos);
                    formerBlock.load(formerBlock.saveWithoutMetadata());
                    check(
                            helper,
                            former.energy() == 16_000 && batteryEnergy(former) == 3840,
                            "The former reload retained its battery and energy together");
                    helper.succeed();
                });
    }

    /** Pumps a real source through the authored menu, preserving a blocked container result. */
    @GameTest(template = "smoke")
    public static void pumpFillsContainersWithBackpressure(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        var menu = menu(helper, pos, "pump");
        var world = helper.getLevel();
        var owner = player(helper, pos);
        world.setBlockAndUpdate(
                pos,
                world.getBlockState(pos).setValue(BlockStateProperties.FACING, Direction.DOWN));
        world.setBlockAndUpdate(pos.below(), Blocks.WATER.defaultBlockState());
        put(owner, menu, 0, stack("empty_cell"));
        menu.getSlot(9).set(new ItemStack(Items.WATER_BUCKET));
        put(owner, menu, 18, stack("overclocker_upgrade"));
        put(owner, menu, 19, stack("transformer_upgrade"));
        put(owner, menu, 20, stack("energy_storage_upgrade"));
        put(owner, menu, 21, stack("fluid_ejector_upgrade"));
        put(owner, menu, 26, battery("advanced_re_battery", 2000));
        helper.runAfterDelay(
                25,
                () -> {
                    check(
                            helper,
                            menu.capacity() == 40_182 && menu.energy() == 1818,
                            "Pump paid exactly 14 ticks × 13 FE with working upgrades");
                    check(
                            helper,
                            menu.tank(0).amount() == 1000
                                    && !world.getFluidState(pos.below()).isSource()
                                    && menu.getSlot(0).getItem().is(stack("empty_cell").getItem()),
                            "Blocked result conserved the basic shell and water taken from the world");
                    menu.clicked(9, 0, ClickType.PICKUP, owner);
                    check(
                            helper,
                            menu.getCarried().is(Items.WATER_BUCKET),
                            "The existing container can be collected from the actual output");
                    helper.runAfterDelay(
                            3,
                            () -> {
                                check(
                                        helper,
                                        menu.tank(0).amount() == 0
                                                && menu.energy() == 1818
                                                && menu.getSlot(0).getItem().isEmpty()
                                                && menu.getSlot(9)
                                                        .getItem()
                                                        .is(stack("basic_water_cell").getItem()),
                                        "Free output made exactly one basic water cell from one stored liter");
                                helper.succeed();
                            });
                });
    }

    private static WorkshopMenu menu(GameTestHelper helper, BlockPos pos, String id) {
        var owner = player(helper, pos);
        place(helper, owner, pos, stack(id));
        return (WorkshopMenu)
                ((MenuProvider) machine(helper, pos)).createMenu(1, owner.getInventory(), owner);
    }

    private static void put(Player player, WorkshopMenu menu, int slot, ItemStack stack) {
        menu.setCarried(stack);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
    }

    private static void setEnergy(GameTestHelper helper, BlockPos pos, int amount) {
        var node = machine(helper, pos);
        var nbt = node.saveWithoutMetadata();
        nbt.putLong("fe", amount);
        node.load(nbt);
    }

    private static ItemStack battery(String item, int charge) {
        var battery = stack(item);
        battery.getOrCreateTag().putLong("mhera_fe", charge);
        return battery;
    }

    private static double batteryEnergy(WorkshopMenu menu) {
        return ForgeGear.stored(menu.getSlot(26).getItem());
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos pos, Direction side) {
        return machine(helper, pos)
                .getCapability(ForgeCapabilities.ITEM_HANDLER, side)
                .orElseThrow(() -> new AssertionError("Missing workshop item port at " + pos));
    }
}
