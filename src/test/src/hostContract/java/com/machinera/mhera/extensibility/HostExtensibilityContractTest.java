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
import com.machinera.mhera.wrench.WrenchTarget;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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
    void euItemAndArmorSuitPieceContractsAreNullSafeAndComplete() throws Exception {
        var customEu = new PureEuItem(100_000, 3, 512, true);
        assertEquals(100_000.0, customEu.getMaxEu(null), 1e-6);
        assertEquals(3, customEu.getEuTier(null));
        assertEquals(512.0, customEu.getTransferLimit(null), 1e-6);
        assertTrue(customEu.canProvideEu(null));
        assertTrue(customEu.acceptsEuCharge(null));
        assertFalse(customEu.isEuDisposable(null));

        assertNotNull(EuItems.class.getMethod("isElectric", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("stored", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("capacity", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("tier", ItemStack.class));
        assertNotNull(EuItems.class.getMethod("charge", ItemStack.class, double.class, int.class));
        assertNotNull(
                EuItems.class.getMethod("discharge", ItemStack.class, double.class, int.class));
        assertNotNull(EuItems.class.getMethod("spend", ItemStack.class, double.class));
        assertNotNull(EuItems.class.getMethod("transfer", ItemStack.class, ItemStack.class));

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
}
