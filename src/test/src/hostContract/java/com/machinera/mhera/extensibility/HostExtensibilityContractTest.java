package com.machinera.mhera.extensibility;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.audio.IndustrialSounds;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.equipment.ArmorEffects;
import com.machinera.mhera.gameplay.CableBlock;
import com.machinera.mhera.gameplay.EnergyNetwork;
import com.machinera.mhera.gameplay.IndustrialMachine;
import com.machinera.mhera.gameplay.PortableGear;
import com.machinera.mhera.gui.PanelGraphics;
import com.machinera.mhera.industrial.WorkshopIngredient;
import com.machinera.mhera.industrial.WorkshopOutput;
import com.machinera.mhera.industrial.WorkshopRecipe;
import com.machinera.mhera.industrial.WorkshopRecipeRegistry;
import com.machinera.mhera.logistics.CellFamily;
import com.machinera.mhera.logistics.CellPlatform;
import com.machinera.mhera.logistics.FluidContentsProvider;
import com.machinera.mhera.power.CableConnectable;
import com.machinera.mhera.power.EraMachineSupport;
import com.machinera.mhera.power.EuBuffer;
import com.machinera.mhera.power.EuItem;
import com.machinera.mhera.power.EuItems;
import com.machinera.mhera.power.PowerOutputProvider;
import com.machinera.mhera.power.WindMeterTarget;
import com.machinera.mhera.power.WorldEnergy;
import com.machinera.mhera.power.WorldHeat;
import com.machinera.mhera.power.WorldHeatSource;
import com.machinera.mhera.power.WorldKineticSource;
import com.machinera.mhera.power.WorldPowerPort;
import com.machinera.mhera.world.MachineAutomation;
import com.machinera.mhera.world.PaintableTarget;
import com.machinera.mhera.wrench.WrenchNative;
import com.machinera.mhera.wrench.WrenchTarget;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforge.registries.GameData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * NeoForge host-adapter contracts for Machinera 2.3.0 extensibility APIs and 2.2.2 ecosystem binary
 * compatibility (Transitera / Monetera / Computera).
 */
class HostExtensibilityContractTest {
    @AfterEach
    void cleanupRegistries() {
        WorkshopRecipeRegistry.clearAddonsForTest();
        IndustrialSounds.clearAddonLoopsForTest();
        CellFamily.clearAddonRegistrationsForTest();
    }

    @Test
    void workshopRecipeRegistryCoexistenceDynamicReplacementFilterAndBladeHardness() {
        int baseRolling = WorkshopRecipeRegistry.recipesFor("metal_former_rolling").size();

        WorkshopRecipeRegistry.registerAddon(
                "metal_former_rolling",
                new WorkshopRecipe(
                        "avera:mana_plate",
                        List.of(new WorkshopIngredient("avera:mana_ingot", 1)),
                        List.of(new WorkshopOutput("avera:mana_plate", 1)),
                        Map.of()));
        WorkshopRecipeRegistry.registerAddon(
                "metal_former_rolling",
                new WorkshopRecipe(
                        "ecera:sunnarium_plate",
                        List.of(new WorkshopIngredient("ecera:sunnarium_ingot", 1)),
                        List.of(new WorkshopOutput("ecera:sunnarium_plate", 1)),
                        Map.of()));

        assertEquals(
                baseRolling + 2, WorkshopRecipeRegistry.recipesFor("metal_former_rolling").size());

        // Dynamic replacement is isolated per owner.
        WorkshopRecipeRegistry.replaceDynamicRecipes(
                "avera",
                "metal_former_rolling",
                List.of(
                        new WorkshopRecipe(
                                "avera:dynamic_1",
                                List.of(new WorkshopIngredient("avera:raw_a", 1)),
                                List.of(new WorkshopOutput("avera:out_a", 1)),
                                Map.of())));
        WorkshopRecipeRegistry.replaceDynamicRecipes(
                "ecera",
                "metal_former_rolling",
                List.of(
                        new WorkshopRecipe(
                                "ecera:dynamic_1",
                                List.of(new WorkshopIngredient("ecera:raw_b", 1)),
                                List.of(new WorkshopOutput("ecera:out_b", 1)),
                                Map.of())));
        assertEquals(
                baseRolling + 4, WorkshopRecipeRegistry.recipesFor("metal_former_rolling").size());

        WorkshopRecipeRegistry.replaceDynamicRecipes("avera", "metal_former_rolling", List.of());
        assertEquals(
                baseRolling + 3, WorkshopRecipeRegistry.recipesFor("metal_former_rolling").size());
        assertTrue(
                WorkshopRecipeRegistry.recipesFor("metal_former_rolling").stream()
                        .anyMatch(r -> r.id().equals("ecera:dynamic_1")));

        // Filter hides matching recipes cleanly.
        WorkshopRecipeRegistry.registerFilter(
                (machine, recipe) -> !recipe.id().equals("avera:mana_plate"));
        assertFalse(
                WorkshopRecipeRegistry.recipesFor("metal_former_rolling").stream()
                        .anyMatch(r -> r.id().equals("avera:mana_plate")));

        // Blade hardness preserves built-ins and registers custom blades.
        assertEquals(3, WorkshopRecipeRegistry.bladeHardness("mhera:iron_cutting_blade"));
        assertEquals(6, WorkshopRecipeRegistry.bladeHardness("mhera:steel_cutting_blade"));
        assertEquals(9, WorkshopRecipeRegistry.bladeHardness("mhera:diamond_cutting_blade"));
        WorkshopRecipeRegistry.registerBladeHardness("ecera:iridium_cutting_blade", 12);
        assertEquals(12, WorkshopRecipeRegistry.bladeHardness("ecera:iridium_cutting_blade"));
    }

    @Test
    void workshopRecipeRegistryInvalidateCacheRefreshesDynamicFilterImmediately() throws Exception {
        WorkshopRecipeRegistry.registerAddon(
                WorkshopRecipeRegistry.METAL_FORMER_ROLLING,
                new WorkshopRecipe(
                        "mnera:coin_rolling",
                        List.of(new WorkshopIngredient("minecraft:gold_ingot", 1)),
                        List.of(new WorkshopOutput("mnera:gold_coin", 4)),
                        Map.of()));

        var disableCoinRecipe = new AtomicBoolean(false);
        WorkshopRecipeRegistry.registerFilter(
                (machine, recipe) ->
                        !(disableCoinRecipe.get()
                                && WorkshopRecipeRegistry.METAL_FORMER_ROLLING.equals(machine)
                                && recipe.id().equals("mnera:coin_rolling")));

        Method internalRecipesFor =
                WorkshopRecipeRegistry.class.getDeclaredMethod("internalRecipesFor", String.class);
        internalRecipesFor.setAccessible(true);

        // Prime both public and internal caches with the dynamic toggle off.
        assertTrue(
                WorkshopRecipeRegistry.recipesFor(WorkshopRecipeRegistry.METAL_FORMER_ROLLING)
                        .stream()
                        .anyMatch(r -> r.id().equals("mnera:coin_rolling")));
        int baseInternalCount =
                ((List<?>)
                                internalRecipesFor.invoke(
                                        null, WorkshopRecipeRegistry.METAL_FORMER_ROLLING))
                        .size();

        // Flip dynamic toggle and invalidate cache: recipe disappears immediately.
        disableCoinRecipe.set(true);
        WorkshopRecipeRegistry.invalidateCache();
        assertFalse(
                WorkshopRecipeRegistry.recipesFor(WorkshopRecipeRegistry.METAL_FORMER_ROLLING)
                        .stream()
                        .anyMatch(r -> r.id().equals("mnera:coin_rolling")));
        int filteredInternalCount =
                ((List<?>)
                                internalRecipesFor.invoke(
                                        null, WorkshopRecipeRegistry.METAL_FORMER_ROLLING))
                        .size();
        assertEquals(baseInternalCount - 1, filteredInternalCount);

        // Flip back and invalidate cache: recipe returns immediately.
        disableCoinRecipe.set(false);
        WorkshopRecipeRegistry.invalidateCache();
        assertTrue(
                WorkshopRecipeRegistry.recipesFor(WorkshopRecipeRegistry.METAL_FORMER_ROLLING)
                        .stream()
                        .anyMatch(r -> r.id().equals("mnera:coin_rolling")));
        assertEquals(
                baseInternalCount,
                ((List<?>)
                                internalRecipesFor.invoke(
                                        null, WorkshopRecipeRegistry.METAL_FORMER_ROLLING))
                        .size());
    }

    @Test
    void externalEuItemAdapterIntegratesWithPortableGearEuItemsAndWrench() throws Exception {
        if (LoadingModList.get() == null) {
            LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        GameData.unfreezeData();

        Item plainTool = new Item(new Item.Properties().stacksTo(1));
        Item plainBattery = new Item(new Item.Properties().stacksTo(1));
        DirectEuTestItem directItem = new DirectEuTestItem(5_000, 1, 32, false);
        Registry.register(
                BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("mhera_test", "adapted_tool"),
                plainTool);
        Registry.register(
                BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("mhera_test", "adapted_battery"),
                plainBattery);
        Registry.register(
                BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("mhera_test", "direct_eu_tool"),
                directItem);
        var toolAdapter = new PureEuItem(20_000, 2, 128, false);
        var batteryAdapter = new PureEuItem(40_000, 2, 256, true);
        var shadowAdapter = new PureEuItem(99_999, 4, 2048, true);

        ItemStack toolStack = new ItemStack(plainTool);
        ItemStack batteryStack = new ItemStack(plainBattery);
        ItemStack directStack = new ItemStack(directItem);

        // Null/empty safety and unregistered ordinary item behavior.
        assertNull(EuItems.resolve(null));
        assertNull(EuItems.resolve(ItemStack.EMPTY));
        EuItems.unregisterAdapter(null);
        assertNull(EuItems.resolve(toolStack));
        assertFalse(EuItems.isElectric(toolStack));
        assertFalse(PortableGear.isElectric(toolStack));
        assertEquals(0.0, EuItems.stored(toolStack), 1e-6);
        assertEquals(0.0, EuItems.capacity(toolStack), 1e-6);
        assertEquals(0, EuItems.tier(toolStack));
        assertEquals(0.0, EuItems.charge(toolStack, 100.0, 2), 1e-6);
        assertFalse(EuItems.spend(toolStack, 10.0));

        try {
            EuItems.registerAdapter(plainTool, toolAdapter);
            EuItems.registerAdapter(plainBattery, batteryAdapter);
            EuItems.registerAdapter(directItem, shadowAdapter);

            // Direct EuItem implementation takes precedence over registered adapter.
            assertSame(directItem, EuItems.resolve(directStack));
            assertSame(toolAdapter, EuItems.resolve(toolStack));
            assertSame(batteryAdapter, EuItems.resolve(batteryStack));

            // Recognition, capacity, tier, and tier-gated charge acceptance.
            assertTrue(EuItems.isElectric(toolStack));
            assertTrue(PortableGear.isElectric(toolStack));
            assertEquals(20_000.0, EuItems.capacity(toolStack), 1e-6);
            assertEquals(20_000.0, PortableGear.capacity(toolStack), 1e-6);
            assertEquals(2, EuItems.tier(toolStack));
            assertEquals(2, PortableGear.tier(toolStack));
            assertFalse(EuItems.acceptsCharge(toolStack, 1));
            assertTrue(EuItems.acceptsCharge(toolStack, 2));
            assertFalse(EuItems.chargeComplete(toolStack, 2));

            // Charging via EuItems and PortableGear respects tier and transfer limit.
            assertEquals(0.0, EuItems.charge(toolStack, 500.0, 1), 1e-6);
            assertEquals(128.0, EuItems.charge(toolStack, 500.0, 2), 1e-6);
            assertEquals(128.0, EuItems.stored(toolStack), 1e-6);
            assertEquals(128.0, PortableGear.stored(toolStack), 1e-6);
            assertEquals(100.0, PortableGear.charge(toolStack, 100.0, 2), 1e-6);
            assertEquals(228.0, EuItems.stored(toolStack), 1e-6);

            // Restore energy + full-charge detection + EU spending.
            EuItems.restoreEnergy(toolStack, 20_000.0);
            assertTrue(EuItems.chargeComplete(toolStack, 2));
            assertTrue(EuItems.spend(toolStack, 250.0));
            assertEquals(19_750.0, EuItems.stored(toolStack), 1e-6);
            assertTrue(PortableGear.spend(toolStack, 250.0));
            assertEquals(19_500.0, PortableGear.stored(toolStack), 1e-6);
            assertFalse(EuItems.spend(toolStack, 50_000.0));
            assertEquals(19_500.0, EuItems.stored(toolStack), 1e-6);

            // Discharging adapted provider battery via EuItems and PortableGear.
            assertFalse(EuItems.canDischarge(toolStack, 4));
            assertFalse(EuItems.canDischarge(batteryStack, 1));
            assertTrue(EuItems.canDischarge(batteryStack, 2));
            assertFalse(EuItems.canSupplyCharge(batteryStack, 2));
            EuItems.restoreEnergy(batteryStack, 1_000.0);
            assertTrue(EuItems.canSupplyCharge(batteryStack, 2));
            assertEquals(256.0, EuItems.discharge(batteryStack, 500.0, 2), 1e-6);
            assertEquals(744.0, EuItems.stored(batteryStack), 1e-6);
            assertEquals(200.0, PortableGear.discharge(batteryStack, 200.0, 2), 1e-6);
            assertEquals(544.0, PortableGear.stored(batteryStack), 1e-6);

            // Direct battery-to-tool transfer deducts EU from adapted provider.
            EuItems.restoreEnergy(toolStack, 0.0);
            assertEquals(128.0, EuItems.transfer(batteryStack, toolStack), 1e-6);
            assertEquals(128.0, EuItems.stored(toolStack), 1e-6);
            assertEquals(416.0, EuItems.stored(batteryStack), 1e-6);

            // WrenchNative recognizes adapted electric tools and deducts EU.
            Method canPay =
                    WrenchNative.class.getDeclaredMethod("canPay", ItemStack.class, int.class);
            canPay.setAccessible(true);
            Method pay =
                    WrenchNative.class.getDeclaredMethod(
                            "pay",
                            ItemStack.class,
                            ServerPlayer.class,
                            InteractionHand.class,
                            int.class);
            pay.setAccessible(true);
            assertTrue((Boolean) canPay.invoke(null, toolStack, 100));
            pay.invoke(null, toolStack, null, InteractionHand.MAIN_HAND, 100);
            assertEquals(28.0, EuItems.stored(toolStack), 1e-6);
            assertFalse((Boolean) canPay.invoke(null, toolStack, 100));
        } finally {
            EuItems.unregisterAdapter(plainTool);
            EuItems.unregisterAdapter(plainBattery);
            EuItems.unregisterAdapter(directItem);
        }

        // Unregister cleanly restores non-electric behavior.
        assertNull(EuItems.resolve(toolStack));
        assertFalse(EuItems.isElectric(toolStack));
        assertFalse(PortableGear.isElectric(toolStack));
    }

    @Test
    void euItemAndArmorSuitPieceContractsAreNullSafeAndComplete() throws Exception {
        var customEu = new PureEuItem(100_000, 3, 512, true);
        assertEquals(100_000.0, customEu.getMaxEu(null), 1e-6);
        assertEquals(3, customEu.getEuTier(null));
        assertEquals(512.0, customEu.getTransferLimit(null), 1e-6);
        assertTrue(customEu.canProvideEu(null));
        assertTrue(customEu.acceptsEuCharge(null));
        assertFalse(customEu.isEuDisposable(null));

        assertNotNull(EuItems.class.getMethod("registerAdapter", Item.class, EuItem.class));
        assertNotNull(EuItems.class.getMethod("unregisterAdapter", Item.class));
        assertNotNull(EuItems.class.getMethod("resolve", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("isElectric", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("stored", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("capacity", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("tier", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("charge", ItemStack.class, double.class, int.class));
        assertNotNull(
                EuItems.class.getMethod("discharge", ItemStack.class, double.class, int.class));
        assertNotNull(EuItems.class.getMethod("spend", ItemStack.class, double.class));
        assertNotNull(EuItems.class.getMethod("transfer", ItemStack.class, ItemStack.class));
        assertNotNull(WorkshopRecipeRegistry.class.getMethod("invalidateCache"));

        var suitPiece =
                new ArmorEffects.SuitPiece() {
                    @Override
                    public ArmorEffects.SuitTier suitTier(ItemStack stack) {
                        return ArmorEffects.SuitTier.QUANTUM;
                    }

                    @Override
                    public EquipmentSlot suitSlot(ItemStack stack) {
                        return EquipmentSlot.CHEST;
                    }
                };
        assertEquals(ArmorEffects.SuitTier.QUANTUM, suitPiece.suitTier(null));
        assertEquals(EquipmentSlot.CHEST, suitPiece.suitSlot(null));
        assertEquals(ArmorEffects.SuitTier.NONE, ArmorEffects.suitTier(null));
        assertEquals(ArmorEffects.SuitTier.NONE, ArmorEffects.wornCompleteSuit(null));
    }

    @Test
    void powerPortDefaultsPanelGraphicsAudioLoopsAndAutomationHelpersMatchContract()
            throws Throwable {
        WorldPowerPort legacyPort =
                new WorldPowerPort() {
                    @Override
                    public Ports energyPorts() {
                        return new Ports(Set.of(), Set.of(), false);
                    }

                    @Override
                    public double offer() {
                        return 0;
                    }

                    @Override
                    public double draw(double requested) {
                        return 0;
                    }

                    @Override
                    public double receive(double offered) {
                        return 0;
                    }

                    @Override
                    public double packetLimit() {
                        return 32;
                    }

                    @Override
                    public boolean ranThisTick(ServerLevel world) {
                        return true;
                    }

                    @Override
                    public boolean isRemoved() {
                        return false;
                    }

                    @Override
                    public BlockPos getBlockPos() {
                        return BlockPos.ZERO;
                    }
                };
        assertFalse(legacyPort.conducts());
        assertEquals(0.0, legacyPort.lineLoss());
        assertFalse(legacyPort.exposedConductor());
        assertFalse(legacyPort.passiveNetworkNode());
        assertFalse(legacyPort.onOverload(null, 512.0));

        // Simulate Computera 2.2.2 InvocationHandler returning JVM zero values for unknown methods
        // and verify every 2.3.0 WorldPowerPort default method has zero-value polarity parity.
        InvocationHandler zeroValueProxy =
                (p, method, args) -> {
                    Class<?> rt = method.getReturnType();
                    if (rt == boolean.class) return false;
                    if (rt == double.class) return 0.0;
                    if (rt == int.class) return 0;
                    return null;
                };
        Method conducts = WorldPowerPort.class.getMethod("conducts");
        Method lineLoss = WorldPowerPort.class.getMethod("lineLoss");
        Method exposed = WorldPowerPort.class.getMethod("exposedConductor");
        Method passive = WorldPowerPort.class.getMethod("passiveNetworkNode");
        Method onOverload =
                WorldPowerPort.class.getMethod("onOverload", ServerLevel.class, double.class);
        assertEquals(legacyPort.conducts(), zeroValueProxy.invoke(null, conducts, null));
        assertEquals(legacyPort.lineLoss(), zeroValueProxy.invoke(null, lineLoss, null));
        assertEquals(legacyPort.exposedConductor(), zeroValueProxy.invoke(null, exposed, null));
        assertEquals(
                legacyPort.passiveNetworkNode(),
                zeroValueProxy.invoke(null, passive, null),
                "Zero-value dynamic proxy must remain subject to ranThisTick()");
        assertEquals(
                legacyPort.onOverload(null, 512.0),
                zeroValueProxy.invoke(null, onOverload, new Object[] {null, 512.0}),
                "Zero-value dynamic proxy must fall through to WorldEnergy.defaultOverload");

        // PanelGraphics resolves bare mhera paths and external ns:path.
        assertEquals(
                "mhera:textures/gui/macerator.png", PanelGraphics.texture("macerator").toString());
        assertEquals(
                "ecera:textures/gui/solar_panel.png",
                PanelGraphics.texture("ecera:solar_panel").toString());
        assertEquals(
                "avera:textures/gui/mana_engine.png",
                PanelGraphics.texture("avera:mana_engine.png").toString());

        // IndustrialSounds addon loops coexist with built-ins.
        assertEquals("machine.macerator.operate", IndustrialSounds.loopForBlock("mhera:macerator"));
        IndustrialSounds.registerLoop("ecera:molecular_transformer", "ecera:machine.molecular");
        assertEquals(
                "ecera:machine.molecular",
                IndustrialSounds.loopForBlock("ecera:molecular_transformer"));

        // Automation helpers + EraMachineSupport static helpers.
        assertEquals(32, MachineAutomation.tierVoltage(1));
        assertEquals(128, MachineAutomation.tierVoltage(2));
        assertEquals(512, MachineAutomation.tierVoltage(3));
        assertEquals(2048, MachineAutomation.tierVoltage(4));
        assertEquals(0, MachineAutomation.fluidTransferRate(0));
        assertEquals(100, MachineAutomation.fluidTransferRate(1));
        assertEquals(400, MachineAutomation.fluidTransferRate(2));
        assertEquals(1000, MachineAutomation.fluidTransferRate(3));
        assertEquals(0, WorldHeat.pull(null, BlockPos.ZERO, Direction.NORTH, 100));
        assertEquals(0, WorldHeat.pullFromNeighbors(null, BlockPos.ZERO, 100));

        var reading = EraMachineSupport.bufferedEu(500.0, 10_000.0);
        assertEquals(new EuBuffer.Reading(500.0, 10_000.0), reading);
        assertEquals(128.0, EraMachineSupport.packetLimit(2, List.of()), 1e-6);

        var support = new EraMachineSupport();
        assertFalse(support.ranThisTick(null, null));
    }

    @Test
    void ecosystem222AndNew230PublicApiBinaryContractsRemainIntact() throws Exception {
        // 2.2.2 binary contracts required by Transitera / Monetera / Computera
        assertNotNull(WorldEnergy.class.getMethod("connect", BlockEntity.class));
        assertNotNull(WorldEnergy.class.getMethod("disconnect", BlockEntity.class));
        assertNotNull(
                EnergyNetwork.class.getMethod("load", ServerLevel.class, WorldPowerPort.class));
        assertNotNull(
                EnergyNetwork.class.getMethod("unload", ServerLevel.class, WorldPowerPort.class));
        assertNotNull(
                CableBlock.class.getDeclaredMethod(
                        "updateConnection", BlockState.class, Direction.class, BlockState.class));
        assertNotNull(CableBlock.class.getDeclaredField("CONNECTIONS"));
        assertNotNull(
                PortableGear.class.getMethod("charge", ItemStack.class, double.class, int.class));
        assertNotNull(
                PortableGear.class.getMethod(
                        "discharge", ItemStack.class, double.class, int.class));
        assertNotNull(PortableGear.class.getMethod("stored", ItemStack.class));
        assertNotNull(PortableGear.class.getMethod("capacity", ItemStack.class));
        assertNotNull(PortableGear.class.getMethod("spend", ItemStack.class, double.class));
        assertNotNull(
                IndustrialSounds.class.getMethod(
                        "play", ServerLevel.class, BlockPos.class, String.class));
        assertNotNull(WrenchTarget.class);
        assertNotNull(IndustrialMachine.class);
        assertNotNull(MachineAutomation.class.getDeclaredMethod("settings", ItemStack.class));
        assertNotNull(MachineAutomation.class.getMethod("faces", ItemStack.class));
        assertNotNull(
                MachineAutomation.class.getMethod(
                        "matchesFilter", ItemStack.class, ItemStack.class));

        // 2.3.0 new public SPI & facade signatures
        assertNotNull(
                MachineAutomation.class.getMethod(
                        "pullItem",
                        ServerLevel.class,
                        BlockPos.class,
                        Direction.class,
                        int.class,
                        Predicate.class));
        assertNotNull(
                MachineAutomation.class.getMethod(
                        "transfer",
                        ServerLevel.class,
                        BlockPos.class,
                        Container.class,
                        int[].class,
                        int[].class,
                        List.class,
                        BiPredicate.class));
        assertNotNull(
                MachineAutomation.class.getMethod(
                        "transferFluids",
                        ServerLevel.class,
                        BlockPos.class,
                        List.class,
                        MachineAutomation.FluidTransferTarget.class));
        assertNotNull(
                MachineAutomation.class.getMethod(
                        "isRedstoneSuppressed", ServerLevel.class, BlockPos.class, List.class));
        assertNotNull(CellPlatform.class.getMethod("contents", ItemStack.class));
        assertNotNull(CellPlatform.class.getMethod("containsFluid", ItemStack.class));
        assertNotNull(
                CellPlatform.class.getMethod(
                        "withContents", ItemStack.class, String.class, int.class));
        assertNotNull(CellPlatform.class.getMethod("admits", ItemStack.class, String.class));
        assertNotNull(CellPlatform.class.getMethod("emptyRemainder", ItemStack.class));
        assertNotNull(CellPlatform.class.getMethod("retype", ItemStack.class, String.class));
        assertNotNull(
                CableConnectable.class.getMethod(
                        "connectsCable", BlockState.class, Direction.class));
        assertNotNull(
                WorldHeatSource.class.getMethod(
                        "pullHeat", ServerLevel.class, Direction.class, int.class));
        assertNotNull(
                WorldKineticSource.class.getMethod(
                        "drawKinetic", ServerLevel.class, Direction.class, int.class));
        assertNotNull(WindMeterTarget.class.getMethod("readWindMeter", ServerLevel.class));
        assertNotNull(FluidContentsProvider.class.getMethod("fluidContents"));
        assertNotNull(PowerOutputProvider.class.getMethod("displayedEuOutput", ServerLevel.class));
        assertNotNull(PaintableTarget.class);
        assertNotNull(EuItem.class);
    }

    private static final class PureEuItem implements EuItem {
        private final double capacity;
        private final int tier;
        private final double transferLimit;
        private final boolean canSupply;
        private double stored;

        PureEuItem(double capacity, int tier, double transferLimit, boolean canSupply) {
            this.capacity = capacity;
            this.tier = tier;
            this.transferLimit = transferLimit;
            this.canSupply = canSupply;
        }

        @Override
        public double getStoredEu(ItemStack stack) {
            return stored;
        }

        @Override
        public void setStoredEu(ItemStack stack, double eu) {
            this.stored = Math.max(0, Math.min(capacity, eu));
        }

        @Override
        public double getMaxEu(ItemStack stack) {
            return capacity;
        }

        @Override
        public int getEuTier(ItemStack stack) {
            return tier;
        }

        @Override
        public double getTransferLimit(ItemStack stack) {
            return transferLimit;
        }

        @Override
        public boolean canProvideEu(ItemStack stack) {
            return canSupply;
        }
    }

    private static final class DirectEuTestItem extends Item implements EuItem {
        private final PureEuItem delegate;

        DirectEuTestItem(double capacity, int tier, double transferLimit, boolean canSupply) {
            super(new Item.Properties().stacksTo(1));
            this.delegate = new PureEuItem(capacity, tier, transferLimit, canSupply);
        }

        @Override
        public double getStoredEu(ItemStack stack) {
            return delegate.getStoredEu(stack);
        }

        @Override
        public void setStoredEu(ItemStack stack, double eu) {
            delegate.setStoredEu(stack, eu);
        }

        @Override
        public double getMaxEu(ItemStack stack) {
            return delegate.getMaxEu(stack);
        }

        @Override
        public double getTransferLimit(ItemStack stack) {
            return delegate.getTransferLimit(stack);
        }

        @Override
        public int getEuTier(ItemStack stack) {
            return delegate.getEuTier(stack);
        }

        @Override
        public boolean canProvideEu(ItemStack stack) {
            return delegate.canProvideEu(stack);
        }
    }
}
