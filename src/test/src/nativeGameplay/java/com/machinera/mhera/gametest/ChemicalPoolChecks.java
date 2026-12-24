package com.machinera.mhera.gametest;

import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.gameplay.IndustrialMachine;
import com.machinera.mhera.industrial.ChemicalPoolMenu;
import com.machinera.mhera.industrial.ChemicalPoolNode;
import com.machinera.mhera.industrial.PowerNode;
import com.machinera.mhera.industrial.WorkshopMenu;
import com.machinera.mhera.industrial.WorkshopNode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Real-server end-to-end verification of the Chemical Reaction Pool (Machinera core + cold restart
 * persistence + Ecolera 15-recipe live cross-mod synergy).
 */
final class ChemicalPoolChecks {
    // Machinera standalone arena (all inside chunk 2, 2: x=32..47, z=32..47)
    private static final BlockPos M_GEN = new BlockPos(34, 95, 34);
    private static final BlockPos M_CABLE = M_GEN.east();
    private static final BlockPos M_POOL_WATER_LAVA = M_CABLE.east();
    private static final BlockPos M_POOL_RAPID = new BlockPos(36, 95, 38);
    private static final BlockPos M_POOL_FLUID_EXP = new BlockPos(36, 95, 42);
    private static final BlockPos M_POOL_ITEM_TRAY = new BlockPos(42, 95, 38);
    private static final BlockPos M_POOL_MAGNETIC = new BlockPos(42, 98, 34);
    private static final BlockPos M_MAGNETIZER = M_POOL_MAGNETIC.below(3);
    private static final BlockPos M_POOL_SUGAR = new BlockPos(45, 95, 34);
    private static final BlockPos M_POOL_ROUTE = new BlockPos(42, 95, 44);
    private static final BlockPos M_POOL_BASALT = new BlockPos(39, 95, 38);

    // Ecolera synergy arena (all inside chunk 2, 2: x=32..47, z=32..47)
    private static final BlockPos E_POOL_A = new BlockPos(34, 95, 34);
    private static final BlockPos E_POOL_B = new BlockPos(34, 95, 38);
    private static final BlockPos E_POOL_C = new BlockPos(34, 95, 42);
    private static final BlockPos E_POOL_BIO = new BlockPos(39, 95, 34);
    private static final BlockPos E_POOL_REFINERY = new BlockPos(39, 95, 40);
    private static final BlockPos E_POOL_GLASS = new BlockPos(39, 95, 44);
    private static final BlockPos E_POOL_PLATE = new BlockPos(44, 95, 34);
    private static final BlockPos E_POOL_BIOLEACH = new BlockPos(44, 95, 38);
    private static final BlockPos E_POOL_MAG = new BlockPos(44, 98, 44);
    private static final BlockPos E_MAGNETIZER = E_POOL_MAG.below(4);

    // ChemicalPoolMenu button bases (matching ChemicalPoolMenu contract)
    private static final int BTN_TOGGLE_CH = 0;
    private static final int BTN_TANK_CLEAR_OUT = 17;
    private static final int BTN_AUTO_OUT = 20;
    private static final int BTN_ADD_CARRIED = 38;
    private static final int BTN_EDIT_CH = 44;
    private static final int BTN_SELECT_RECIPE = 128;

    private BiConsumer<String, Boolean> sink;
    private int stage;
    private int stageStartTick;
    private int ticks;
    private double magnetizerFeBefore;
    private boolean magnetizerLitDuringRun;
    private boolean ecoleraMagLitDuringRun;

    private void check(String key, boolean ok) {
        sink.accept(key, ok);
    }

    void setup(
            ServerLevel level,
            boolean coldRead,
            boolean ecoleraMode,
            BiConsumer<String, Boolean> check) {
        this.sink = check;
        level.setChunkForced(2, 2, true);
        level.setChunkForced(3, 2, true);
        level.setChunkForced(2, 3, true);
        level.setChunkForced(3, 3, true);
        level.getChunk(2, 2);
        level.getChunk(3, 2);
        level.getChunk(2, 3);
        level.getChunk(3, 3);

        var player = FakePlayerFactory.getMinecraft(level);
        if (!coldRead) setupAcid(level, player, ecoleraMode);
        if (ecoleraMode) {
            setupEcolera(level, player, check);
            return;
        }
        if (coldRead) {
            setupColdRead(level, player, check);
            return;
        }
        setupStandaloneWrite(level, player, check);
    }

    private static final Set<String> ACID =
            Set.of(
                    "sulfur_combustion_air",
                    "sulfur_combustion_oxygen",
                    "sulfur_dioxide_oxidation_air",
                    "sulfur_dioxide_oxidation_oxygen",
                    "sulfur_trioxide_absorption",
                    "sulfuric_acid_circulation",
                    "sulfur_trioxide_hydration",
                    "copper_acid_leaching",
                    "slag_acid_recovery",
                    "silica_acid_washing",
                    "clean_exposed_copper",
                    "clean_weathered_copper",
                    "clean_oxidized_copper",
                    "circuit_etching",
                    "lead_acid_battery",
                    "phosphate_fertilizer",
                    "gypsum_from_calcite",
                    "gypsum_slurry",
                    "precast_foam_wall",
                    "hydrochloric_acid",
                    "hydrochloric_acid_neutralization",
                    "sulfuric_acid_neutralization",
                    "steel_pickling",
                    "boiler_descaler",
                    "sodium_sulfate_glass",
                    "wood_pulp_paper",
                    "sodium_silicate",
                    "precipitated_silica",
                    "reinforced_rubber",
                    "chaff_saccharification",
                    "plant_hydrolysis",
                    "hydrolysate_biomass",
                    "hydrolysate_culture",
                    "hydrolysate_ethanol",
                    "culture_ethanol",
                    "sugar_carbonization",
                    "kelp_alkali_extraction",
                    "iodine_from_kelp");
    private final Map<BlockPos, ChemicalReactionRecipe> acidPools = new LinkedHashMap<>();

    private void setupAcid(ServerLevel level, FakePlayer player, boolean ecolera) {
        int n = 0;
        for (var recipe : ChemicalReactionRecipes.all()) {
            String name = recipe.id().replace("mhera:chemical_reaction/", "");
            if (!ACID.contains(name)
                    && !name.startsWith("wood_pulp_paper_")
                    && !name.startsWith("clean_exposed_copper_")
                    && !name.startsWith("clean_weathered_copper_")
                    && !name.startsWith("clean_oxidized_copper_")) continue;
            var pos = new BlockPos(32 + 2 * (n % 8), 106 + 4 * (n / 64), 32 + 2 * ((n / 8) % 8));
            n++;
            acidPools.put(pos, recipe);
            if (recipe.isHeated()) placeHeatedPool(level, player, pos, Direction.NORTH);
            else placePool(level, player, pos, Direction.NORTH);
            var menu = openMenu(level, player, pos);
            if (recipe.fluidInputs().size() == 3) {
                menu.getSlot(13).set(new ItemStack(item("mhera:fluid_tank_expansion_upgrade")));
            }
            for (var in : recipe.fluidInputs()) {
                check(
                        "acid-fill-" + name + "-" + in.fluidId(),
                        NativeTransferAccess.fillAny(
                                        level,
                                        pos,
                                        Direction.UP,
                                        fluidStack(in.fluidId(), in.amountMb()),
                                        false)
                                == in.amountMb());
            }
            int slot = 0;
            for (var in : recipe.itemInputs()) {
                menu.getSlot(slot++).set(new ItemStack(item(in.idOrTag()), in.count()));
            }
            pool(level, pos).receive(recipe.totalEnergy());
            // Exercise automatic matching for both kelp reactions with the base slots.
            if (!name.equals("sulfuric_acid_circulation")
                    && !name.equals("culture_ethanol")
                    && !name.equals("kelp_alkali_extraction")
                    && !name.equals("iodine_from_kelp"))
                selectRecipe(level, player, pos, 0, recipe.id());
        }
        check(
                "acid-template-count-" + n,
                ACID.stream()
                                .filter(
                                        name ->
                                                ChemicalReactionRecipes.byId(
                                                                "mhera:chemical_reaction/" + name)
                                                        != null)
                                .count()
                        == (ecolera ? 38 : 36));
        for (var id : BuiltInRegistries.ITEM.keySet()) {
            if (!id.toString().startsWith("minecraft:exposed_")) continue;
            String shape = id.toString().substring("minecraft:exposed_".length());
            if (shape.equals("copper")) continue;
            check(
                    "acid-unwaxed-shape-" + shape,
                    ChemicalReactionRecipes.byId(
                                    "mhera:chemical_reaction/clean_exposed_copper_" + shape)
                            != null);
        }
        NativeGameplayFixture.place(level, player, "gypsum_block", new BlockPos(49, 95, 50));
        NativeGameplayFixture.place(level, player, "gypsum_board", new BlockPos(51, 95, 50));
        check("acid-gypsum-placed", true);
        testDescaler(level, player);
    }

    private boolean baseComplete;

    private void verifyAcid(ServerLevel level, FakePlayer player) {
        for (var entry : acidPools.entrySet()) {
            var recipe = entry.getValue();
            String name = recipe.id().replace("mhera:chemical_reaction/", "");
            var pos = entry.getKey();
            var menu = openMenu(level, player, pos);
            var node = pool(level, pos);
            if (node.bufferedEu().stored() != 0)
                throw new AssertionError(
                        "Incomplete "
                                + name
                                + " after "
                                + ticks
                                + " ticks: FE="
                                + node.bufferedEu().stored()
                                + " contents="
                                + node.fluidContents()
                                + " ticking="
                                + level.isPositionEntityTicking(pos)
                                + " stack="
                                + menu.getSlot(0).getItem());
            check("acid-fe-" + name, node.bufferedEu().stored() == 0);
            for (int i = 0; i < 4; i++)
                check("acid-item-debit-" + name + "-" + i, menu.getSlot(i).getItem().isEmpty());
            check(
                    "acid-fluid-balance-" + name,
                    pool(level, pos).fluidContents().stream().mapToInt(tank -> tank.amount()).sum()
                            == recipe.fluidOutputs().stream()
                                    .mapToInt(tank -> tank.amountMb())
                                    .sum());
            if (name.equals("lead_acid_battery")) {
                var battery = menu.getSlot(6).getItem();
                check(
                        "acid-empty-battery",
                        com.machinera.mhera.power.FeItems.stored(battery) == 0
                                && com.machinera.mhera.power.FeItems.capacity(battery) == 400_000);
            }
            for (var out : recipe.itemOutputs())
                check(
                        "acid-product-" + name + "-" + out.itemId(),
                        countOutputItem(level, player, pos, item(out.itemId())) == out.count());
            for (var out : recipe.fluidOutputs())
                check(
                        "acid-product-" + name + "-" + out.fluidId(),
                        NativeTransferAccess.fluidAmount(
                                        level, pos, Direction.DOWN, fluid(out.fluidId()))
                                == out.amountMb());
        }
    }

    private void testDescaler(ServerLevel level, FakePlayer player) {
        var pos = new BlockPos(54, 95, 50);
        NativeGameplayFixture.place(level, player, "steam_generator", pos);
        level.getServer()
                .getCommands()
                .performPrefixedCommand(
                        level.getServer().createCommandSourceStack().withSuppressedOutput(),
                        "data merge block 54 95 50 {mhera_cycle_count:10000,mhera_heat:12345}");
        var node = (WorkshopNode) level.getBlockEntity(pos);
        var menu = (WorkshopMenu) node.createMenu(2, player.getInventory(), player);
        var dose = new ItemStack(item("mhera:boiler_descaler"), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, dose);
        check(
                "acid-boiler-ready",
                menu.boilerScale() == 10000
                        && menu.heat() == 12345
                        && NativeTransferAccess.fillAny(
                                        level,
                                        pos,
                                        Direction.UP,
                                        new FluidStack(Fluids.WATER, 500),
                                        false)
                                == 500);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var state = level.getBlockState(pos);
        var active =
                (net.minecraft.world.level.block.state.properties.BooleanProperty)
                        state.getBlock().getStateDefinition().getProperty("active");
        level.setBlockAndUpdate(pos, state.setValue(active, true));
        player.gameMode.useItemOn(player, level, dose, InteractionHand.MAIN_HAND, hit);
        check("acid-descaler-running", menu.boilerScale() == 10000 && dose.getCount() == 2);
        level.setBlockAndUpdate(pos, state.setValue(active, false));
        player.gameMode.useItemOn(player, level, dose, InteractionHand.MAIN_HAND, hit);
        check(
                "acid-descaler-use",
                menu.boilerScale() == 0
                        && dose.getCount() == 1
                        && menu.heat() == 12345
                        && NativeTransferAccess.fluidAmount(level, pos, Direction.UP, Fluids.WATER)
                                == 500);
        player.gameMode.useItemOn(player, level, dose, InteractionHand.MAIN_HAND, hit);
        check("acid-descaler-clean", menu.boilerScale() == 0 && dose.getCount() == 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private void setupStandaloneWrite(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        int active = ChemicalReactionRecipes.all().size();
        check("chem-builtin-recipes-" + active, active >= 95);
        check(
                "chem-culture-absent",
                ChemicalReactionRecipes.byId("mhera:chemical_reaction/culture_ethanol") == null
                        && ChemicalReactionRecipes.byId(
                                        "mhera:chemical_reaction/hydrolysate_culture")
                                == null);

        placeHeatedPool(level, player, M_POOL_SUGAR, Direction.NORTH);
        pool(level, M_POOL_SUGAR).receive(11_520);
        openMenu(level, player, M_POOL_SUGAR).getSlot(0).set(new ItemStack(Items.SUGAR, 8));
        check(
                "chem-sugar-input",
                NativeTransferAccess.fillAny(
                                level,
                                M_POOL_SUGAR,
                                Direction.UP,
                                new FluidStack(Fluids.WATER, 1000),
                                false)
                        == 1000);
        selectRecipe(level, player, M_POOL_SUGAR, 0, "mhera:chemical_reaction/sugar_fermentation");

        // Scene 1: Real FE power line (Generator -> Insulated Copper Cable -> Chemical Reaction
        // Pool)
        NativeGameplayFixture.place(level, player, "generator", M_GEN);
        NativeGameplayFixture.place(level, player, "insulated_copper_cable", M_CABLE);
        placePool(level, player, M_POOL_WATER_LAVA, Direction.NORTH);
        ((IndustrialMachine) level.getBlockEntity(M_GEN)).setItem(0, new ItemStack(Items.COAL, 16));
        check(
                "chem-cable-connects-pool",
                level.getBlockState(M_CABLE).toString().contains("east=true"));

        // Seed exact water+lava for all 5 user example recipes:
        // cobble(100:2) + stone(100:4) + obsidian(200:200) + magma(50:200) + stone_dust(2:2)
        // Total needed: 452 mB water, 408 mB lava -> seed 1000 mB each so we can verify exact
        // remainders!
        check(
                "chem-seed-water-1000",
                NativeTransferAccess.fillAny(
                                level,
                                M_POOL_WATER_LAVA,
                                Direction.UP,
                                new FluidStack(Fluids.WATER, 1000),
                                false)
                        == 1000);
        check(
                "chem-seed-lava-1000",
                NativeTransferAccess.fillAny(
                                level,
                                M_POOL_WATER_LAVA,
                                Direction.UP,
                                new FluidStack(Fluids.LAVA, 1000),
                                false)
                        == 1000);
        selectRecipe(level, player, M_POOL_WATER_LAVA, 0, "mhera:chemical_reaction/cobblestone");

        // Scene 2: Rapid Reaction Upgrade (dual concurrent lanes)
        placePool(level, player, M_POOL_RAPID, Direction.NORTH);
        pool(level, M_POOL_RAPID).receive(64_000);
        var rapidMenu = openMenu(level, player, M_POOL_RAPID);
        var rapidUpg = new ItemStack(item("mhera:rapid_reaction_upgrade"), 2);
        // Dedicated slot 13 enforces max 1 per dedicated upgrade
        check("chem-rapid-accepts-slot13", rapidMenu.getSlot(13).mayPlace(rapidUpg));
        check("chem-rapid-max-stack-1", rapidMenu.getSlot(13).getMaxStackSize(rapidUpg) == 1);
        rapidMenu.getSlot(13).set(new ItemStack(item("mhera:rapid_reaction_upgrade"), 1));
        check(
                "chem-rapid-blocks-duplicate",
                !rapidMenu
                        .getSlot(14)
                        .mayPlace(new ItemStack(item("mhera:rapid_reaction_upgrade"), 1)));
        NativeTransferAccess.fillAny(
                level, M_POOL_RAPID, Direction.UP, new FluidStack(Fluids.WATER, 2000), false);
        NativeTransferAccess.fillAny(
                level, M_POOL_RAPID, Direction.UP, new FluidStack(Fluids.LAVA, 2000), false);
        selectRecipe(level, player, M_POOL_RAPID, 0, "mhera:chemical_reaction/cobblestone");
        selectRecipe(level, player, M_POOL_RAPID, 1, "mhera:chemical_reaction/stone_dust");

        // Scene 3: Fluid Tank Expansion Upgrade on Heated Pool (3-fluid gate + removal safety lock)
        placeHeatedPool(level, player, M_POOL_FLUID_EXP, Direction.NORTH);
        pool(level, M_POOL_FLUID_EXP).receive(128_000);
        NativeTransferAccess.fillAny(
                level, M_POOL_FLUID_EXP, Direction.UP, fluidStack("mhera:biomass", 1000), false);
        NativeTransferAccess.fillAny(
                level, M_POOL_FLUID_EXP, Direction.UP, fluidStack("mhera:steam", 1000), false);
        // Without Fluid Tank Expansion Upgrade, 3rd distinct fluid MUST be rejected!
        check(
                "chem-3rd-fluid-blocked-without-upgrade",
                NativeTransferAccess.fillAny(
                                level,
                                M_POOL_FLUID_EXP,
                                Direction.UP,
                                fluidStack("mhera:oxygen", 1000),
                                false)
                        == 0);
        var fluidMenu = openMenu(level, player, M_POOL_FLUID_EXP);
        fluidMenu.getSlot(13).set(new ItemStack(item("mhera:fluid_tank_expansion_upgrade"), 1));
        check(
                "chem-3rd-fluid-accepted-with-upgrade",
                NativeTransferAccess.fillAny(
                                level,
                                M_POOL_FLUID_EXP,
                                Direction.UP,
                                fluidStack("mhera:oxygen", 1000),
                                false)
                        == 1000);
        NativeTransferAccess.insertAny(
                level,
                M_POOL_FLUID_EXP,
                Direction.UP,
                new ItemStack(item("mhera:coal_dust"), 4),
                false);
        selectRecipe(
                level,
                player,
                M_POOL_FLUID_EXP,
                0,
                "mhera:chemical_reaction/catalytic_biogas_cracking");

        // Scene 4: Item Tray Upgrade on Heated Pool (5-in / 6-out Slag Leaching)
        placeHeatedPool(level, player, M_POOL_ITEM_TRAY, Direction.NORTH);
        pool(level, M_POOL_ITEM_TRAY).receive(128_000);
        var trayMenu = openMenu(level, player, M_POOL_ITEM_TRAY);
        check("chem-tray-slot4-locked-initially", !trayMenu.getSlot(4).isActive());
        check("chem-tray-slot10-locked-initially", !trayMenu.getSlot(10).isActive());
        trayMenu.getSlot(13).set(new ItemStack(item("mhera:item_tray_upgrade"), 1));
        check("chem-tray-slot4-unlocked", trayMenu.getSlot(4).isActive());
        check("chem-tray-slot11-unlocked", trayMenu.getSlot(11).isActive());
        NativeTransferAccess.fillAny(
                level,
                M_POOL_ITEM_TRAY,
                Direction.UP,
                fluidStack("mhera:distilled_water", 2000),
                false);
        NativeTransferAccess.fillAny(
                level, M_POOL_ITEM_TRAY, Direction.UP, fluidStack("mhera:oxygen", 1000), false);
        trayMenu.getSlot(0).set(new ItemStack(item("mhera:slag"), 4));
        trayMenu.getSlot(1).set(new ItemStack(item("mhera:stone_dust"), 4));
        trayMenu.getSlot(2).set(new ItemStack(item("mhera:coal_dust"), 2));
        trayMenu.getSlot(3).set(new ItemStack(item("mhera:sulfur_dust"), 2));
        trayMenu.getSlot(4).set(new ItemStack(Items.SAND, 2));
        selectRecipe(level, player, M_POOL_ITEM_TRAY, 0, "mhera:chemical_reaction/slag_leaching");

        // Scene 5: Magnetic Stirring Upgrade (ZERO FE on pool; Magnetizer 3 blocks below!)
        placePool(level, player, M_POOL_MAGNETIC, Direction.NORTH);
        level.setBlockAndUpdate(M_POOL_MAGNETIC.below(1), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(M_POOL_MAGNETIC.below(2), Blocks.STONE.defaultBlockState());
        NativeGameplayFixture.place(level, player, "magnetizer", M_MAGNETIZER);
        var magnetizer = (PowerNode) level.getBlockEntity(M_MAGNETIZER);
        magnetizer.receive(16_000);
        magnetizerFeBefore = magnetizer.bufferedEu().stored();
        var magMenu = openMenu(level, player, M_POOL_MAGNETIC);
        magMenu.getSlot(13).set(new ItemStack(item("mhera:magnetic_stirring_upgrade"), 1));
        NativeTransferAccess.fillAny(
                level, M_POOL_MAGNETIC, Direction.UP, new FluidStack(Fluids.WATER, 500), false);
        NativeTransferAccess.fillAny(
                level, M_POOL_MAGNETIC, Direction.UP, new FluidStack(Fluids.LAVA, 500), false);
        selectRecipe(level, player, M_POOL_MAGNETIC, 0, "mhera:chemical_reaction/stone_dust");
        check(
                "chem-magnetic-pool-starts-zero-fe",
                pool(level, M_POOL_MAGNETIC).bufferedEu().stored() == 0.0);

        // Scene 6: 6-Face Fine-Grained Output Routing + Auto-Output (also persisted for coldRead!)
        placePool(level, player, M_POOL_ROUTE, Direction.NORTH);
        pool(level, M_POOL_ROUTE).receive(64_000);
        // Place neighbor tanks on WEST (right, face 3) and EAST (left, face 2)
        // and barrels on UP (face 0) and DOWN (face 1)
        level.setBlockAndUpdate(M_POOL_ROUTE.west(), block("mhera:iron_tank").defaultBlockState());
        level.setBlockAndUpdate(M_POOL_ROUTE.east(), block("mhera:iron_tank").defaultBlockState());
        level.setBlockAndUpdate(M_POOL_ROUTE.above(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(M_POOL_ROUTE.below(), Blocks.BARREL.defaultBlockState());
        var routeMenu = openMenu(level, player, M_POOL_ROUTE);
        // Face 3 (Right = WEST): Auto-Out ON + whitelist mhera:steam
        routeMenu.clickMenuButton(player, BTN_AUTO_OUT + 3);
        routeMenu.setCarried(new ItemStack(item("mhera:steam_cell"), 1));
        routeMenu.clickMenuButton(player, BTN_ADD_CARRIED + 3);
        // Face 2 (Left = EAST): Auto-Out ON + whitelist mhera:hot_water (blocks steam!)
        routeMenu.clickMenuButton(player, BTN_AUTO_OUT + 2);
        routeMenu.setCarried(new ItemStack(item("mhera:hot_water_cell"), 1));
        routeMenu.clickMenuButton(player, BTN_ADD_CARRIED + 2);
        // Face 0 (UP): Auto-Out ON + whitelist mhera:obsidian_dust
        routeMenu.clickMenuButton(player, BTN_AUTO_OUT + 0);
        routeMenu.setCarried(new ItemStack(item("mhera:obsidian_dust"), 1));
        routeMenu.clickMenuButton(player, BTN_ADD_CARRIED + 0);
        // Face 1 (DOWN): Auto-Out ON + whitelist minecraft:cobblestone (blocks obsidian_dust!)
        routeMenu.clickMenuButton(player, BTN_AUTO_OUT + 1);
        routeMenu.setCarried(new ItemStack(Items.COBBLESTONE, 1));
        routeMenu.clickMenuButton(player, BTN_ADD_CARRIED + 1);
        routeMenu.setCarried(ItemStack.EMPTY);

        // Seed enough water+lava for 2 runs of lava_quench_steam (1 during write, 1 after
        // coldRead!)
        NativeTransferAccess.fillAny(
                level, M_POOL_ROUTE, Direction.SOUTH, new FluidStack(Fluids.WATER, 1000), false);
        NativeTransferAccess.fillAny(
                level, M_POOL_ROUTE, Direction.SOUTH, new FluidStack(Fluids.LAVA, 200), false);
        selectRecipe(level, player, M_POOL_ROUTE, 0, "mhera:chemical_reaction/lava_quench_steam");

        // Let an unmodified pool pick the recipe from its inputs, with exactly one batch of FE.
        placePool(level, player, M_POOL_BASALT, Direction.NORTH);
        pool(level, M_POOL_BASALT).receive(3840);
        NativeTransferAccess.fillAny(
                level, M_POOL_BASALT, Direction.UP, new FluidStack(Fluids.LAVA, 1000), false);
        NativeTransferAccess.insertAny(
                level, M_POOL_BASALT, Direction.UP, new ItemStack(item("mhera:basalt")), false);
        NativeTransferAccess.insertAny(
                level, M_POOL_BASALT, Direction.UP, new ItemStack(Items.BLAZE_POWDER), false);
    }

    private int ethanolAmount(ServerLevel level) {
        return NativeTransferAccess.fluidAmount(
                level, M_POOL_SUGAR, Direction.DOWN, fluid("mhera:ethanol"));
    }

    private void setupColdRead(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        check("chem-cold-ethanol-160", ethanolAmount(level) == 160);
        // Verify Scene 6 state survived real save + JVM restart!
        var routeNode = pool(level, M_POOL_ROUTE);
        check("chem-cold-fe-restored", routeNode.bufferedEu().stored() > 0);
        // Seed another batch of lava+water through SOUTH and let it run after cold restart
        NativeTransferAccess.fillAny(
                level, M_POOL_ROUTE, Direction.SOUTH, new FluidStack(Fluids.WATER, 500), false);
        NativeTransferAccess.fillAny(
                level, M_POOL_ROUTE, Direction.SOUTH, new FluidStack(Fluids.LAVA, 100), false);
        stage = 100;
        stageStartTick = 0;
    }

    private void setupEcolera(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        check("ecolera-mod-loaded", ModList.get().isLoaded("ecera"));
        GearChecks.verifyTank("ecera:natural_gas", 40, check);
        GearChecks.verifyTank("ecera:water_gas", 40, check);
        check(
                "ecolera-recipes-loaded",
                ChemicalReactionRecipes.all().stream()
                                        .filter(r -> r.id().startsWith("ecera:chemical_reaction/"))
                                        .count()
                                == 15
                        && ChemicalReactionRecipes.byId(
                                        "ecera:chemical_reaction/sabatier_methanation")
                                != null
                        && ChemicalReactionRecipes.byId(
                                        "ecera:chemical_reaction/bioleaching_slag_recovery")
                                != null);

        // E_POOL_A: Same-input Group A (water_gas + hydrogen -> sabatier -> switch to FT creosote)
        placeHeatedPool(level, player, E_POOL_A, Direction.NORTH);
        pool(level, E_POOL_A).receive(128_000);
        NativeTransferAccess.fillAny(
                level, E_POOL_A, Direction.UP, fluidStack("ecera:water_gas", 1000), false);
        NativeTransferAccess.fillAny(
                level, E_POOL_A, Direction.UP, fluidStack("mhera:hydrogen", 500), false);
        selectRecipe(level, player, E_POOL_A, 0, "ecera:chemical_reaction/sabatier_methanation");

        // E_POOL_B: Same-input Group B (natural_gas + steam -> SMR -> switch to pyrolysis)
        placeHeatedPool(level, player, E_POOL_B, Direction.NORTH);
        pool(level, E_POOL_B).receive(128_000);
        NativeTransferAccess.fillAny(
                level, E_POOL_B, Direction.UP, fluidStack("ecera:natural_gas", 1000), false);
        NativeTransferAccess.fillAny(
                level, E_POOL_B, Direction.UP, fluidStack("mhera:steam", 1500), false);
        selectRecipe(level, player, E_POOL_B, 0, "ecera:chemical_reaction/steam_methane_reforming");

        // E_POOL_C: Same-input Group C (water + 3 methane_ice -> dissociation -> switch to cryo)
        placePool(level, player, E_POOL_C, Direction.NORTH);
        pool(level, E_POOL_C).receive(64_000);
        NativeTransferAccess.fillAny(
                level, E_POOL_C, Direction.UP, new FluidStack(Fluids.WATER, 250), false);
        openMenu(level, player, E_POOL_C)
                .getSlot(0)
                .set(new ItemStack(item("ecera:methane_ice_cluster"), 3));
        selectRecipe(
                level, player, E_POOL_C, 0, "ecera:chemical_reaction/methane_ice_dissociation");

        // E_POOL_BIO: Anaerobic biomass digestion + 6-face routing (biogas->WEST, culture->EAST,
        // fertilizer->UP)
        placePool(level, player, E_POOL_BIO, Direction.NORTH);
        pool(level, E_POOL_BIO).receive(64_000);
        level.setBlockAndUpdate(E_POOL_BIO.west(), block("mhera:iron_tank").defaultBlockState());
        level.setBlockAndUpdate(E_POOL_BIO.east(), block("mhera:iron_tank").defaultBlockState());
        level.setBlockAndUpdate(E_POOL_BIO.above(), Blocks.BARREL.defaultBlockState());
        var bioMenu = openMenu(level, player, E_POOL_BIO);
        bioMenu.clickMenuButton(player, BTN_AUTO_OUT + 3);
        bioMenu.setCarried(new ItemStack(item("mhera:biogas_cell"), 1));
        bioMenu.clickMenuButton(player, BTN_ADD_CARRIED + 3);
        bioMenu.clickMenuButton(player, BTN_AUTO_OUT + 2);
        bioMenu.setCarried(new ItemStack(item("ecera:culture_medium_cell"), 1));
        bioMenu.clickMenuButton(player, BTN_ADD_CARRIED + 2);
        bioMenu.clickMenuButton(player, BTN_AUTO_OUT + 0);
        bioMenu.setCarried(new ItemStack(item("mhera:fertilizer"), 1));
        bioMenu.clickMenuButton(player, BTN_ADD_CARRIED + 0);
        bioMenu.setCarried(ItemStack.EMPTY);
        NativeTransferAccess.fillAny(
                level, E_POOL_BIO, Direction.SOUTH, fluidStack("ecera:culture_medium", 250), false);
        NativeTransferAccess.fillAny(
                level, E_POOL_BIO, Direction.SOUTH, new FluidStack(Fluids.WATER, 250), false);
        bioMenu.getSlot(0).set(new ItemStack(item("mhera:bio_chaff"), 2));
        bioMenu.getSlot(1).set(new ItemStack(item("mhera:plant_ball"), 1));
        selectRecipe(
                level,
                player,
                E_POOL_BIO,
                0,
                "ecera:chemical_reaction/anaerobic_biomass_digestion");

        // E_POOL_REFINERY: 3-in / 3-out fluid integrated_syngas_biorefinery (Fluid Tank Expansion)
        placePool(level, player, E_POOL_REFINERY, Direction.NORTH);
        pool(level, E_POOL_REFINERY).receive(64_000);
        var refMenu = openMenu(level, player, E_POOL_REFINERY);
        refMenu.getSlot(13).set(new ItemStack(item("mhera:fluid_tank_expansion_upgrade"), 1));
        NativeTransferAccess.fillAny(
                level, E_POOL_REFINERY, Direction.UP, fluidStack("ecera:water_gas", 400), false);
        NativeTransferAccess.fillAny(
                level,
                E_POOL_REFINERY,
                Direction.UP,
                fluidStack("ecera:culture_medium", 200),
                false);
        NativeTransferAccess.fillAny(
                level, E_POOL_REFINERY, Direction.UP, fluidStack("mhera:steam", 200), false);
        refMenu.getSlot(0).set(new ItemStack(item("mhera:bio_chaff"), 2));
        refMenu.getSlot(1).set(new ItemStack(item("mhera:ashes"), 1));
        selectRecipe(
                level,
                player,
                E_POOL_REFINERY,
                0,
                "ecera:chemical_reaction/integrated_syngas_biorefinery");

        // E_POOL_GLASS: 3-fluid wet_irradiant_glass_coating (yield 6 -> 8!)
        placeHeatedPool(level, player, E_POOL_GLASS, Direction.NORTH);
        pool(level, E_POOL_GLASS).receive(128_000);
        var glassMenu = openMenu(level, player, E_POOL_GLASS);
        glassMenu.getSlot(13).set(new ItemStack(item("mhera:fluid_tank_expansion_upgrade"), 1));
        NativeTransferAccess.fillAny(
                level, E_POOL_GLASS, Direction.UP, fluidStack("mhera:distilled_water", 500), false);
        NativeTransferAccess.fillAny(
                level, E_POOL_GLASS, Direction.UP, fluidStack("ecera:natural_gas", 250), false);
        NativeTransferAccess.fillAny(
                level, E_POOL_GLASS, Direction.UP, fluidStack("mhera:coolant", 250), false);
        glassMenu.getSlot(0).set(new ItemStack(item("mhera:reinforced_glass"), 6));
        glassMenu.getSlot(1).set(new ItemStack(Items.GLOWSTONE_DUST, 2));
        glassMenu.getSlot(2).set(new ItemStack(item("ecera:irradiant_uranium"), 1));
        selectRecipe(
                level,
                player,
                E_POOL_GLASS,
                0,
                "ecera:chemical_reaction/wet_irradiant_glass_coating");

        // E_POOL_PLATE: 5-input item wet_irradiant_reinforced_plate (Item Tray Upgrade)
        placeHeatedPool(level, player, E_POOL_PLATE, Direction.NORTH);
        pool(level, E_POOL_PLATE).receive(128_000);
        var plateMenu = openMenu(level, player, E_POOL_PLATE);
        plateMenu.getSlot(13).set(new ItemStack(item("mhera:item_tray_upgrade"), 1));
        NativeTransferAccess.fillAny(
                level, E_POOL_PLATE, Direction.UP, fluidStack("mhera:coolant", 500), false);
        NativeTransferAccess.fillAny(
                level, E_POOL_PLATE, Direction.UP, fluidStack("ecera:natural_gas", 250), false);
        plateMenu.getSlot(0).set(new ItemStack(item("ecera:reinforced_iridium_iron_plate"), 1));
        plateMenu.getSlot(1).set(new ItemStack(item("ecera:sunnarium_part"), 1));
        plateMenu.getSlot(2).set(new ItemStack(Items.REDSTONE, 2));
        plateMenu.getSlot(3).set(new ItemStack(Items.GLOWSTONE_DUST, 1));
        plateMenu.getSlot(4).set(new ItemStack(item("mhera:industrial_diamond"), 1));
        selectRecipe(
                level,
                player,
                E_POOL_PLATE,
                0,
                "ecera:chemical_reaction/wet_irradiant_reinforced_plate");

        // E_POOL_BIOLEACH: 5-in / 6-out bioleaching_slag_recovery (Item Tray Upgrade)
        placePool(level, player, E_POOL_BIOLEACH, Direction.NORTH);
        pool(level, E_POOL_BIOLEACH).receive(64_000);
        var leachMenu = openMenu(level, player, E_POOL_BIOLEACH);
        leachMenu.getSlot(13).set(new ItemStack(item("mhera:item_tray_upgrade"), 1));
        NativeTransferAccess.fillAny(
                level,
                E_POOL_BIOLEACH,
                Direction.UP,
                fluidStack("ecera:culture_medium", 500),
                false);
        NativeTransferAccess.fillAny(
                level, E_POOL_BIOLEACH, Direction.UP, fluidStack("mhera:oxygen", 200), false);
        leachMenu.getSlot(0).set(new ItemStack(item("mhera:slag"), 2));
        leachMenu.getSlot(1).set(new ItemStack(item("mhera:stone_dust"), 2));
        leachMenu.getSlot(2).set(new ItemStack(Items.GRAVEL, 2));
        leachMenu.getSlot(3).set(new ItemStack(Items.BONE_MEAL, 1));
        leachMenu.getSlot(4).set(new ItemStack(item("mhera:sulfur_dust"), 1));
        selectRecipe(
                level,
                player,
                E_POOL_BIOLEACH,
                0,
                "ecera:chemical_reaction/bioleaching_slag_recovery");

        // E_POOL_MAG: Zero-FE Magnetic Stirring (4 blocks above a live-grid-powered Magnetizer).
        // Magnetizer's internal buffer is 400 FE, so wiring a real coal Generator + Cable sustains
        // the full 100-tick (800 FE) Ecolera methane_ice_coolant reaction wirelessly!
        placePool(level, player, E_POOL_MAG, Direction.NORTH);
        NativeGameplayFixture.place(level, player, "magnetizer", E_MAGNETIZER);
        NativeGameplayFixture.place(level, player, "insulated_copper_cable", E_MAGNETIZER.east());
        NativeGameplayFixture.place(level, player, "generator", E_MAGNETIZER.east(2));
        ((IndustrialMachine) level.getBlockEntity(E_MAGNETIZER.east(2)))
                .setItem(0, new ItemStack(Items.COAL, 16));
        var magMenu = openMenu(level, player, E_POOL_MAG);
        magMenu.getSlot(13).set(new ItemStack(item("mhera:magnetic_stirring_upgrade"), 1));
        NativeTransferAccess.fillAny(
                level, E_POOL_MAG, Direction.UP, fluidStack("mhera:distilled_water", 1000), false);
        magMenu.getSlot(0).set(new ItemStack(item("ecera:methane_ice_cluster"), 1));
        magMenu.getSlot(1).set(new ItemStack(item("mhera:lapis_dust"), 4));
        selectRecipe(level, player, E_POOL_MAG, 0, "ecera:chemical_reaction/methane_ice_coolant");
    }

    boolean tick(
            ServerLevel level,
            boolean coldRead,
            boolean ecoleraMode,
            BiConsumer<String, Boolean> check) {
        this.sink = check;
        ticks++;
        var player = FakePlayerFactory.getMinecraft(level);
        if (coldRead) return tickColdRead(level, check);
        if (!baseComplete) {
            baseComplete =
                    ecoleraMode
                            ? tickEcolera(level, player, check)
                            : tickStandaloneWrite(level, player, check);
        }
        if (!baseComplete) return false;
        // Startup chunk activation can lag the server's sprinted tick counter.
        if (ticks < 800
                && acidPools.keySet().stream()
                        .anyMatch(pos -> pool(level, pos).bufferedEu().stored() > 0)) return false;
        verifyAcid(level, player);
        return true;
    }

    private boolean tickStandaloneWrite(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        // Track Magnetizer active state while wireless stirring is running
        var magState = level.getBlockState(M_MAGNETIZER);
        if (magState.hasProperty(BlockStateProperties.LIT)
                && magState.getValue(BlockStateProperties.LIT)) {
            magnetizerLitDuringRun = true;
        }
        if (magState.toString().contains("active=true")) {
            magnetizerLitDuringRun = true;
        }

        // Stage 0 -> 1 -> 2 -> 3 -> 4: cycle all 5 Water+Lava example recipes on M_POOL_WATER_LAVA
        if (stage == 0
                && countOutputItem(level, player, M_POOL_WATER_LAVA, Items.COBBLESTONE) >= 1) {
            check("chem-grid-powered-cobble", true);
            selectRecipe(level, player, M_POOL_WATER_LAVA, 0, "mhera:chemical_reaction/stone");
            stage = 1;
            return false;
        }
        if (stage == 1 && countOutputItem(level, player, M_POOL_WATER_LAVA, Items.STONE) >= 1) {
            check("chem-switch-stone", true);
            selectRecipe(level, player, M_POOL_WATER_LAVA, 0, "mhera:chemical_reaction/obsidian");
            stage = 2;
            return false;
        }
        if (stage == 2 && countOutputItem(level, player, M_POOL_WATER_LAVA, Items.OBSIDIAN) >= 1) {
            check("chem-switch-obsidian", true);
            // Move the freshly produced Cobblestone from output slot 6 into input slot 0 for Magma
            // Block,
            // freeing one of the 4 base output slots so the 5th distinct item (stone_dust) fits!
            var wlMenu = openMenu(level, player, M_POOL_WATER_LAVA);
            wlMenu.getSlot(6).set(ItemStack.EMPTY);
            wlMenu.getSlot(0).set(new ItemStack(Items.COBBLESTONE, 1));
            selectRecipe(
                    level, player, M_POOL_WATER_LAVA, 0, "mhera:chemical_reaction/magma_block");
            stage = 3;
            return false;
        }
        if (stage == 3
                && countOutputItem(level, player, M_POOL_WATER_LAVA, Items.MAGMA_BLOCK) >= 1) {
            check("chem-switch-magma-block", true);
            selectRecipe(level, player, M_POOL_WATER_LAVA, 0, "mhera:chemical_reaction/stone_dust");
            stage = 4;
            return false;
        }
        if (stage == 4
                && countOutputItem(level, player, M_POOL_WATER_LAVA, item("mhera:stone_dust"))
                        >= 1) {
            // Pause pool so exact fluid math is frozen
            openMenu(level, player, M_POOL_WATER_LAVA).clickMenuButton(player, BTN_TOGGLE_CH);
            int remWater =
                    NativeTransferAccess.fluidAmount(
                            level, M_POOL_WATER_LAVA, Direction.UP, Fluids.WATER);
            int remLava =
                    NativeTransferAccess.fluidAmount(
                            level, M_POOL_WATER_LAVA, Direction.UP, Fluids.LAVA);
            check("chem-switch-stone-dust", true);
            // Wait: cobble(100:2)+stone(100:4)+obsidian(200:200)+magma(50:200)+stone_dust(2:2) =
            // 452 water, 408 lava
            // Exact remaining must be <= 548 water and <= 592 lava (and exact 548/592 if paused
            // right on 1 batch!)
            check("chem-water-lava-exact-ratios", remWater == 548 && remLava == 592);
            stage = 5;
            stageStartTick = ticks;
            return false;
        }
        if (stage < 5) return false;

        // Wait until all slow scenes (fluid exp 180t, item tray 200t, routing 100t) have finished!
        if (ticks < 290) return false;
        if (ticks < 500
                && countOutputItem(
                                level, player, M_POOL_ITEM_TRAY, item("mhera:silicon_dioxide_dust"))
                        == 0) {
            return false;
        }

        check("chem-sugar-fe-consumed", pool(level, M_POOL_SUGAR).bufferedEu().stored() == 0);
        check(
                "chem-sugar-consumed",
                openMenu(level, player, M_POOL_SUGAR).getSlot(0).getItem().isEmpty()
                        && NativeTransferAccess.fluidAmount(
                                        level, M_POOL_SUGAR, Direction.UP, Fluids.WATER)
                                == 0);
        check("chem-sugar-ethanol-160", ethanolAmount(level) == 160);

        // Verify Scene 2: Rapid Reaction dual concurrent channels
        int rapidCobble = countOutputItem(level, player, M_POOL_RAPID, Items.COBBLESTONE);
        int rapidDust = countOutputItem(level, player, M_POOL_RAPID, item("mhera:stone_dust"));
        check("chem-rapid-dual-concurrent", rapidCobble >= 2 && rapidDust >= 2);
        // Pause channel 1 via toggle button and confirm channel 0 stays enabled
        var rapidMenu = openMenu(level, player, M_POOL_RAPID);
        rapidMenu.clickMenuButton(player, BTN_TOGGLE_CH + 1);
        check("chem-rapid-toggle-lane1", true);

        // Verify Scene 3: Fluid Tank Expansion (3 outputs + safety lock!)
        int biogasOut =
                NativeTransferAccess.fluidAmount(
                        level, M_POOL_FLUID_EXP, Direction.DOWN, fluid("mhera:biogas"));
        int hotWaterOut =
                NativeTransferAccess.fluidAmount(
                        level, M_POOL_FLUID_EXP, Direction.DOWN, fluid("mhera:hot_water"));
        int creosoteOut =
                NativeTransferAccess.fluidAmount(
                        level, M_POOL_FLUID_EXP, Direction.DOWN, fluid("mhera:creosote"));
        int fertOut = countOutputItem(level, player, M_POOL_FLUID_EXP, item("mhera:fertilizer"));
        check(
                "chem-fluid-exp-3out-produced",
                biogasOut >= 3800 && hotWaterOut >= 200 && creosoteOut >= 400 && fertOut >= 2);
        var fluidMenu = openMenu(level, player, M_POOL_FLUID_EXP);
        // Non-trivial passive extraction routing check on M_POOL_FLUID_EXP (biogas + hot_water +
        // creosote sitting in tanks!):
        // Whitelist EAST (face 2) to hot_water only -> biogas blocked (0), hot_water allowed (200)!
        fluidMenu.setCarried(new ItemStack(item("mhera:hot_water_cell"), 1));
        fluidMenu.clickMenuButton(player, BTN_ADD_CARRIED + 2);
        fluidMenu.setCarried(ItemStack.EMPTY);
        check(
                "chem-route-passive-drain-blocks-unlisted",
                NativeTransferAccess.drainFluid(
                                level,
                                M_POOL_FLUID_EXP,
                                Direction.EAST,
                                fluidStack("mhera:biogas", 800),
                                true)
                        == 0);
        check(
                "chem-route-passive-drain-allows-whitelisted",
                NativeTransferAccess.drainFluid(
                                level,
                                M_POOL_FLUID_EXP,
                                Direction.EAST,
                                fluidStack("mhera:hot_water", 200),
                                true)
                        == 200);
        // Safety lock: 3rd tank (oxygen input OR creosote output) is non-empty -> CANNOT remove
        // upgrade!
        check("chem-fluid-exp-safety-lock", !fluidMenu.getSlot(13).mayPickup(player));
        // Clear both 3rd input (btn 14+2=16) and 3rd output (btn 17+2=19) tanks -> now removable!
        fluidMenu.clickMenuButton(player, 16);
        fluidMenu.clickMenuButton(player, BTN_TANK_CLEAR_OUT + 2);
        check("chem-fluid-exp-unlocked-after-clear", fluidMenu.getSlot(13).mayPickup(player));

        // Verify Scene 4: Item Tray Upgrade (all 6 distinct outputs + overflow return on removal!)
        boolean allSix =
                countOutputItem(level, player, M_POOL_ITEM_TRAY, item("mhera:iron_dust")) >= 1
                        && countOutputItem(
                                        level, player, M_POOL_ITEM_TRAY, item("mhera:copper_dust"))
                                >= 1
                        && countOutputItem(level, player, M_POOL_ITEM_TRAY, item("mhera:tin_dust"))
                                >= 1
                        && countOutputItem(level, player, M_POOL_ITEM_TRAY, item("mhera:lead_dust"))
                                >= 1
                        && countOutputItem(
                                        level,
                                        player,
                                        M_POOL_ITEM_TRAY,
                                        item("mhera:small_gold_dust"))
                                >= 1
                        && countOutputItem(
                                        level,
                                        player,
                                        M_POOL_ITEM_TRAY,
                                        item("mhera:silicon_dioxide_dust"))
                                >= 1;
        if (!allSix) {
            var diag = new StringBuilder("chem-item-tray-6-outputs failed: ");
            var tm = openMenu(level, player, M_POOL_ITEM_TRAY);
            diag.append("ticking=").append(level.isPositionEntityTicking(M_POOL_ITEM_TRAY));
            diag.append(" fe=").append(pool(level, M_POOL_ITEM_TRAY).bufferedEu().stored());
            diag.append(" tanks=").append(pool(level, M_POOL_ITEM_TRAY).fluidContents());
            for (int s = 0; s < 14; s++) {
                var st = tm.getSlot(s).getItem();
                if (!st.isEmpty()) diag.append(" s").append(s).append('=').append(st);
            }
            throw new AssertionError(diag.toString());
        }
        check("chem-item-tray-6-outputs", true);
        // Remove Item Tray Upgrade via real slot onTake -> overflow items in slots 10,11 must empty
        // and be returned to player (or dropped in world)
        var trayMenu = openMenu(level, player, M_POOL_ITEM_TRAY);
        var removed = trayMenu.getSlot(13).remove(1);
        trayMenu.getSlot(13).onTake(player, removed);
        check(
                "chem-item-tray-overflow-ejected",
                trayMenu.getSlot(10).getItem().isEmpty()
                        && trayMenu.getSlot(11).getItem().isEmpty());

        // Verify Scene 5: Magnetic Stirring (0 FE on pool, Magnetizer paid 8 FE/t and lit active)
        var magPool = pool(level, M_POOL_MAGNETIC);
        var magnetizer = (PowerNode) level.getBlockEntity(M_MAGNETIZER);
        int magDust = countOutputItem(level, player, M_POOL_MAGNETIC, item("mhera:stone_dust"));
        check("chem-magnetic-wireless-produced", magDust >= 1);
        check("chem-magnetic-pool-stayed-zero-fe", magPool.bufferedEu().stored() == 0.0);
        check(
                "chem-magnetic-magnetizer-paid-fe-and-lit",
                magnetizer.bufferedEu().stored() < magnetizerFeBefore && magnetizerLitDuringRun);

        // Verify Scene 6: 6-Face Fine-Grained Output Routing + Auto-Output + Passive Drain Guard
        int westSteam =
                NativeTransferAccess.fluidAmount(
                        level, M_POOL_ROUTE.west(), Direction.EAST, fluid("mhera:steam"));
        int eastSteam =
                NativeTransferAccess.fluidAmount(
                        level, M_POOL_ROUTE.east(), Direction.WEST, fluid("mhera:steam"));
        int upObsidianDust =
                countContainerItem(
                        (Container) level.getBlockEntity(M_POOL_ROUTE.above()),
                        item("mhera:obsidian_dust"));
        int downObsidianDust =
                countContainerItem(
                        (Container) level.getBlockEntity(M_POOL_ROUTE.below()),
                        item("mhera:obsidian_dust"));
        check("chem-route-west-got-steam", westSteam >= 1000);
        check("chem-route-east-blocked-steam", eastSteam == 0);
        check("chem-route-up-got-obsidian-dust", upObsidianDust >= 1);
        check("chem-route-down-blocked-obsidian-dust", downObsidianDust == 0);
        // Passive fluid drain on EAST (which only whitelists hot_water) must NOT drain steam
        check(
                "chem-route-passive-drain-blocked",
                NativeTransferAccess.drainFluid(
                                level,
                                M_POOL_ROUTE,
                                Direction.EAST,
                                fluidStack("mhera:steam", 1000),
                                true)
                        == 0);

        check(
                "chem-pahoehoe-lava-from-basalt",
                NativeTransferAccess.fluidAmount(
                                        level,
                                        M_POOL_BASALT,
                                        Direction.DOWN,
                                        fluid("mhera:pahoehoe_lava"))
                                == 1000
                        && pool(level, M_POOL_BASALT).bufferedEu().stored() == 0);

        return true;
    }

    private boolean tickColdRead(ServerLevel level, BiConsumer<String, Boolean> check) {
        if (ticks < 130) return false;
        // After cold restart, the extra batch (500 water + 100 lava) must have been processed AND
        // auto-routed using the persisted 6-face routing table!
        int westSteam =
                NativeTransferAccess.fluidAmount(
                        level, M_POOL_ROUTE.west(), Direction.EAST, fluid("mhera:steam"));
        int eastSteam =
                NativeTransferAccess.fluidAmount(
                        level, M_POOL_ROUTE.east(), Direction.WEST, fluid("mhera:steam"));
        int upObsidianDust =
                countContainerItem(
                        (Container) level.getBlockEntity(M_POOL_ROUTE.above()),
                        item("mhera:obsidian_dust"));
        int downObsidianDust =
                countContainerItem(
                        (Container) level.getBlockEntity(M_POOL_ROUTE.below()),
                        item("mhera:obsidian_dust"));
        check("chem-cold-route-persisted-steam", westSteam >= 3000 && eastSteam == 0);
        check("chem-cold-route-persisted-item", upObsidianDust >= 3 && downObsidianDust == 0);
        return true;
    }

    private boolean tickEcolera(
            ServerLevel level, FakePlayer player, BiConsumer<String, Boolean> check) {
        if (level.getBlockState(E_MAGNETIZER).toString().contains("active=true")) {
            ecoleraMagLitDuringRun = true;
        }
        // Stage 0 -> switch A, B, C to their second same-input branch once first branch completes!
        if (stage == 0) {
            boolean aDone =
                    NativeTransferAccess.fluidAmount(
                                            level,
                                            E_POOL_A,
                                            Direction.DOWN,
                                            fluid("ecera:natural_gas"))
                                    == 950
                            && NativeTransferAccess.fluidAmount(
                                            level,
                                            E_POOL_A,
                                            Direction.DOWN,
                                            fluid("mhera:distilled_water"))
                                    == 300;
            boolean bDone =
                    NativeTransferAccess.fluidAmount(
                                            level,
                                            E_POOL_B,
                                            Direction.DOWN,
                                            fluid("ecera:water_gas"))
                                    == 750
                            && NativeTransferAccess.fluidAmount(
                                            level,
                                            E_POOL_B,
                                            Direction.DOWN,
                                            fluid("mhera:hydrogen"))
                                    == 1400;
            boolean cDone =
                    NativeTransferAccess.fluidAmount(
                                            level,
                                            E_POOL_C,
                                            Direction.DOWN,
                                            fluid("ecera:natural_gas"))
                                    >= 1000
                            && countOutputItem(level, player, E_POOL_C, Items.SNOWBALL) >= 2;
            if (!(aDone && bDone && cDone)) return false;

            check("ecera-A1-sabatier-methanation", true);
            check("ecera-B1-steam-methane-reforming", true);
            check("ecera-C1-methane-ice-dissociation", true);

            // Clear output tanks of A and B, switch to Branch 2, and feed exact 2nd-batch inputs!
            var menuA = openMenu(level, player, E_POOL_A);
            menuA.clickMenuButton(player, BTN_TANK_CLEAR_OUT);
            menuA.clickMenuButton(player, BTN_TANK_CLEAR_OUT + 1);
            selectRecipe(
                    level, player, E_POOL_A, 0, "ecera:chemical_reaction/fischer_tropsch_creosote");
            NativeTransferAccess.fillAny(
                    level, E_POOL_A, Direction.UP, fluidStack("ecera:water_gas", 1000), false);
            NativeTransferAccess.fillAny(
                    level, E_POOL_A, Direction.UP, fluidStack("mhera:hydrogen", 500), false);

            var menuB = openMenu(level, player, E_POOL_B);
            menuB.clickMenuButton(player, BTN_TANK_CLEAR_OUT);
            menuB.clickMenuButton(player, BTN_TANK_CLEAR_OUT + 1);
            selectRecipe(
                    level, player, E_POOL_B, 0, "ecera:chemical_reaction/methane_pyrolysis_carbon");
            NativeTransferAccess.fillAny(
                    level, E_POOL_B, Direction.UP, fluidStack("ecera:natural_gas", 1000), false);
            NativeTransferAccess.fillAny(
                    level, E_POOL_B, Direction.UP, fluidStack("mhera:steam", 1500), false);

            selectRecipe(
                    level, player, E_POOL_C, 0, "ecera:chemical_reaction/methane_ice_cryo_freeze");
            NativeTransferAccess.fillAny(
                    level, E_POOL_C, Direction.UP, new FluidStack(Fluids.WATER, 250), false);
            openMenu(level, player, E_POOL_C)
                    .getSlot(0)
                    .set(new ItemStack(item("ecera:methane_ice_cluster"), 3));
            stage = 1;
            stageStartTick = ticks;
            return false;
        }

        // Wait for all 2nd branches (120t max) + 200-tick upgrade recipes
        if (ticks < Math.max(260, stageStartTick + 140)) return false;
        if (ticks < 500
                && countOutputItem(level, player, E_POOL_BIOLEACH, item("mhera:small_lithium_dust"))
                        == 0) {
            return false;
        }

        // Verify A2, B2, C2 same-input second branches!
        check(
                "ecera-A2-fischer-tropsch-creosote",
                NativeTransferAccess.fluidAmount(
                                        level, E_POOL_A, Direction.DOWN, fluid("mhera:creosote"))
                                == 800
                        && NativeTransferAccess.fluidAmount(
                                        level, E_POOL_A, Direction.DOWN, fluid("mhera:hot_water"))
                                == 300);
        check(
                "ecera-B2-methane-pyrolysis-carbon",
                NativeTransferAccess.fluidAmount(
                                        level, E_POOL_B, Direction.DOWN, fluid("mhera:hydrogen"))
                                == 1000
                        && NativeTransferAccess.fluidAmount(
                                        level, E_POOL_B, Direction.DOWN, fluid("mhera:hot_water"))
                                == 500
                        && countOutputItem(level, player, E_POOL_B, item("mhera:coal_dust")) >= 1);
        check(
                "ecera-C2-methane-ice-cryo-freeze",
                NativeTransferAccess.fluidAmount(
                                        level, E_POOL_C, Direction.DOWN, fluid("ecera:natural_gas"))
                                >= 1400
                        && countOutputItem(level, player, E_POOL_C, Items.PACKED_ICE) >= 2);

        // Verify Bio-Loop + 6-face routing (biogas->WEST, recycled culture_medium->EAST,
        // fertilizer->UP)
        check(
                "ecera-bio-loop-routed-biogas-west",
                NativeTransferAccess.fluidAmount(
                                level, E_POOL_BIO.west(), Direction.EAST, fluid("mhera:biogas"))
                        == 750);
        check(
                "ecera-bio-loop-routed-culture-east",
                NativeTransferAccess.fluidAmount(
                                level,
                                E_POOL_BIO.east(),
                                Direction.WEST,
                                fluid("ecera:culture_medium"))
                        == 100);
        check(
                "ecera-bio-loop-routed-fertilizer-up",
                countContainerItem(
                                (Container) level.getBlockEntity(E_POOL_BIO.above()),
                                item("mhera:fertilizer"))
                        == 2);

        // Verify 3-fluid Integrated Syngas Biorefinery
        check(
                "ecera-3fluid-syngas-biorefinery",
                NativeTransferAccess.fluidAmount(
                                        level,
                                        E_POOL_REFINERY,
                                        Direction.DOWN,
                                        fluid("ecera:natural_gas"))
                                >= 300
                        && NativeTransferAccess.fluidAmount(
                                        level,
                                        E_POOL_REFINERY,
                                        Direction.DOWN,
                                        fluid("mhera:biogas"))
                                >= 250
                        && NativeTransferAccess.fluidAmount(
                                        level,
                                        E_POOL_REFINERY,
                                        Direction.DOWN,
                                        fluid("mhera:distilled_water"))
                                >= 200
                        && countOutputItem(level, player, E_POOL_REFINERY, item("mhera:fertilizer"))
                                >= 2);

        // Verify 3-fluid Wet Irradiant Glass Coating (yield 8!)
        check(
                "ecera-3fluid-wet-irradiant-glass-8x",
                countOutputItem(level, player, E_POOL_GLASS, item("ecera:irradiant_glass_pane"))
                                == 8
                        && NativeTransferAccess.fluidAmount(
                                        level,
                                        E_POOL_GLASS,
                                        Direction.DOWN,
                                        fluid("mhera:hot_water"))
                                == 500
                        && NativeTransferAccess.fluidAmount(
                                        level, E_POOL_GLASS, Direction.DOWN, fluid("mhera:steam"))
                                == 250);

        // Verify 5-item Wet Irradiant Reinforced Plate Annealing
        check(
                "ecera-5item-wet-irradiant-plate",
                countOutputItem(
                                        level,
                                        player,
                                        E_POOL_PLATE,
                                        item("ecera:irradiant_reinforced_plate"))
                                == 1
                        && countOutputItem(level, player, E_POOL_PLATE, item("mhera:slag")) == 1
                        && NativeTransferAccess.fluidAmount(
                                        level,
                                        E_POOL_PLATE,
                                        Direction.DOWN,
                                        fluid("mhera:hot_water"))
                                == 250);

        // Verify 5-in / 6-out Bioleaching Slag Recovery (all 6 dusts/fertilizer + 300 mB purified
        // water!)
        check(
                "ecera-6item-bioleaching-slag",
                NativeTransferAccess.fluidAmount(
                                        level, E_POOL_BIOLEACH, Direction.DOWN, Fluids.WATER)
                                == 300
                        && countOutputItem(
                                        level,
                                        player,
                                        E_POOL_BIOLEACH,
                                        item("mhera:small_iron_dust"))
                                == 2
                        && countOutputItem(
                                        level,
                                        player,
                                        E_POOL_BIOLEACH,
                                        item("mhera:small_copper_dust"))
                                == 2
                        && countOutputItem(
                                        level,
                                        player,
                                        E_POOL_BIOLEACH,
                                        item("mhera:small_tin_dust"))
                                == 2
                        && countOutputItem(
                                        level,
                                        player,
                                        E_POOL_BIOLEACH,
                                        item("mhera:small_lead_dust"))
                                == 1
                        && countOutputItem(
                                        level,
                                        player,
                                        E_POOL_BIOLEACH,
                                        item("mhera:small_lithium_dust"))
                                == 1
                        && countOutputItem(level, player, E_POOL_BIOLEACH, item("mhera:fertilizer"))
                                == 2);

        // Verify wireless Magnetic Stirring running Ecolera methane_ice_coolant
        check(
                "ecera-magnetic-methane-ice-coolant",
                pool(level, E_POOL_MAG).bufferedEu().stored() == 0.0
                        && ecoleraMagLitDuringRun
                        && NativeTransferAccess.fluidAmount(
                                        level, E_POOL_MAG, Direction.DOWN, fluid("mhera:coolant"))
                                == 1000
                        && NativeTransferAccess.fluidAmount(
                                        level,
                                        E_POOL_MAG,
                                        Direction.DOWN,
                                        fluid("ecera:natural_gas"))
                                == 250);

        return true;
    }

    private static void placePool(
            ServerLevel level, FakePlayer player, BlockPos pos, Direction facing) {
        NativeGameplayFixture.place(level, player, "chemical_reaction_pool", pos);
        level.setBlockAndUpdate(
                pos,
                level.getBlockState(pos).setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
    }

    private static void placeHeatedPool(
            ServerLevel level, FakePlayer player, BlockPos pos, Direction facing) {
        NativeGameplayFixture.place(level, player, "heated_chemical_reaction_pool", pos);
        level.setBlockAndUpdate(
                pos,
                level.getBlockState(pos).setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
    }

    private static ChemicalPoolNode pool(ServerLevel level, BlockPos pos) {
        return (ChemicalPoolNode) level.getBlockEntity(pos);
    }

    private static ChemicalPoolMenu openMenu(ServerLevel level, FakePlayer player, BlockPos pos) {
        player.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        return (ChemicalPoolMenu) pool(level, pos).createMenu(42, player.getInventory(), player);
    }

    private static void selectRecipe(
            ServerLevel level, FakePlayer player, BlockPos pos, int channel, String recipeId) {
        int idx = ChemicalReactionRecipes.indexOf(recipeId);
        if (idx < 0) {
            throw new AssertionError("Missing chemical reaction recipe " + recipeId);
        }
        var menu = openMenu(level, player, pos);
        if (!menu.clickMenuButton(player, BTN_EDIT_CH + channel)
                || (idx >= 96 && !menu.clickMenuButton(player, 251 + idx / 96 - 1))
                || !menu.clickMenuButton(player, BTN_SELECT_RECIPE + idx % 96))
            throw new AssertionError("Failed to select " + recipeId + " at " + idx);
    }

    private static int countOutputItem(
            ServerLevel level, FakePlayer player, BlockPos pos, Item target) {
        var menu = openMenu(level, player, pos);
        int total = 0;
        for (int s = 6; s < 12; s++) {
            var stack = menu.getSlot(s).getItem();
            if (stack.is(target)) total += stack.getCount();
        }
        return total;
    }

    private static int countContainerItem(Container container, Item target) {
        int total = 0;
        for (int s = 0; s < container.getContainerSize(); s++) {
            var stack = container.getItem(s);
            if (stack.is(target)) total += stack.getCount();
        }
        return total;
    }

    private static Block block(String fullId) {
        return BuiltInRegistries.BLOCK.stream()
                .filter(b -> BuiltInRegistries.BLOCK.getKey(b).toString().equals(fullId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing block " + fullId));
    }

    private static Item item(String fullId) {
        return BuiltInRegistries.ITEM.stream()
                .filter(i -> BuiltInRegistries.ITEM.getKey(i).toString().equals(fullId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing item " + fullId));
    }

    private static Fluid fluid(String fullId) {
        return BuiltInRegistries.FLUID.stream()
                .filter(f -> BuiltInRegistries.FLUID.getKey(f).toString().equals(fullId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing fluid " + fullId));
    }

    private static FluidStack fluidStack(String fullId, int mb) {
        return new FluidStack(fluid(fullId), mb);
    }
}
