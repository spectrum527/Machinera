package com.machinera.mhera.gametest;

import com.machinera.mhera.fluidtest.FluidWorldChecks;
import com.machinera.mhera.gameplay.IndustrialMachine;
import com.machinera.mhera.shocktest.CableShockChecks;
import com.machinera.mhera.worldtest.WorldChecks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Exercises the actual registered factories, block tickers, inventories, and recipes. */
@Mod("mhera_native_gameplay")
public final class NativeGameplayFixture {
    private static final BlockPos GENERATOR = new BlockPos(19, 95, 19);
    private static final BlockPos SUPPLY = GENERATOR.east();
    private static final BlockPos STORAGE = SUPPLY.east();
    private static final BlockPos LINE = STORAGE.east();
    private static final BlockPos MILL = LINE.east();
    private static final BlockPos SIDE_STORAGE = STORAGE.south();
    private static final BlockPos FURNACE = MILL.east(2);
    private static final BlockPos RUBBER = FURNACE.east(2);
    private static final BlockPos CABLE_TEST_ORIGIN = new BlockPos(23, 96, 23);
    private static final BlockPos HELD_CELL_ORIGIN = new BlockPos(22, 106, 22);

    private final String phase = System.getProperty("mhera.native.phase");
    private final Properties checks = new Properties();
    private final TransportChecks transport = new TransportChecks();
    private final EnergyTierChecks energyTiers = new EnergyTierChecks();
    private CableShockChecks cableShock;
    private CableChunkChecks cableChunks;
    private int cableShockAt;
    private FluidWorldChecks fluidWorld;
    private int fluidWorldAt;
    private final MeterChecks meter = new MeterChecks();
    private GearChecks gear;
    private final PowerChecks power = new PowerChecks();
    private final SoloProductionLineChecks soloLine = new SoloProductionLineChecks();
    private final WorkshopChecks workshop = new WorkshopChecks();
    private final ChemicalPoolChecks chemicalPool = new ChemicalPoolChecks();
    private final StorageChecks storage = new StorageChecks();
    private com.machinera.mhera.windtest.WindKineticChecks wind;
    private com.machinera.mhera.watertest.WaterKineticChecks water;
    private com.machinera.mhera.watertest.WaterNaturalChecks naturalWater;
    private WorldChecks worldProgram;
    private com.machinera.mhera.worldtest.FoodPaintChecks worldDetails;
    private int ticks;
    private boolean finished;
    private int disconnectedAt;
    private double sourceAtDisconnection;
    private double storageAtDisconnection;
    private boolean finishedEnergyLine;
    private boolean verifiedBoats;
    private int coldBoatMisses;

    /** Installs the two phases on the dedicated server. */
    public NativeGameplayFixture() {
        NeoForge.EVENT_BUS.addListener(
                net.neoforged.neoforge.event.level.BlockDropsEvent.class,
                StorageChecks::traceDrops);
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, this::startup);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, this::sample);
    }

    private void startup(ServerStartedEvent event) {
        var server = event.getServer();
        var level = server.overworld();
        try {
            var jar =
                    ModList.get()
                            .getModContainerById("mhera")
                            .orElseThrow()
                            .getModInfo()
                            .getOwningFile()
                            .getFile()
                            .getFilePath();
            check(
                    "production-jar-loaded",
                    Files.isSameFile(jar, Path.of("mods", jar.getFileName().toString())));
            checks.setProperty("artifact", jar.getFileName().toString());
            if ("natural".equals(phase)) {
                naturalResources(level);
                check("world-saved", server.saveEverything(false, true, true));
                complete(server, null);
                return;
            }
            if (phase.startsWith("waterNatural")
                    || phase.equals("waterCanal")
                    || phase.equals("waterSeabed")
                    || phase.startsWith("waterFrozen")) {
                naturalWater =
                        new com.machinera.mhera.watertest.WaterNaturalChecks(
                                NativeGameplayFixture::block,
                                NativeGameplayFixture::item,
                                this::check,
                                phase);
                naturalWater.start(level, FakePlayerFactory.getMinecraft(level));
            } else if (phase.startsWith("water")) {
                water =
                        new com.machinera.mhera.watertest.WaterKineticChecks(
                                NativeGameplayFixture::block,
                                NativeGameplayFixture::item,
                                this::check,
                                new BlockPos(72, 56, 72),
                                phase);
                water.start(level, FakePlayerFactory.getMinecraft(level));
            } else if (phase.equals("windWrite") || phase.equals("windRead")) {
                wind =
                        new com.machinera.mhera.windtest.WindKineticChecks(
                                NativeGameplayFixture::block,
                                NativeGameplayFixture::item,
                                this::check,
                                new BlockPos(72, 200, 72));
                wind.start(level, FakePlayerFactory.getMinecraft(level), phase.equals("windRead"));
            } else if (phase.equals("fluidContact")) {
                level.setChunkForced(1, 1, true);
                level.getChunk(1, 1);
            } else if (phase.equals("heldFluidCell")) {
                level.setChunkForced(1, 1, true);
                level.getChunk(1, 1);
            } else if (phase.equals("cableShock")) {
                arrangeCableShock(level);
            } else if (phase.equals("worldDetails") || phase.equals("worldDetailsCold")) {
                worldDetails =
                        new com.machinera.mhera.worldtest.FoodPaintChecks(
                                NativeGameplayFixture::block,
                                NativeGameplayFixture::item,
                                this::check);
                if (phase.equals("worldDetailsCold")) {
                    worldDetails.cold(level);
                    complete(server, null);
                    return;
                }
                com.machinera.mhera.worldtest.FoodPaintChecks.registry(
                        BuiltInRegistries.BLOCK.stream()
                                .map(block -> BuiltInRegistries.BLOCK.getKey(block).toString())
                                .filter(id -> id.startsWith("mhera:"))
                                .toList(),
                        BuiltInRegistries.ITEM.stream()
                                .map(item -> BuiltInRegistries.ITEM.getKey(item).toString())
                                .filter(id -> id.startsWith("mhera:"))
                                .toList());
                worldDetails.setup(level, FakePlayerFactory.getMinecraft(level));
            } else if (phase.equals("worldProgram") || phase.equals("worldCold")) {
                worldProgram =
                        new WorldChecks(
                                NativeGameplayFixture::block,
                                NativeGameplayFixture::item,
                                com.machinera.mhera.gameplay.PortableGear::charge,
                                this::check,
                                (com.machinera.mhera.worldtest.WorldChecks.ProcessorMeter)
                                        (menu ->
                                                new WorldChecks.ProcessorValues(
                                                        ((com.machinera.mhera.gameplay.MachineMenu)
                                                                        menu)
                                                                .progress(),
                                                        ((com.machinera.mhera.gameplay.MachineMenu)
                                                                        menu)
                                                                .duration(),
                                                        ((com.machinera.mhera.gameplay.MachineMenu)
                                                                        menu)
                                                                .energy(),
                                                        ((com.machinera.mhera.gameplay.MachineMenu)
                                                                        menu)
                                                                .capacity())),
                                2,
                                1,
                                "machine.duration");
                if (phase.equals("worldCold")) {
                    worldProgram.cold(level, FakePlayerFactory.getMinecraft(level));
                    complete(server, null);
                    return;
                }
                worldProgram.setup(level, FakePlayerFactory.getMinecraft(level));
            } else if (phase.startsWith("soloLine")) {
                soloLine.start(level, phase.equals("soloLineRead"), this::check);
            } else if (phase.startsWith("power")) {
                power.start(level, phase.equals("powerRead"), this::check);
            } else if ("storage".equals(phase)) {
                level.setChunkForced(0, 0, true);
                level.getChunk(0, 0);
                storage.setup(level, this::check);
            } else if ("workshop".equals(phase)) {
                workshop.setup(level, this::check);
            } else if (phase.startsWith("chemicalPool")) {
                chemicalPool.setup(
                        level,
                        "chemicalPoolRead".equals(phase),
                        "chemicalPoolEcolera".equals(phase),
                        this::check);
            } else if ("write".equals(phase)) {
                initialize(level);
            } else {
                coldState(level);
            }
            if ("worldProgram".equals(phase)
                    || "worldDetails".equals(phase)
                    || "read".equals(phase)) server.tickRateManager().setTickRate(200F);
            else if ("fluidContact".equals(phase)
                    || "cableShock".equals(phase)
                    || "heldFluidCell".equals(phase)
                    || "windWrite".equals(phase)
                    || "windRead".equals(phase)) server.tickRateManager().setTickRate(20F);
            else
                server.tickRateManager()
                        .requestGameToSprint(
                                "workshop".equals(phase)
                                        ? 8_500
                                        : phase.startsWith("soloLine") ? 3_500 : 1_300);
        } catch (IOException | RuntimeException | AssertionError failure) {
            complete(server, failure);
        }
    }

    private void arrangeCableShock(ServerLevel level) {
        level.setChunkForced(1, 1, true);
        level.getChunk(1, 1);
        var server = level.getServer();
        var commands = server.getCommands();
        var console = server.createCommandSourceStack().withSuppressedOutput();
        cableShock =
                new CableShockChecks(
                        level,
                        CABLE_TEST_ORIGIN,
                        new CableShockChecks.Host(
                                NativeGameplayFixture::block,
                                NativeGameplayFixture::item,
                                (pos, fe) ->
                                        commands.performPrefixedCommand(
                                                console,
                                                "data merge block "
                                                        + pos.getX()
                                                        + " "
                                                        + pos.getY()
                                                        + " "
                                                        + pos.getZ()
                                                        + " {machine:{fe:"
                                                        + fe
                                                        + "L}}"),
                                pos -> machine(level, pos).energy(),
                                NativeCableShockActors::ironGolem,
                                damage -> damage.is(DamageTypes.MAGIC)));
    }

    private void initialize(ServerLevel level) {
        level.setChunkForced(GENERATOR.getX() >> 4, GENERATOR.getZ() >> 4, true);
        level.getChunk(GENERATOR.getX() >> 4, GENERATOR.getZ() >> 4);
        var player = FakePlayerFactory.getMinecraft(level);
        place(level, player, "generator", GENERATOR);
        place(level, player, "insulated_copper_cable", SUPPLY);
        place(level, player, "batbox", STORAGE);
        place(level, player, "tin_cable", LINE);
        place(level, player, "macerator", MILL);
        place(level, player, "batbox", SIDE_STORAGE);
        place(level, player, "iron_furnace", FURNACE);
        check(
                "survival-placement",
                level.getBlockState(STORAGE).getValue(BlockStateProperties.FACING)
                        == Direction.EAST);
        check(
                "native-generator-menu",
                machine(level, GENERATOR).createMenu(3, player.getInventory(), player).usesFuel());
        var millMenu = machine(level, MILL).createMenu(7, player.getInventory(), player);
        check(
                "native-processor-menu",
                millMenu.duration() == 300
                        && millMenu.capacity() == 4_800
                        && millMenu.machineSlots() == 7
                        && !millMenu.slots.get(1).mayPlace(new ItemStack(item("raw_tin"))));
        supply(level, GENERATOR.above(), new ItemStack(Items.COAL, 3));
        supply(level, MILL.above(), new ItemStack(item("raw_tin"), 2));
        supply(level, MILL.below(), ItemStack.EMPTY);
        var furnace = machine(level, FURNACE);
        furnace.setItem(0, new ItemStack(item("raw_tin")));
        furnace.setItem(1, new ItemStack(Items.COAL));
        var craftingInput =
                CraftingInput.of(
                        2,
                        1,
                        List.of(
                                new ItemStack(Items.IRON_INGOT),
                                new ItemStack(item("forge_hammer"))));
        var crafting =
                level.getServer()
                        .getRecipeManager()
                        .getRecipeFor(RecipeType.CRAFTING, craftingInput, level)
                        .orElseThrow();
        var remainder = crafting.value().getRemainingItems(craftingInput).get(1);
        check(
                "native-crafting-damages-tool",
                remainder.is(item("forge_hammer"))
                        && remainder.getCount() == 1
                        && remainder.getDamageValue() == 1);
        resin(level, player);
        transport.writeStart(level, this::check);
        energyTiers.setup(level, this::check);
        meter.setup(level, this::check);
        gear = new GearChecks();
        gear.setup(level, this::check);
        ArmorChecks.run(level, NativeArmorCheckAccess.player(level), this::check);
    }

    private void resin(ServerLevel level, FakePlayer player) {
        var log = block("rubber_log");
        var blade =
                NativeArmorCheckAccess.craft(
                        level,
                        CraftingInput.of(
                                2,
                                2,
                                List.of(
                                        ItemStack.EMPTY,
                                        new ItemStack(item("iron_plate")),
                                        new ItemStack(Items.STICK),
                                        ItemStack.EMPTY)));
        check(
                "rubber-blade-recipe",
                blade.is(item("rubber_bark_blade")) && blade.getMaxDamage() == 4);
        player.setPos(RUBBER.getX() + 0.5, RUBBER.getY(), RUBBER.getZ() - 1.5);
        for (var invalid :
                List.of(
                        Blocks.OAK_LOG,
                        block("stripped_rubber_log"),
                        block("stripped_rubber_wood"))) {
            level.setBlockAndUpdate(RUBBER, invalid.defaultBlockState());
            check(
                    "rubber-blade-rejects-" + BuiltInRegistries.BLOCK.getKey(invalid).getPath(),
                    !useOnRubber(level, player, blade, Direction.NORTH)
                            && level.getBlockState(RUBBER).is(invalid));
        }
        level.setBlockAndUpdate(RUBBER, log.defaultBlockState());
        check(
                "rubber-blade-rejects-ends",
                !useOnRubber(level, player, blade, Direction.UP)
                        && !useOnRubber(level, player, blade, Direction.DOWN)
                        && blade.getDamageValue() == 0);
        check(
                "rubber-blade-cut",
                useOnRubber(level, player, blade, Direction.NORTH) && blade.getDamageValue() == 1);
        var wet = level.getBlockState(RUBBER);
        check(
                "rubber-blade-single-hole",
                wet.toString().contains("resin_hole=wet_north")
                        && !useOnRubber(level, player, blade, Direction.WEST)
                        && level.getBlockState(RUBBER).equals(wet)
                        && blade.getDamageValue() == 1);
        var tap = new ItemStack(item("treetap"));
        check(
                "resin-harvest",
                useOnRubber(level, player, tap, Direction.NORTH)
                        && tap.getDamageValue() == 1
                        && level.getBlockState(RUBBER).toString().contains("resin_hole=dry_north")
                        && player.getInventory().contains(new ItemStack(item("resin"))));
        check(
                "rubber-blade-no-refill",
                !useOnRubber(level, player, blade, Direction.NORTH) && blade.getDamageValue() == 1);
        var random = RandomSource.create(1234);
        for (int i = 0; i < 128 && level.getBlockState(RUBBER).isRandomlyTicking(); i++) {
            level.getBlockState(RUBBER).randomTick(level, RUBBER, random);
        }
        check("rubber-blade-regeneration", level.getBlockState(RUBBER).equals(wet));
        var wood =
                block("rubber_wood")
                        .defaultBlockState()
                        .setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        for (var face : List.of(Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            level.setBlockAndUpdate(RUBBER, wood);
            check(
                    "rubber-blade-wood-" + face,
                    useOnRubber(level, player, blade, face)
                            && level.getBlockState(RUBBER).getValue(BlockStateProperties.AXIS)
                                    == Direction.Axis.X
                            && level.getBlockState(RUBBER)
                                    .toString()
                                    .contains("resin_hole=wet_" + face.getName()));
        }
        check("rubber-blade-breaks-on-fourth", blade.isEmpty());
    }

    private static boolean useOnRubber(
            ServerLevel level, FakePlayer player, ItemStack stack, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(RUBBER), face, RUBBER, false);
        return player.gameMode
                .useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit)
                .consumesAction();
    }

    // Sample ground-level trunks in the unmodified overworld of the fixture seed 20261120.
    private boolean hasRubberTree(ServerLevel level, int cx, int cz, ResourceKey<Biome> biome) {
        var log = block("rubber_log");
        for (int x = cx - 2; x < cx + 2; x++) {
            for (int z = cz - 2; z < cz + 2; z++) {
                var chunk = level.getChunk(x, z);
                for (var pos :
                        BlockPos.betweenClosed(x * 16, 60, z * 16, x * 16 + 15, 150, z * 16 + 15)) {
                    if (chunk.getBlockState(pos).is(log)
                            && chunk.getBlockState(pos.below()).is(BlockTags.DIRT)
                            && chunk.getBlockState(pos.above()).is(log)
                            && level.getBiome(pos).is(biome)) return true;
                }
            }
        }
        return false;
    }

    private void naturalResources(ServerLevel level) {
        var material =
                new WorldChecks(
                        NativeGameplayFixture::block,
                        NativeGameplayFixture::item,
                        com.machinera.mhera.gameplay.PortableGear::charge,
                        this::check);
        material.natural(level);
        var ore = block("tin_ore");
        var deepOre = block("deepslate_tin_ore");
        boolean foundTin = false;
        boolean foundDeepslateTin = false;
        for (int x = 0; x < 3 && !(foundTin && foundDeepslateTin); x++) {
            for (int z = 0; z < 3; z++) {
                for (var section : level.getChunk(x, z).getSections()) {
                    foundTin |= section.maybeHas(state -> state.is(ore));
                    foundDeepslateTin |= section.maybeHas(state -> state.is(deepOre));
                }
            }
        }
        check("generated-tin-ore", foundTin && foundDeepslateTin);
        check("natural-rubber-forest", hasRubberTree(level, 54, 78, Biomes.FOREST));
        check("natural-rubber-birch", hasRubberTree(level, 66, 114, Biomes.BIRCH_FOREST));
        check("natural-rubber-jungle", hasRubberTree(level, 126, 54, Biomes.JUNGLE));
        var pos = new BlockPos(29, 220, 30);
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        var sapling = (SaplingBlock) block("rubber_sapling");
        level.setBlockAndUpdate(pos, sapling.defaultBlockState());
        sapling.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
        sapling.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
        check(
                "configured-rubber-sapling-growth",
                level.getBlockState(pos).is(block("rubber_log"))
                        && level.getBlockState(pos.above()).is(block("rubber_log")));
    }

    private void coldState(ServerLevel level) throws IOException {
        var written = new Properties();
        try (var reader = Files.newBufferedReader(Path.of("write.properties"))) {
            written.load(reader);
        }
        level.getChunk(GENERATOR.getX() >> 4, GENERATOR.getZ() >> 4);
        var generator = machine(level, GENERATOR);
        var mill = machine(level, MILL);
        check(
                "cold-fuel",
                generator.fuelRemaining() == intValue(written, "fuel")
                        && generator.getItem(0).getCount() == intValue(written, "coal"));
        check(
                "cold-machine",
                mill.progress() == intValue(written, "progress")
                        && mill.energy() == doubleValue(written, "millFe")
                        && mill.getItem(0).getCount() == 2);
        check(
                "cold-storage",
                machine(level, STORAGE).energy() == doubleValue(written, "storageFe")
                        && level.getBlockState(STORAGE).getValue(BlockStateProperties.FACING)
                                == Direction.EAST);
        transport.readStart(level, this::check);
    }

    private void sample(ServerTickEvent.Post event) {
        if (finished) {
            return;
        }
        var server = event.getServer();
        try {
            ++ticks;
            boolean timedOut;
            if (water != null) {
                timedOut =
                        water.chunkWaitTicks() > 4_000
                                || water.activeTicks() > 1_250
                                || ticks > 5_500;
            } else {
                timedOut =
                        ticks
                                > ("workshop".equals(phase)
                                        ? 8_400
                                        : phase.startsWith("soloLine")
                                                ? 3_400
                                                : (naturalWater != null || "read".equals(phase))
                                                        ? 4_000
                                                        : 1_250);
            }
            if (timedOut) {
                var details =
                        "read".equals(phase)
                                ? "; "
                                        + transport.diagnostic(server.overworld())
                                        + "; boats="
                                        + GearChecks.coldBoatDiagnostic(server.overworld())
                                : phase.startsWith("soloLine")
                                        ? "; " + soloLine.diagnostic(server.overworld())
                                        : water != null
                                                ? "; " + water.diagnostic(server.overworld())
                                                : "";
                throw new AssertionError("Native production line timed out" + details);
            }
            boolean done =
                    switch (phase) {
                        case "soloLineWrite", "soloLineRead" ->
                                soloLine.tick(
                                        server.overworld(),
                                        phase.equals("soloLineRead"),
                                        this::check);
                        case "storage" -> {
                            if (ticks < 30) yield false;
                            yield storage.tick(server.overworld(), this::check);
                        }
                        case "powerWrite", "powerRead" ->
                                power.sample(
                                        server.overworld(),
                                        ticks,
                                        phase.equals("powerRead"),
                                        this::check);
                        case "worldProgram" -> {
                            var player = FakePlayerFactory.getMinecraft(server.overworld());
                            boolean ready =
                                    worldProgram.automationTick(server.overworld(), player, ticks);
                            if (ticks < 320 || !ready) yield false;
                            worldProgram.checkOutcomes(server.overworld(), player);
                            yield true;
                        }
                        case "worldDetails" ->
                                worldDetails.tick(
                                        server.overworld(),
                                        FakePlayerFactory.getMinecraft(server.overworld()),
                                        ticks);
                        case "fluidContact" -> {
                            var level = server.overworld();
                            var origin = new BlockPos(18, 104, 18);
                            // The entity ticket can become live before the new block tickers run.
                            if (ticks < 40 || !level.isPositionEntityTicking(origin)) yield false;
                            if (fluidWorld == null) {
                                fluidWorld =
                                        new FluidWorldChecks(
                                                level,
                                                origin,
                                                this::check,
                                                () -> NativeCableShockActors.ironGolem(level));
                                fluidWorld.start(
                                        FakePlayerFactory.getMinecraft(level),
                                        id ->
                                                BuiltInRegistries.FLUID.stream()
                                                        .filter(
                                                                f ->
                                                                        BuiltInRegistries.FLUID
                                                                                .getKey(f)
                                                                                .toString()
                                                                                .equals(id))
                                                        .findFirst()
                                                        .orElseThrow(),
                                        NativeGameplayFixture::item,
                                        NativeTransferAccess::itemFluidVolume,
                                        ModList.get().isLoaded("ecera"));
                                if (ModList.get().isLoaded("ecera"))
                                    PipeNetworkChecks.ecolera(level, this::check, false);
                                fluidWorld.verifyGold(NativeArmorCheckAccess.player(level));
                                var sprayer =
                                        NativeTransferAccess.filledCell(
                                                new ItemStack(item("chemical_sprayer")),
                                                com.machinera.mhera.industrial.WorkshopPlatform
                                                        .fluid("mhera:sulfuric_acid", 4000));
                                var operator = FakePlayerFactory.getMinecraft(level);
                                operator.setItemInHand(InteractionHand.MAIN_HAND, sprayer);
                                operator.setPos(
                                        origin.getX() + 0.5,
                                        origin.getY() + 18,
                                        origin.getZ() + 0.5);
                                operator.setXRot(-90);
                                com.machinera.mhera.equipment.PortableSprayLogic
                                        .tickChemicalSprayer(
                                                level,
                                                operator,
                                                sprayer,
                                                com.machinera.mhera.equipment.PortableSprayLogic
                                                        .USE_DURATION_TICKS);
                                check(
                                        "acid-spray-10mb",
                                        NativeTransferAccess.itemFluidVolume(sprayer) == 3990);
                                operator.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                                fluidWorldAt = ticks;
                            }
                            if (ticks == fluidWorldAt + 5) fluidWorld.firstPulse();
                            if (ticks < fluidWorldAt + 17) yield false;
                            fluidWorld.verify();
                            if (ModList.get().isLoaded("ecera"))
                                PipeNetworkChecks.ecolera(level, this::check, true);
                            yield true;
                        }
                        case "heldFluidCell" -> {
                            var level = server.overworld();
                            if (!level.isPositionEntityTicking(HELD_CELL_ORIGIN)) yield false;
                            NativeHeldCellHost.run(
                                    level,
                                    FakePlayerFactory.getMinecraft(level),
                                    HELD_CELL_ORIGIN,
                                    this::check);
                            yield true;
                        }
                        case "cableShock" -> {
                            if (cableShockAt == 0) {
                                if (!server.overworld()
                                        .isPositionEntityTicking(CABLE_TEST_ORIGIN)) {
                                    yield false;
                                }
                                cableShock.arrange();
                                cableShockAt = ticks;
                            }
                            if (ticks == cableShockAt + 3) cableShock.connect(this::check);
                            if (ticks < cableShockAt + 8) yield false;
                            if (cableChunks == null) {
                                cableShock.verify(this::check);
                                cableChunks = new CableChunkChecks(server.overworld(), this::check);
                            }
                            yield cableChunks.tick();
                        }
                        case "write" -> writeStage(server.overworld());
                        case "workshop" -> workshop.tick(server.overworld(), this::check);
                        case "chemicalPoolWrite", "chemicalPoolRead", "chemicalPoolEcolera" ->
                                chemicalPool.tick(
                                        server.overworld(),
                                        "chemicalPoolRead".equals(phase),
                                        "chemicalPoolEcolera".equals(phase),
                                        this::check);
                        case "windWrite", "windRead" -> wind.tick(server.overworld());
                        case "waterWrite", "waterRead", "waterOcean", "waterDeep", "waterPlains" ->
                                water.tick(server.overworld());
                        case "waterNaturalRiver",
                                "waterNaturalOcean",
                                "waterNaturalDeep",
                                "waterCanal",
                                "waterSeabed",
                                "waterFrozenRiver",
                                "waterFrozenOcean" ->
                                naturalWater.tick(server.overworld());
                        default -> readStage(server.overworld());
                    };
            if (done) {
                check("world-saved", server.saveEverything(false, true, true));
                complete(server, null);
            }
        } catch (RuntimeException | AssertionError failure) {
            complete(server, failure);
        }
    }

    private boolean writeStage(ServerLevel level) {
        var mill = machine(level, MILL);
        var generator = machine(level, GENERATOR);
        boolean tiersDone = generator.fuelRemaining() > 0 && energyTiers.tick(level, this::check);
        boolean gearDone = generator.fuelRemaining() > 0 && gear.tick(level, this::check);
        boolean meterDone = meter.tick(this::check);
        boolean nozzlesDone = transport.writeTick(level, this::check);
        if (mill.progress() < 50
                || mill.getItem(0).getCount() < 2
                || !tiersDone
                || !gearDone
                || !meterDone
                || !nozzlesDone) {
            return false;
        }
        var storage = machine(level, STORAGE);
        check(
                "hopper-input",
                mill.getItem(0).is(item("raw_tin"))
                        && generator.fuelRemaining() > 0
                        && generator.getItem(0).getCount() == 2);
        check(
                "directed-energy-line",
                mill.energy() > 0
                        && storage.energy() > 0
                        && machine(level, SIDE_STORAGE).energy() == 0);
        checks.setProperty("fuel", Integer.toString(generator.fuelRemaining()));
        checks.setProperty("coal", Integer.toString(generator.getItem(0).getCount()));
        checks.setProperty("progress", Integer.toString(mill.progress()));
        checks.setProperty("millFe", Double.toString(mill.energy()));
        checks.setProperty("storageFe", Double.toString(storage.energy()));
        return true;
    }

    private boolean readStage(ServerLevel level) {
        if (!verifiedBoats && ticks >= 20) {
            verifiedBoats = GearChecks.verifyColdBoats(level, this::check);
            if (verifiedBoats) {
                checks.setProperty("cold-boats-ready-tick", Integer.toString(ticks));
                checks.setProperty("cold-boats-wait-attempts", Integer.toString(coldBoatMisses));
            } else {
                coldBoatMisses++;
            }
        }
        boolean transportDone = transport.tick(level, this::check);
        if (finishedEnergyLine) return transportDone && verifiedBoats;
        var generator = machine(level, GENERATOR);
        var storage = machine(level, STORAGE);
        var mill = machine(level, MILL);
        if (disconnectedAt == 0) {
            int crushed = count(hopper(level, MILL.below()), item("crushed_tin"));
            if (crushed < 4) {
                return false;
            }
            check(
                    "hopper-completed-two-batches",
                    crushed == 4
                            && mill.getItem(0).isEmpty()
                            && mill.getItem(1).isEmpty()
                            && mill.progress() == 0);
            check("iron-furnace-recipe", machine(level, FURNACE).getItem(2).is(item("tin_ingot")));
            check("non-output-face-unpowered", machine(level, SIDE_STORAGE).energy() == 0);
            check("remove-cable", level.destroyBlock(SUPPLY, false));
            disconnectedAt = ticks;
            sourceAtDisconnection = generator.energy();
            storageAtDisconnection = storage.energy();
            return false;
        }
        if (ticks - disconnectedAt < 20) {
            return false;
        }
        check(
                "cut-line-no-energy-transfer",
                generator.energy() == sourceAtDisconnection + 800
                        && storage.energy() <= storageAtDisconnection);
        check(
                "generator-break",
                level.destroyBlock(GENERATOR, false)
                        && level.getBlockEntity(GENERATOR) == null
                        && level
                                .getEntitiesOfClass(
                                        ItemEntity.class, new AABB(GENERATOR).inflate(2))
                                .stream()
                                .anyMatch(entity -> entity.getItem().is(Items.COAL)));
        finishedEnergyLine = true;
        return transportDone && verifiedBoats;
    }

    private void complete(MinecraftServer server, Throwable failure) {
        finished = true;
        checks.setProperty("pid", Long.toString(ProcessHandle.current().pid()));
        checks.setProperty("ticks", Integer.toString(ticks));
        if (water != null) {
            water.recordDiagnostics(server.overworld(), checks);
        }
        checks.setProperty("status", failure == null ? "passed" : "failed");
        if (failure != null) {
            checks.setProperty("problem", failure.toString());
            var trace = new java.io.StringWriter();
            failure.printStackTrace(new java.io.PrintWriter(trace));
            checks.setProperty("trace", trace.toString());
        }
        try (var writer = Files.newBufferedWriter(Path.of(phase + ".properties"))) {
            checks.store(writer, "Machinera native gameplay " + phase);
        } catch (IOException error) {
            throw new IllegalStateException("Could not write native gameplay evidence", error);
        } finally {
            server.halt(false);
        }
    }

    static void place(ServerLevel level, FakePlayer player, String path, BlockPos pos) {
        place(level, player, path, pos, new ItemStack(block(path)));
    }

    static void place(
            ServerLevel level, FakePlayer player, String path, BlockPos pos, ItemStack stack) {
        var block = block(path);
        var floor = pos.below();
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        if (!level.getBlockState(pos).isAir()) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        player.setPos(pos.getX() + 2.5, pos.getY(), pos.getZ() + 0.5);
        player.setYRot(90);
        player.setYHeadRot(90);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, floor, false);
        if (!player.gameMode
                        .useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit)
                        .consumesAction()
                || !stack.isEmpty()
                || !level.getBlockState(pos).is(block)) {
            throw new AssertionError("Could not use the survival placement path for mhera:" + path);
        }
    }

    private static void supply(ServerLevel level, BlockPos pos, ItemStack stack) {
        level.setBlockAndUpdate(pos, Blocks.HOPPER.defaultBlockState());
        hopper(level, pos).setItem(0, stack);
    }

    private static HopperBlockEntity hopper(ServerLevel level, BlockPos pos) {
        return (HopperBlockEntity) level.getBlockEntity(pos);
    }

    private static IndustrialMachine machine(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof IndustrialMachine machine) {
            return machine;
        }
        throw new AssertionError("Missing production machine at " + pos);
    }

    private static int count(Container container, Item item) {
        int count = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    static Block block(String path) {
        return BuiltInRegistries.BLOCK.stream()
                .filter(
                        block ->
                                BuiltInRegistries.BLOCK
                                        .getKey(block)
                                        .toString()
                                        .equals("mhera:" + path))
                .findFirst()
                .orElseThrow();
    }

    static Item item(String path) {
        return BuiltInRegistries.ITEM.stream()
                .filter(
                        item ->
                                BuiltInRegistries.ITEM
                                        .getKey(item)
                                        .toString()
                                        .equals("mhera:" + path))
                .findFirst()
                .orElseThrow();
    }

    private void check(String key, boolean outcome) {
        if (!outcome) {
            throw new AssertionError(key);
        }
        checks.setProperty(key, "passed");
    }

    private static int intValue(Properties values, String key) {
        return Integer.parseInt(values.getProperty(key));
    }

    private static double doubleValue(Properties values, String key) {
        return Double.parseDouble(values.getProperty(key));
    }
}
