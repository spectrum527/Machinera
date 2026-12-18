package com.machinera.mhera.gametest;

import com.machinera.mhera.content.ChemicalReactionRecipe;
import com.machinera.mhera.content.ChemicalReactionRecipes;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.content.UpgradeRegistry;
import com.machinera.mhera.industrial.ChemicalPoolNode;
import java.io.File;
import java.util.List;
import javax.xml.parsers.ParserConfigurationException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Registers the report writer and smoke test for the 1.21.1 development server. */
@Mod("mhera_gametest")
@GameTestHolder("mhera_gametest")
@PrefixGameTestTemplate(false)
public final class GameTestFixtures {
    /** Installs the native per-case reporter in the isolated run directory. */
    public GameTestFixtures(IEventBus modBus) throws ParserConfigurationException {
        GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(new File("game-test.xml")));
        String phase = System.getProperty("mhera.qa.worldPhase");
        if (phase != null) {
            new PlatformWorldFixture(phase, modBus);
        }
    }

    /** Checks that the live test world loads the template and keeps a block placed by the test. */
    @GameTest(template = "smoke", required = true, timeoutTicks = 20)
    public static void harnessSmoke(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded("mhera"), "The production mod was not loaded");
        // The template starts one block above the structure block used as the origin.
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, 0, 1, 0);
        helper.setBlock(0, 2, 0, Blocks.IRON_BLOCK);
        helper.runAfterDelay(
                2,
                () -> {
                    helper.assertBlockPresent(Blocks.IRON_BLOCK, 0, 2, 0);
                    helper.succeed();
                });
    }

    /**
     * Exercises native component matching, output limits, overlapping ingredients and one addon
     * upgrade.
     */
    @GameTest(template = "smoke", required = true, timeoutTicks = 200)
    public static void chemicalPoolBatch(GameTestHelper helper) {
        ChemicalReactionRecipes.registerAddon(
                new ChemicalReactionRecipe(
                        "mhera_gametest:batch",
                        List.of(),
                        List.of(
                                new ChemicalReactionRecipe.ItemIngredient("#minecraft:planks", 1),
                                new ChemicalReactionRecipe.ItemIngredient(
                                        "minecraft:oak_planks", 1)),
                        List.of(),
                        List.of(new ChemicalReactionRecipe.ItemOutput("minecraft:ender_pearl", 31)),
                        80,
                        4));
        UpgradeRegistry.register(
                "minecraft:stick",
                true,
                (stats, n, d, e, r, t) ->
                        new ProcessingUpgrades.Stats(1, 7, stats.capacity() + 100, 1, t));
        var pos = new BlockPos(0, 2, 0);
        helper.setBlock(
                pos,
                BuiltInRegistries.BLOCK
                        .getOptional(ResourceLocation.parse("mhera:chemical_reaction_pool"))
                        .orElseThrow());
        var level = helper.getLevel();
        var pool = (ChemicalPoolNode) level.getBlockEntity(helper.absolutePos(pos));
        var player = FakePlayerFactory.getMinecraft(level);
        var menu = pool.createMenu(1, player.getInventory(), player);
        var upgrade = new ItemStack(Items.STICK);
        helper.assertTrue(menu.getSlot(17).mayPlace(upgrade), "addon upgrade was rejected");
        menu.getSlot(17).set(upgrade);
        menu.getSlot(0).set(new ItemStack(Items.OAK_PLANKS));
        menu.getSlot(1).set(new ItemStack(Items.SPRUCE_PLANKS));
        var named = new ItemStack(Items.ENDER_PEARL);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("keep separate"));
        menu.getSlot(7).set(named);
        menu.getSlot(8).set(new ItemStack(Items.STONE, 64));
        menu.getSlot(9).set(new ItemStack(Items.STONE, 64));
        pool.receive(100);
        // GameTestServer ticks without sleeping while entity chunk loading completes
        // asynchronously;
        // wait until BlockEntity ticking is live before timing the blocked and unblocked phases.
        helper.startSequence()
                .thenWaitUntil(
                        () ->
                                helper.assertTrue(
                                        pool.ranThisTick(level),
                                        "pool chunk did not start ticking"))
                .thenExecuteAfter(
                        4,
                        () -> {
                            helper.assertTrue(
                                    pool.ranThisTick(level)
                                            && pool.bufferedEu().stored() == 100
                                            && menu.getSlot(0).hasItem()
                                            && menu.getSlot(1).hasItem()
                                            && !menu.getSlot(6).hasItem(),
                                    "blocked output consumed input or power");
                            menu.getSlot(8).set(ItemStack.EMPTY);
                        })
                .thenExecuteAfter(
                        6,
                        () -> {
                            helper.assertTrue(
                                    !menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem(),
                                    "overlapping inputs did not match");
                            helper.assertTrue(
                                    menu.getSlot(6).getItem().getCount() == 16
                                            && menu.getSlot(8).getItem().getCount() == 15
                                            && menu.getSlot(7).getItem().getCount() == 1,
                                    "incorrect native stack split or component merge");
                            helper.assertTrue(
                                    pool.bufferedEu().stored() == 93
                                            && pool.bufferedEu().capacity() == 64100,
                                    "addon upgrade was not applied exactly once");
                        })
                .thenSucceed();
    }
}
