package com.machinera.mhera.gametest;

import com.machinera.mhera.gameplay.IndustrialMachine;
import com.machinera.mhera.gameplay.PortableGear;
import com.machinera.mhera.industrial.PowerNode;
import com.machinera.mhera.industrial.WorkshopNode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * End-to-end solo production line and missing-category verification on the packaged production JAR:
 * Solar + Coal + Transformer cascade + Fluid Pump/Pipe/Geothermal + Macerator -> Item Pipe ->
 * Electric Furnace -> Item Pipe -> Metal Former -> Output Chest + Centrifuge + Recycler (blacklist
 * + scrap) + Mass Fabricator (scrap amplifier -> UU-Matter) + Chainsaw + cold JVM save/reload.
 */
final class SoloProductionLineChecks {
    private static final Path RECORD = Path.of("solo-line-before-restart.properties");

    // Solar branch (open sky)
    private static final BlockPos SOLAR = new BlockPos(18, 115, 18);
    private static final BlockPos SOLAR_CABLE = SOLAR.east();
    private static final BlockPos SOLAR_BATBOX = SOLAR_CABLE.east();

    // Fluid pump -> fluid pipe (pump cover) -> geothermal -> batbox
    private static final BlockPos LAVA_PUMP = new BlockPos(18, 104, 19);
    private static final BlockPos PUMP_BATBOX = LAVA_PUMP.west();
    private static final BlockPos LAVA_PIPE = LAVA_PUMP.east();
    private static final BlockPos GEO_GEN = LAVA_PIPE.east();
    private static final BlockPos GEO_BATBOX = GEO_GEN.east();

    // Multi-stage chained production line + transformer cascade
    private static final BlockPos LINE_GEN = new BlockPos(18, 104, 25);
    private static final BlockPos LINE_BATBOX = new BlockPos(20, 104, 25);
    private static final BlockPos LINE_MFE = new BlockPos(22, 104, 23);
    private static final BlockPos LINE_MV_TX = LINE_MFE.east();
    private static final BlockPos LINE_CESU = LINE_MV_TX.east();
    private static final BlockPos LINE_LV_TX = LINE_CESU.east();

    private static final BlockPos INPUT_CHEST = new BlockPos(20, 104, 26);
    private static final BlockPos STAGE1_MACERATOR = INPUT_CHEST.east();
    private static final BlockPos PIPE_1 = STAGE1_MACERATOR.east();
    private static final BlockPos STAGE2_FURNACE = PIPE_1.east();
    private static final BlockPos PIPE_2 = STAGE2_FURNACE.east();
    private static final BlockPos STAGE3_FORMER = PIPE_2.east();
    private static final BlockPos OUTPUT_CHEST = STAGE3_FORMER.east();

    // Additional machines & tools
    private static final BlockPos CENTRIFUGE_MFE = new BlockPos(29, 104, 20);
    private static final BlockPos CENTRIFUGE = CENTRIFUGE_MFE.east();
    private static final BlockPos RECYCLER_BATBOX = new BlockPos(29, 104, 24);
    private static final BlockPos RECYCLER = RECYCLER_BATBOX.east();
    private static final BlockPos MASS_MFSU = new BlockPos(29, 104, 28);
    private static final BlockPos MASS_FAB = MASS_MFSU.east();
    private static final BlockPos CHAINSAW_LOG = new BlockPos(34, 104, 20);

    private boolean blacklistChecked;
    private boolean recyclerDone;
    private boolean solarDone;
    private boolean geoDone;
    private boolean pipelineDone;
    private boolean centrifugeDone;
    private boolean massFabDone;
    private int coldTargetPlates;

    void start(ServerLevel level, boolean read, BiConsumer<String, Boolean> check) {
        level.setChunkForced(1, 1, true);
        level.setChunkForced(2, 1, true);
        level.getChunk(1, 1);
        level.getChunk(2, 1);
        var server = level.getServer();
        var commands = server.getCommands();
        var console = server.createCommandSourceStack().withSuppressedOutput();
        commands.performPrefixedCommand(console, "time set noon");
        commands.performPrefixedCommand(console, "weather clear");

        var player = FakePlayerFactory.getMinecraft(level);
        if (read) {
            startCold(level, player, check);
            return;
        }

        setupSolar(level, player);
        setupFluidGeoBranch(level, player, check);
        setupChainedProductionLine(level, player, check);
        setupCentrifugeRecyclerMassFab(level, player, check);
        verifyChainsaw(level, player, check);
    }

    private void setupSolar(ServerLevel level, FakePlayer player) {
        NativeGameplayFixture.place(level, player, "solar_generator", SOLAR);
        NativeGameplayFixture.place(level, player, "insulated_copper_cable", SOLAR_CABLE);
        placeFacing(level, SOLAR_BATBOX, "batbox", Direction.SOUTH);
    }

    private void setupFluidGeoBranch(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        var basinCenter = LAVA_PUMP.below();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlockAndUpdate(
                        basinCenter.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                if (dx != 0 || dz != 0) {
                    level.setBlockAndUpdate(
                            basinCenter.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(basinCenter, Blocks.LAVA.defaultBlockState());
        placeFacing(level, LAVA_PUMP, "pump", Direction.DOWN);
        var pumpPower = new ItemStack(NativeGameplayFixture.item("batbox"));
        pumpPower.set(EnergyTierChecks.energyComponent(), 10_000.0);
        NativeGameplayFixture.place(level, player, "batbox", PUMP_BATBOX, pumpPower);
        setFacing(level, PUMP_BATBOX, Direction.EAST);

        NativeGameplayFixture.place(level, player, "steel_fluid_pipe_medium", LAVA_PIPE);
        placeFacing(level, GEO_GEN, "geo_generator", Direction.SOUTH);
        placeFacing(level, GEO_BATBOX, "batbox", Direction.SOUTH);

        var cover = new ItemStack(NativeGameplayFixture.item("pump_cover_lv"));
        player.setPos(LAVA_PIPE.getX() - 1.5, LAVA_PIPE.getY(), LAVA_PIPE.getZ() + 0.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, cover);
        var hit =
                new BlockHitResult(
                        Vec3.atCenterOf(LAVA_PIPE).add(-0.5, 0, 0),
                        Direction.WEST,
                        LAVA_PIPE,
                        false);
        player.gameMode.useItemOn(player, level, cover, InteractionHand.MAIN_HAND, hit);
        check.accept("solo-lava-pipe-pump-cover-installed", cover.isEmpty());
    }

    private void setupChainedProductionLine(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        // Power spine: Generator + BatBox AND MFE -> MV Transformer -> CESU -> LV Transformer ->
        // insulated copper cable bus
        placeFacing(level, LINE_GEN, "generator", Direction.SOUTH);
        machine(level, LINE_GEN).setItem(0, new ItemStack(Items.COAL, 8));
        NativeGameplayFixture.place(level, player, "insulated_copper_cable", LINE_GEN.east());
        placeFacing(level, LINE_BATBOX, "batbox", Direction.EAST);

        var mfeStack = new ItemStack(NativeGameplayFixture.item("mfe"));
        mfeStack.set(EnergyTierChecks.energyComponent(), 200_000.0);
        NativeGameplayFixture.place(level, player, "mfe", LINE_MFE, mfeStack);
        setFacing(level, LINE_MFE, Direction.EAST);
        placeFacing(level, LINE_MV_TX, "mv_transformer", Direction.WEST);
        placeFacing(level, LINE_CESU, "cesu", Direction.EAST);
        placeFacing(level, LINE_LV_TX, "lv_transformer", Direction.WEST);
        NativeGameplayFixture.place(level, player, "insulated_copper_cable", LINE_LV_TX.south());

        for (int x = 21; x <= 25; x++) {
            NativeGameplayFixture.place(
                    level, player, "insulated_copper_cable", new BlockPos(x, 104, 25));
        }

        // Item pipeline: Input Chest -> Macerator -> Item Pipe -> Electric Furnace -> Item Pipe ->
        // Metal Former (rolling) -> Output Chest
        level.setBlockAndUpdate(INPUT_CHEST, Blocks.CHEST.defaultBlockState());
        ((Container) level.getBlockEntity(INPUT_CHEST))
                .setItem(0, new ItemStack(Items.RAW_IRON, 2));

        placeHorizontal(level, STAGE1_MACERATOR, "macerator", Direction.SOUTH);
        NativeGameplayFixture.place(level, player, "bronze_item_pipe_small", PIPE_1);
        setFacing(level, PIPE_1, Direction.EAST);

        placeHorizontal(level, STAGE2_FURNACE, "electric_furnace", Direction.SOUTH);
        NativeGameplayFixture.place(level, player, "bronze_item_pipe_small", PIPE_2);
        setFacing(level, PIPE_2, Direction.EAST);

        placeHorizontal(level, STAGE3_FORMER, "metal_former", Direction.SOUTH);
        level.setBlockAndUpdate(OUTPUT_CHEST, Blocks.CHEST.defaultBlockState());

        // Configure upgrades on Stage 1 Macerator: pulling (WEST), ejector (EAST), overclocker x2,
        // energy_storage x1
        var pullWest =
                configureUpgradeFace(
                        level, player, STAGE1_MACERATOR, Direction.WEST, "pulling_upgrade");
        var ejectEast1 =
                configureUpgradeFace(
                        level, player, STAGE1_MACERATOR, Direction.EAST, "ejector_upgrade");
        var macMenu =
                machine(level, STAGE1_MACERATOR).createMenu(10, player.getInventory(), player);
        macMenu.slots.get(3).set(pullWest);
        macMenu.slots.get(4).set(ejectEast1);
        macMenu.slots
                .get(5)
                .set(new ItemStack(NativeGameplayFixture.item("overclocker_upgrade"), 2));
        macMenu.slots
                .get(6)
                .set(new ItemStack(NativeGameplayFixture.item("energy_storage_upgrade"), 1));
        check.accept(
                "solo-macerator-upgrades-applied",
                macMenu.duration() < 300 && macMenu.capacity() > 1_200);

        // Configure upgrades on Stage 2 Electric Furnace: ejector (EAST), overclocker x2,
        // transformer_upgrade x1
        var ejectEast2 =
                configureUpgradeFace(
                        level, player, STAGE2_FURNACE, Direction.EAST, "ejector_upgrade");
        var furMenu = machine(level, STAGE2_FURNACE).createMenu(11, player.getInventory(), player);
        furMenu.slots.get(3).set(ejectEast2);
        furMenu.slots
                .get(4)
                .set(new ItemStack(NativeGameplayFixture.item("overclocker_upgrade"), 2));
        furMenu.slots
                .get(5)
                .set(new ItemStack(NativeGameplayFixture.item("transformer_upgrade"), 1));
        check.accept("solo-electric-furnace-upgrades-applied", furMenu.duration() < 100);

        // Configure Stage 3 Metal Former: cycle mode 0 (extruding) -> 1 (rolling), ejector (EAST),
        // overclocker x2
        var ejectEast3 =
                configureUpgradeFace(
                        level, player, STAGE3_FORMER, Direction.EAST, "ejector_upgrade");
        var former = workshop(level, STAGE3_FORMER);
        AbstractContainerMenu formerMenu = former.createMenu(12, player.getInventory(), player);
        check.accept(
                "solo-metal-former-switched-to-rolling", formerMenu.clickMenuButton(player, 0));
        formerMenu.slots.get(18).set(ejectEast3);
        formerMenu
                .slots
                .get(19)
                .set(new ItemStack(NativeGameplayFixture.item("overclocker_upgrade"), 2));
    }

    private void setupCentrifugeRecyclerMassFab(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        // Thermal Centrifuge (Tier 2 / 128 EU/t) powered by CESU (Tier 2 / 128 EU/t)
        var centPower = new ItemStack(NativeGameplayFixture.item("cesu"));
        centPower.set(EnergyTierChecks.energyComponent(), 200_000.0);
        NativeGameplayFixture.place(level, player, "cesu", CENTRIFUGE_MFE, centPower);
        setFacing(level, CENTRIFUGE_MFE, Direction.EAST);
        placeHorizontal(level, CENTRIFUGE, "centrifuge", Direction.SOUTH);
        var centMenu = workshop(level, CENTRIFUGE).createMenu(13, player.getInventory(), player);
        centMenu.slots.get(0).set(new ItemStack(NativeGameplayFixture.item("crushed_copper"), 1));
        centMenu.slots
                .get(18)
                .set(new ItemStack(NativeGameplayFixture.item("overclocker_upgrade"), 2));

        // Recycler powered by LV BatBox: first test blacklisted mhera:wooden_scaffold
        var recPower = new ItemStack(NativeGameplayFixture.item("batbox"));
        recPower.set(EnergyTierChecks.energyComponent(), 40_000.0);
        NativeGameplayFixture.place(level, player, "batbox", RECYCLER_BATBOX, recPower);
        setFacing(level, RECYCLER_BATBOX, Direction.EAST);
        placeHorizontal(level, RECYCLER, "recycler", Direction.SOUTH);
        var recMenu = workshop(level, RECYCLER).createMenu(14, player.getInventory(), player);
        recMenu.slots.get(0).set(new ItemStack(NativeGameplayFixture.item("wooden_scaffold"), 4));
        recMenu.slots
                .get(18)
                .set(new ItemStack(NativeGameplayFixture.item("overclocker_upgrade"), 4));

        // Mass Fabricator powered by MFSU + scrap amplifier
        var mfsuStack = new ItemStack(NativeGameplayFixture.item("mfsu"));
        mfsuStack.set(EnergyTierChecks.energyComponent(), 2_000_000.0);
        NativeGameplayFixture.place(level, player, "mfsu", MASS_MFSU, mfsuStack);
        setFacing(level, MASS_MFSU, Direction.EAST);
        placeHorizontal(level, MASS_FAB, "mass_fabricator", Direction.SOUTH);
        var massMenu = workshop(level, MASS_FAB).createMenu(15, player.getInventory(), player);
        massMenu.slots.get(0).set(new ItemStack(NativeGameplayFixture.item("scrap"), 2));
        check.accept(
                "solo-mass-fab-accepts-scrap-amplifier",
                !massMenu.slots.get(0).getItem().isEmpty());
    }

    private void verifyChainsaw(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        var saw = new ItemStack(NativeGameplayFixture.item("chainsaw"));
        float emptySpeed = saw.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState());
        PortableGear.restoreEnergy(saw, 30_000);
        float chargedSpeed = saw.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState());
        level.setBlockAndUpdate(CHAINSAW_LOG, Blocks.OAK_LOG.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, saw);
        boolean broke = player.gameMode.destroyBlock(CHAINSAW_LOG);
        check.accept(
                "solo-chainsaw-cuts-log-using-eu",
                emptySpeed <= 1.0f
                        && chargedSpeed > emptySpeed
                        && broke
                        && level.getBlockState(CHAINSAW_LOG).isAir()
                        && PortableGear.stored(saw) == 29_900
                        && saw.getDamageValue() == 0);
    }

    private void startCold(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        var saved = new Properties();
        try (var reader = Files.newBufferedReader(RECORD)) {
            saved.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        int savedPlates = Integer.parseInt(saved.getProperty("outputPlates"));
        double savedSolarEu = Double.parseDouble(saved.getProperty("solarBatboxEu"));
        double savedGeoEu = Double.parseDouble(saved.getProperty("geoBatboxEu"));
        double savedMfeEu = Double.parseDouble(saved.getProperty("lineMfeEu"));
        int savedUu = Integer.parseInt(saved.getProperty("uuMatter"));

        int actualPlates =
                count(
                        (Container) level.getBlockEntity(OUTPUT_CHEST),
                        NativeGameplayFixture.item("iron_plate"));
        var massMenu = workshop(level, MASS_FAB).createMenu(20, player.getInventory(), player);
        int actualUu =
                massMenu.slots.get(9).getItem().is(NativeGameplayFixture.item("uu_matter"))
                        ? massMenu.slots.get(9).getItem().getCount()
                        : 0;

        check.accept(
                "solo-cold-output-plates-persisted",
                actualPlates == savedPlates && actualPlates >= 4);
        check.accept(
                "solo-cold-solar-eu-persisted",
                machine(level, SOLAR_BATBOX).energy() == savedSolarEu && savedSolarEu > 0);
        check.accept(
                "solo-cold-geo-eu-persisted",
                machine(level, GEO_BATBOX).energy() == savedGeoEu && savedGeoEu > 0);
        check.accept(
                "solo-cold-mfe-eu-persisted",
                machine(level, LINE_MFE).energy() == savedMfeEu && savedMfeEu < 200_000);
        check.accept("solo-cold-uu-matter-persisted", actualUu == savedUu && actualUu >= 1);

        // Feed 1 more raw_iron after cold restart -> expect +2 more iron_plate in Output Chest
        ((Container) level.getBlockEntity(INPUT_CHEST))
                .setItem(0, new ItemStack(Items.RAW_IRON, 1));
        coldTargetPlates = actualPlates + 2;
    }

    boolean tick(ServerLevel level, boolean read, BiConsumer<String, Boolean> check) {
        var player = FakePlayerFactory.getMinecraft(level);
        if (read) {
            int plates =
                    count(
                            (Container) level.getBlockEntity(OUTPUT_CHEST),
                            NativeGameplayFixture.item("iron_plate"));
            if (plates < coldTargetPlates) {
                return false;
            }
            check.accept(
                    "solo-cold-line-resumed-and-produced-more-plates", plates == coldTargetPlates);
            return true;
        }

        if (!solarDone && machine(level, SOLAR_BATBOX).energy() >= 20) {
            check.accept("solo-solar-panel-generated-eu", true);
            solarDone = true;
        }

        if (!geoDone
                && !level.getFluidState(LAVA_PUMP.below()).isSource()
                && machine(level, GEO_BATBOX).energy() >= 200) {
            check.accept("solo-pump-fluid-pipe-geo-generated-eu", true);
            geoDone = true;
        }

        if (!pipelineDone) {
            int plates =
                    count(
                            (Container) level.getBlockEntity(OUTPUT_CHEST),
                            NativeGameplayFixture.item("iron_plate"));
            if (plates >= 4) {
                check.accept(
                        "solo-transformer-cascade-transferred-eu",
                        machine(level, LINE_MFE).energy() < 200_000
                                && machine(level, LINE_CESU).energy() > 0);
                check.accept("solo-chained-3stage-pipe-production-line", plates == 4);
                pipelineDone = true;
            }
        }

        if (!centrifugeDone) {
            var centMenu =
                    workshop(level, CENTRIFUGE).createMenu(21, player.getInventory(), player);
            boolean hasCopper =
                    centMenu.slots.get(9).getItem().is(NativeGameplayFixture.item("copper_dust"));
            boolean hasTin =
                    centMenu.slots
                            .get(10)
                            .getItem()
                            .is(NativeGameplayFixture.item("small_tin_dust"));
            boolean hasStone =
                    centMenu.slots.get(11).getItem().is(NativeGameplayFixture.item("stone_dust"));
            if (hasCopper && hasTin && hasStone) {
                check.accept("solo-thermal-centrifuge-processed-3-outputs", true);
                centrifugeDone = true;
            }
        }

        if (!recyclerDone) {
            var recMenu = workshop(level, RECYCLER).createMenu(22, player.getInventory(), player);
            if (!blacklistChecked && recMenu.slots.get(0).getItem().isEmpty()) {
                check.accept(
                        "solo-recycler-blacklist-wooden-scaffold-zero-scrap",
                        recMenu.slots.get(9).getItem().isEmpty());
                blacklistChecked = true;
                recMenu.slots.get(0).set(new ItemStack(Items.COBBLESTONE, 64));
            } else if (blacklistChecked
                    && recMenu.slots.get(9).getItem().is(NativeGameplayFixture.item("scrap"))
                    && recMenu.slots.get(9).getItem().getCount() >= 1) {
                check.accept("solo-recycler-produced-scrap-from-cobblestone", true);
                recyclerDone = true;
            }
        }

        if (!massFabDone) {
            var massMenu = workshop(level, MASS_FAB).createMenu(23, player.getInventory(), player);
            if (massMenu.slots.get(9).getItem().is(NativeGameplayFixture.item("uu_matter"))
                    && massMenu.slots.get(9).getItem().getCount() >= 1) {
                check.accept(
                        "solo-mass-fabricator-consumed-scrap-and-made-uu-matter",
                        massMenu.slots.get(0).getItem().getCount() < 2);
                massFabDone = true;
            }
        }

        if (solarDone && geoDone && pipelineDone && centrifugeDone && recyclerDone && massFabDone) {
            var state = new Properties();
            state.setProperty(
                    "outputPlates",
                    Integer.toString(
                            count(
                                    (Container) level.getBlockEntity(OUTPUT_CHEST),
                                    NativeGameplayFixture.item("iron_plate"))));
            state.setProperty(
                    "solarBatboxEu", Double.toString(machine(level, SOLAR_BATBOX).energy()));
            state.setProperty("geoBatboxEu", Double.toString(machine(level, GEO_BATBOX).energy()));
            state.setProperty("lineMfeEu", Double.toString(machine(level, LINE_MFE).energy()));
            var massMenu = workshop(level, MASS_FAB).createMenu(24, player.getInventory(), player);
            state.setProperty(
                    "uuMatter", Integer.toString(massMenu.slots.get(9).getItem().getCount()));
            try (var writer = Files.newBufferedWriter(RECORD)) {
                state.store(writer, "Solo production line state before cold restart");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return true;
        }
        return false;
    }

    String diagnostic(ServerLevel level) {
        var player = FakePlayerFactory.getMinecraft(level);
        var centMenu = workshop(level, CENTRIFUGE).createMenu(25, player.getInventory(), player);
        var recMenu = workshop(level, RECYCLER).createMenu(26, player.getInventory(), player);
        var massMenu = workshop(level, MASS_FAB).createMenu(27, player.getInventory(), player);
        return "solar="
                + solarDone
                + "(eu="
                + machine(level, SOLAR_BATBOX).energy()
                + ") geo="
                + geoDone
                + "(eu="
                + machine(level, GEO_BATBOX).energy()
                + ",lavaSrc="
                + level.getFluidState(LAVA_PUMP.below()).isSource()
                + ") pipe="
                + pipelineDone
                + "(in="
                + ((Container) level.getBlockEntity(INPUT_CHEST)).getItem(0)
                + ",macOut="
                + machine(level, STAGE1_MACERATOR).getItem(1)
                + ",furIn="
                + machine(level, STAGE2_FURNACE).getItem(0)
                + ",furOut="
                + machine(level, STAGE2_FURNACE).getItem(1)
                + ",formIn="
                + workshop(level, STAGE3_FORMER)
                        .createMenu(28, player.getInventory(), player)
                        .slots
                        .get(0)
                        .getItem()
                + ",outPlates="
                + count(
                        (Container) level.getBlockEntity(OUTPUT_CHEST),
                        NativeGameplayFixture.item("iron_plate"))
                + ") cent="
                + centrifugeDone
                + "(out0="
                + centMenu.slots.get(9).getItem()
                + ") rec="
                + recyclerDone
                + "(bl="
                + blacklistChecked
                + ",in="
                + recMenu.slots.get(0).getItem()
                + ",out="
                + recMenu.slots.get(9).getItem()
                + ") mass="
                + massFabDone
                + "(in="
                + massMenu.slots.get(0).getItem()
                + ",out="
                + massMenu.slots.get(9).getItem()
                + ")";
    }

    private static ItemStack configureUpgradeFace(
            ServerLevel level, FakePlayer player, BlockPos pos, Direction face, String upgradeId) {
        var stack = new ItemStack(NativeGameplayFixture.item(upgradeId));
        player.setShiftKeyDown(true);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit =
                new BlockHitResult(
                        Vec3.atCenterOf(pos)
                                .add(
                                        face.getStepX() * 0.5,
                                        face.getStepY() * 0.5,
                                        face.getStepZ() * 0.5),
                        face,
                        pos,
                        false);
        player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
        player.setShiftKeyDown(false);
        return stack;
    }

    private static void placeFacing(ServerLevel level, BlockPos pos, String id, Direction facing) {
        var state = NativeGameplayFixture.block(id).defaultBlockState();
        if (state.hasProperty(BlockStateProperties.FACING)) {
            state = state.setValue(BlockStateProperties.FACING, facing);
        } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        level.setBlockAndUpdate(pos, state);
    }

    private static void placeHorizontal(
            ServerLevel level, BlockPos pos, String id, Direction facing) {
        placeFacing(level, pos, id, facing);
    }

    private static void setFacing(ServerLevel level, BlockPos pos, Direction facing) {
        var state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.FACING)) {
            state = state.setValue(BlockStateProperties.FACING, facing);
        } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        level.setBlockAndUpdate(pos, state);
    }

    private static IndustrialMachine machine(ServerLevel level, BlockPos pos) {
        return (IndustrialMachine) level.getBlockEntity(pos);
    }

    private static WorkshopNode workshop(ServerLevel level, BlockPos pos) {
        return (WorkshopNode) level.getBlockEntity(pos);
    }

    @SuppressWarnings("unused")
    private static PowerNode power(ServerLevel level, BlockPos pos) {
        return (PowerNode) level.getBlockEntity(pos);
    }

    private static int count(Container container, Item item) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            var stack = container.getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }
}
