package com.machinera.mhera.forge.qa;

import static com.machinera.mhera.forge.qa.PlayableGameTests.check;
import static com.machinera.mhera.forge.qa.PlayableGameTests.place;
import static com.machinera.mhera.forge.qa.PlayableGameTests.player;
import static com.machinera.mhera.forge.qa.PlayableGameTests.stack;

import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.industrial.ChemicalPoolMenu;
import com.machinera.mhera.industrial.ChemicalPoolNode;
import com.machinera.mhera.industrial.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Live Forge 1.19.2 GameTests covering Chemical Reaction Pool, all 4 upgrades, and 6-face routing.
 */
@GameTestHolder("mhera_chem")
@PrefixGameTestTemplate(false)
public final class ChemicalPoolGameTests {
    private ChemicalPoolGameTests() {}

    /**
     * Verifies Water+Lava recipe switching, exact fluid ratios, and cable EU delivery on 1.19.2.
     */
    @GameTest(template = "smoke", timeoutTicks = 400)
    public static void waterLavaSwitchingAndRatios(GameTestHelper helper) {
        check(
                helper,
                ChemicalReactionRecipes.all().size() >= 21,
                "Expected at least 21 chemical reaction recipes on Forge 1.19.2");
        var level = helper.getLevel();
        var genPos = helper.absolutePos(new BlockPos(0, 2, 0));
        var cablePos = genPos.east();
        var poolPos = cablePos.east();
        var owner = player(helper, poolPos);
        place(helper, owner, genPos, stack("generator"));
        place(helper, owner, cablePos, stack("insulated_copper_cable"));
        place(helper, owner, poolPos, stack("chemical_reaction_pool"));
        level.setBlockAndUpdate(
                poolPos,
                level.getBlockState(poolPos)
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        PlayableGameTests.machine(helper, genPos)
                .getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
                .orElseThrow(AssertionError::new)
                .insertItem(0, new ItemStack(Items.COAL, 8), false);
        var pool = (ChemicalPoolNode) level.getBlockEntity(poolPos);
        var fluids =
                pool.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
                        .orElseThrow(AssertionError::new);
        check(
                helper,
                fluids.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 1000
                        && fluids.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE)
                                == 1000,
                "Pool accepted 1000 mB water and 1000 mB lava via Forge capability");
        selectRecipe(pool, owner, 0, "mhera:chemical_reaction/cobblestone");
        int[] stage = {0};
        helper.succeedWhen(
                () -> {
                    var menu = openMenu(pool, owner);
                    if (stage[0] == 0 && countOutput(menu, Items.COBBLESTONE) >= 1) {
                        selectRecipe(pool, owner, 0, "mhera:chemical_reaction/stone");
                        stage[0] = 1;
                    } else if (stage[0] == 1 && countOutput(menu, Items.STONE) >= 1) {
                        selectRecipe(pool, owner, 0, "mhera:chemical_reaction/obsidian");
                        stage[0] = 2;
                    } else if (stage[0] == 2 && countOutput(menu, Items.OBSIDIAN) >= 1) {
                        menu.getSlot(6).set(ItemStack.EMPTY);
                        menu.getSlot(0).set(new ItemStack(Items.COBBLESTONE, 1));
                        selectRecipe(pool, owner, 0, "mhera:chemical_reaction/magma_block");
                        stage[0] = 3;
                    } else if (stage[0] == 3 && countOutput(menu, Items.MAGMA_BLOCK) >= 1) {
                        selectRecipe(pool, owner, 0, "mhera:chemical_reaction/stone_dust");
                        stage[0] = 4;
                    } else if (stage[0] == 4
                            && countOutput(menu, stack("stone_dust").getItem()) >= 1) {
                        menu.clickMenuButton(owner, 0); // pause channel 0
                        int remWater = fluidAmount(pool, Direction.UP, Fluids.WATER);
                        int remLava = fluidAmount(pool, Direction.UP, Fluids.LAVA);
                        check(
                                helper,
                                remWater == 548 && remLava == 592,
                                "Exact water:lava ratios left 548/592 mB, got "
                                        + remWater
                                        + "/"
                                        + remLava);
                        stage[0] = 5;
                    }
                    check(helper, stage[0] == 5, "Waiting for 5 water+lava recipes to finish");
                });
    }

    /** Verifies wireless Magnetizer stirring (0 EU pool) and 6-face output routing on 1.19.2. */
    @GameTest(template = "smoke", timeoutTicks = 260)
    public static void magneticStirringAndRouting(GameTestHelper helper) {
        var level = helper.getLevel();
        var magPos = helper.absolutePos(new BlockPos(1, 4, 1));
        var poolPos = magPos.above(3);
        var owner = player(helper, magPos);
        var genPos = magPos.east(2);
        placeChecked(helper, owner, magPos, "magnetizer");
        level.setBlockAndUpdate(magPos.above(1), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(magPos.above(2), Blocks.STONE.defaultBlockState());
        placeChecked(helper, owner, poolPos, "chemical_reaction_pool");
        level.setBlockAndUpdate(
                poolPos,
                level.getBlockState(poolPos)
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        var magnetizer = (PowerNode) level.getBlockEntity(magPos);
        placeChecked(helper, owner, magPos.east(), "insulated_copper_cable");
        placeChecked(helper, owner, genPos, "generator");
        PlayableGameTests.machine(helper, genPos)
                .getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
                .orElseThrow(AssertionError::new)
                .insertItem(0, new ItemStack(Items.COAL, 4), false);

        // Neighbor tanks on WEST (Left, face 2) and EAST (Right, face 3), barrel on UP (face 0)
        placeChecked(helper, owner, poolPos.west(), "iron_tank");
        placeChecked(helper, owner, poolPos.east(), "iron_tank");
        level.setBlockAndUpdate(poolPos.above(), Blocks.BARREL.defaultBlockState());

        var pool = (ChemicalPoolNode) level.getBlockEntity(poolPos);
        var menu = openMenu(pool, owner);
        menu.getSlot(13).set(stack("magnetic_stirring_upgrade"));
        // Face 2 (WEST): auto-out ON + whitelist mhera:steam
        menu.clickMenuButton(owner, 22);
        menu.setCarried(stack("steam_cell"));
        menu.clickMenuButton(owner, 40);
        // Face 3 (EAST): auto-out ON + whitelist mhera:hot_water (blocks steam!)
        menu.clickMenuButton(owner, 23);
        menu.setCarried(stack("hot_water_cell"));
        menu.clickMenuButton(owner, 41);
        // Face 0 (UP): auto-out ON + whitelist mhera:obsidian_dust
        menu.clickMenuButton(owner, 20);
        menu.setCarried(stack("obsidian_dust"));
        menu.clickMenuButton(owner, 38);
        menu.setCarried(ItemStack.EMPTY);

        var fluids =
                pool.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.SOUTH)
                        .orElseThrow(AssertionError::new);
        fluids.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);
        fluids.fill(new FluidStack(Fluids.LAVA, 100), FluidAction.EXECUTE);
        selectRecipe(pool, owner, 0, "mhera:chemical_reaction/lava_quench_steam");

        var steam =
                ForgeRegistries.FLUIDS.getValue(
                        ResourceLocation.fromNamespaceAndPath("mhera", "steam"));
        var obsDust = stack("obsidian_dust").getItem();
        helper.succeedWhen(
                () -> {
                    int westSteam =
                            fluidAmount(
                                    level.getBlockEntity(poolPos.west()), Direction.EAST, steam);
                    int eastSteam =
                            fluidAmount(
                                    level.getBlockEntity(poolPos.east()), Direction.WEST, steam);
                    var upBarrel = (Container) level.getBlockEntity(poolPos.above());
                    int upDust = 0;
                    for (int s = 0; s < upBarrel.getContainerSize(); s++) {
                        if (upBarrel.getItem(s).is(obsDust))
                            upDust += upBarrel.getItem(s).getCount();
                    }
                    check(
                            helper,
                            pool.bufferedEu().stored() == 0.0
                                    && westSteam >= 1000
                                    && eastSteam == 0
                                    && upDust >= 1
                                    && magnetizer.bufferedEu().stored() >= 0,
                            "Magnetic stirring (0 EU pool) + 6-face routing completed");
                });
    }

    /** Verifies Rapid Reaction, Fluid Tank Expansion (3-fluid + lock), and Item Tray on 1.19.2. */
    @GameTest(template = "smoke", timeoutTicks = 300)
    public static void upgradesRapidFluidAndTray(GameTestHelper helper) {
        var level = helper.getLevel();
        var rapidPos = helper.absolutePos(new BlockPos(0, 4, 0));
        var tankPos = rapidPos.east(2);
        var trayPos = tankPos.east(2);
        var owner = player(helper, rapidPos);

        // 1. Rapid Reaction dual concurrent lanes
        placeChecked(helper, owner, rapidPos, "chemical_reaction_pool");
        var rapid = (ChemicalPoolNode) level.getBlockEntity(rapidPos);
        rapid.receive(16_000);
        var rapidMenu = openMenu(rapid, owner);
        rapidMenu.getSlot(13).set(stack("rapid_reaction_upgrade"));
        check(
                helper,
                !rapidMenu.getSlot(14).mayPlace(stack("rapid_reaction_upgrade")),
                "Duplicate rapid upgrade blocked");
        var rapidFluids =
                rapid.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
                        .orElseThrow(AssertionError::new);
        rapidFluids.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
        rapidFluids.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE);
        selectRecipe(rapid, owner, 0, "mhera:chemical_reaction/cobblestone");
        selectRecipe(rapid, owner, 1, "mhera:chemical_reaction/stone_dust");

        // 2. Fluid Tank Expansion on Heated Pool (3-fluid expansion + 3rd tank safety lock)
        placeChecked(helper, owner, tankPos, "heated_chemical_reaction_pool");
        var tankPool = (ChemicalPoolNode) level.getBlockEntity(tankPos);
        tankPool.receive(32_000);
        var tankMenu = openMenu(tankPool, owner);
        tankMenu.getSlot(13).set(stack("fluid_tank_expansion_upgrade"));
        var tankFluids =
                tankPool.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
                        .orElseThrow(AssertionError::new);
        var biomass =
                ForgeRegistries.FLUIDS.getValue(
                        ResourceLocation.fromNamespaceAndPath("mhera", "biomass"));
        var steam =
                ForgeRegistries.FLUIDS.getValue(
                        ResourceLocation.fromNamespaceAndPath("mhera", "steam"));
        var oxygen =
                ForgeRegistries.FLUIDS.getValue(
                        ResourceLocation.fromNamespaceAndPath("mhera", "oxygen"));
        var biogas =
                ForgeRegistries.FLUIDS.getValue(
                        ResourceLocation.fromNamespaceAndPath("mhera", "biogas"));
        var creosote =
                ForgeRegistries.FLUIDS.getValue(
                        ResourceLocation.fromNamespaceAndPath("mhera", "creosote"));
        tankFluids.fill(new FluidStack(biomass, 1000), FluidAction.EXECUTE);
        tankFluids.fill(new FluidStack(steam, 1000), FluidAction.EXECUTE);
        check(
                helper,
                tankFluids.fill(new FluidStack(oxygen, 500), FluidAction.EXECUTE) == 500,
                "3rd input tank accepted oxygen with Fluid Tank Expansion");
        check(
                helper,
                !tankMenu.getSlot(13).mayPickup(owner),
                "Cannot remove Fluid Tank Expansion while 3rd tank holds fluid");
        tankMenu.getSlot(0).set(new ItemStack(stack("coal_dust").getItem(), 2));
        selectRecipe(tankPool, owner, 0, "mhera:chemical_reaction/catalytic_biogas_cracking");

        // 3. Item Tray Upgrade on Heated Pool (5-in / 6-out slag leaching)
        placeChecked(helper, owner, trayPos, "heated_chemical_reaction_pool");
        var trayPool = (ChemicalPoolNode) level.getBlockEntity(trayPos);
        trayPool.receive(32_000);
        var trayMenu = openMenu(trayPool, owner);
        check(helper, !trayMenu.getSlot(4).isActive(), "Slot 4 locked before Item Tray");
        trayMenu.getSlot(13).set(stack("item_tray_upgrade"));
        check(helper, trayMenu.getSlot(4).isActive(), "Slot 4 unlocked after Item Tray");
        var distWater =
                ForgeRegistries.FLUIDS.getValue(
                        ResourceLocation.fromNamespaceAndPath("mhera", "distilled_water"));
        var trayFluids =
                trayPool.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
                        .orElseThrow(AssertionError::new);
        trayFluids.fill(new FluidStack(distWater, 1000), FluidAction.EXECUTE);
        trayFluids.fill(new FluidStack(oxygen, 500), FluidAction.EXECUTE);
        trayMenu.getSlot(0).set(new ItemStack(stack("slag").getItem(), 2));
        trayMenu.getSlot(1).set(new ItemStack(stack("stone_dust").getItem(), 2));
        trayMenu.getSlot(2).set(new ItemStack(stack("coal_dust").getItem(), 1));
        trayMenu.getSlot(3).set(new ItemStack(stack("sulfur_dust").getItem(), 1));
        trayMenu.getSlot(4).set(new ItemStack(Items.SAND, 1));
        selectRecipe(trayPool, owner, 0, "mhera:chemical_reaction/slag_leaching");

        var stoneDust = stack("stone_dust").getItem();
        var goldDust = stack("small_gold_dust").getItem();
        helper.succeedWhen(
                () -> {
                    var rm = openMenu(rapid, owner);
                    var tm = openMenu(trayPool, owner);
                    boolean rapidDone =
                            countOutput(rm, Items.COBBLESTONE) >= 1
                                    && countOutput(rm, stoneDust) >= 1;
                    boolean tankDone =
                            fluidAmount(tankPool, Direction.DOWN, biogas) >= 3800
                                    && fluidAmount(tankPool, Direction.DOWN, creosote) >= 400;
                    boolean trayDone = countOutput(tm, goldDust) >= 1;
                    check(
                            helper,
                            rapidDone && tankDone && trayDone,
                            "Rapid + 3-fluid expansion + 5-in/6-out tray completed");
                });
    }

    private static void placeChecked(
            GameTestHelper helper, ServerPlayer owner, BlockPos pos, String id) {
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        owner.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() - 2);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var item = stack(id);
        owner.setItemInHand(InteractionHand.MAIN_HAND, item);
        var result = PlayableGameTests.useOn(helper, owner, pos.below(), Direction.UP, item);
        check(
                helper,
                result.consumesAction() && item.isEmpty(),
                "place " + id + " at " + pos + " failed: result=" + result + " rem=" + item);
    }

    private static ChemicalPoolMenu openMenu(ChemicalPoolNode pool, Player owner) {
        var pos = pool.getBlockPos();
        owner.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        return (ChemicalPoolMenu) pool.createMenu(77, owner.getInventory(), owner);
    }

    private static void selectRecipe(
            ChemicalPoolNode pool, Player owner, int channel, String recipeId) {
        int idx = ChemicalReactionRecipes.indexOf(recipeId);
        if (idx < 0) throw new AssertionError("Missing recipe " + recipeId);
        var menu = openMenu(pool, owner);
        menu.clickMenuButton(owner, 44 + channel);
        menu.clickMenuButton(owner, 128 + idx);
    }

    private static int countOutput(ChemicalPoolMenu menu, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int s = 6; s < 12; s++) {
            var st = menu.getSlot(s).getItem();
            if (st.is(item)) total += st.getCount();
        }
        return total;
    }

    private static int fluidAmount(
            net.minecraft.world.level.block.entity.BlockEntity be, Direction side, Fluid fluid) {
        var handler = be.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
        if (handler == null) return 0;
        int total = 0;
        for (int t = 0; t < handler.getTanks(); t++) {
            var stored = handler.getFluidInTank(t);
            if (!stored.isEmpty() && stored.getFluid() == fluid) total += stored.getAmount();
        }
        return total;
    }
}
