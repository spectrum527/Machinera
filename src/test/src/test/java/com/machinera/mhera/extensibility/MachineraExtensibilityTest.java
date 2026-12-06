package com.machinera.mhera.extensibility;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.api.MachineraExtensionProvider;
import com.machinera.mhera.api.MachineraExtensions;
import com.machinera.mhera.compat.MheraRecipeViewerApi;
import com.machinera.mhera.content.FluidFuelRegistry;
import com.machinera.mhera.content.PortableSprayRegistry;
import com.machinera.mhera.content.ProcessingMachine;
import com.machinera.mhera.content.ProcessingUpgrades;
import com.machinera.mhera.content.RadiationRules;
import com.machinera.mhera.content.RecyclerRules;
import com.machinera.mhera.content.ThermalProcessRegistry;
import com.machinera.mhera.content.UpgradeIds;
import com.machinera.mhera.content.UpgradeRegistry;
import com.machinera.mhera.content.UuValues;
import com.machinera.mhera.logistics.CellFamily;
import com.machinera.mhera.power.RotorRegistry;
import com.machinera.mhera.power.RotorSpec;
import com.machinera.mhera.reactor.ElectricReactor;
import com.machinera.mhera.reactor.ReactorComponent;
import com.machinera.mhera.reactor.ReactorComponentRegistry;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pure-Java contract tests for Machinera 2.3.0 extensibility registries, dual-addon coexistence,
 * reactor SPI, upgrade SPI, and ServiceLoader discovery.
 */
class MachineraExtensibilityTest {
    @AfterEach
    void cleanupAddonRegistries() {
        ProcessingMachine.clearAddonRegistrationsForTest();
        CellFamily.clearAddonRegistrationsForTest();
        ReactorComponentRegistry.clearAddonsForTest();
        RadiationRules.clearAddonsForTest();
        FluidFuelRegistry.clearAddonsForTest();
        PortableSprayRegistry.clearAddonsForTest();
        ThermalProcessRegistry.clearAddonsForTest();
        UuValues.clearAddonsForTest();
        RecyclerRules.clearAddonBlacklistForTest();
        MheraRecipeViewerApi.clearForTest();
        RotorRegistry.clearAddonsForTest();
        UpgradeRegistry.clearAddonsForTest();
        MachineraExtensions.resetForTest();
    }

    @Test
    void processingMachineSupportsCustomTierDualAddonCoexistenceDynamicReplaceAndFilter() {
        var customMachine = new ProcessingMachine(100, 16, 4_000, 3);
        assertEquals(3, customMachine.stats().tier());
        assertEquals(100, customMachine.stats().duration());
        assertEquals(16, customMachine.stats().energyPerTick());

        // Static addon recipes from two independent addons coexist.
        ProcessingMachine.registerAddon(
                "macerator",
                new ProcessingMachine.Recipe("avera:mana_crystal", 1, "avera:mana_dust", 2));
        ProcessingMachine.registerAddon(
                "macerator",
                new ProcessingMachine.Recipe("ecera:iridium_chunk", 1, "ecera:iridium_powder", 2));

        var averaStatic = ProcessingMachine.recipe("macerator", "avera:mana_crystal");
        var eceraStatic = ProcessingMachine.recipe("macerator", "ecera:iridium_chunk");
        assertNotNull(averaStatic);
        assertEquals("avera:mana_dust", averaStatic.output());
        assertNotNull(eceraStatic);
        assertEquals("ecera:iridium_powder", eceraStatic.output());

        // Owner-scoped dynamic recipes replace only that owner's slice.
        ProcessingMachine.replaceDynamicRecipes(
                "avera",
                "macerator",
                List.of(
                        new ProcessingMachine.Recipe(
                                "avera:boss_drop_a", 1, "avera:essence_a", 3)));
        ProcessingMachine.replaceDynamicRecipes(
                "ecera",
                "macerator",
                List.of(
                        new ProcessingMachine.Recipe(
                                "ecera:solar_scrap", 2, "ecera:silicon_dust", 1)));

        assertNotNull(ProcessingMachine.recipe("macerator", "avera:boss_drop_a"));
        assertNotNull(ProcessingMachine.recipe("macerator", "ecera:solar_scrap"));

        ProcessingMachine.replaceDynamicRecipes(
                "avera",
                "macerator",
                List.of(
                        new ProcessingMachine.Recipe(
                                "avera:boss_drop_b", 1, "avera:essence_b", 4)));
        assertNull(ProcessingMachine.recipe("macerator", "avera:boss_drop_a"));
        assertNotNull(ProcessingMachine.recipe("macerator", "avera:boss_drop_b"));
        assertNotNull(
                ProcessingMachine.recipe("macerator", "ecera:solar_scrap"),
                "Replacing avera dynamic recipes must not disturb ecera recipes");

        // Global recipe filter applies identically to find() and allRecipes().
        ProcessingMachine.registerRecipeFilter(
                (machine, recipe) -> !recipe.input().equals("avera:boss_drop_b"));
        assertNull(ProcessingMachine.recipe("macerator", "avera:boss_drop_b"));
        assertFalse(
                ProcessingMachine.allRecipes("macerator").stream()
                        .anyMatch(r -> r.input().equals("avera:boss_drop_b")));
        assertTrue(
                ProcessingMachine.allRecipes("macerator").stream()
                        .anyMatch(r -> r.input().equals("ecera:solar_scrap")));
    }

    @Test
    void processingMachineDynamicFilterToggleSwitchesImmediately() {
        ProcessingMachine.registerAddon(
                "macerator",
                new ProcessingMachine.Recipe("mnera:test_coin_blank", 1, "mnera:coin_dust", 1));
        var suppressed = new AtomicBoolean(false);
        ProcessingMachine.registerRecipeFilter(
                (machine, recipe) ->
                        !(suppressed.get()
                                && "macerator".equals(machine)
                                && "mnera:test_coin_blank".equals(recipe.input())));

        assertNotNull(ProcessingMachine.recipe("macerator", "mnera:test_coin_blank"));
        suppressed.set(true);
        assertNull(ProcessingMachine.recipe("macerator", "mnera:test_coin_blank"));
        assertFalse(
                ProcessingMachine.allRecipes("macerator").stream()
                        .anyMatch(r -> r.input().equals("mnera:test_coin_blank")));
        suppressed.set(false);
        assertNotNull(ProcessingMachine.recipe("macerator", "mnera:test_coin_blank"));
    }

    @Test
    void cellFamilySupportsDualAddonNamedCellsWithoutHijackingBuiltins() {
        var builtinUniversalBefore = Map.copyOf(CellFamily.UNIVERSAL.namedLiquids());
        var builtinBasicBefore = Map.copyOf(CellFamily.BASIC.namedLiquids());

        CellFamily.registerNamedCell(
                CellFamily.UNIVERSAL, "avera:inorganic_mana_cell", "avera:inorganic_mana");
        CellFamily.registerNamedCell(
                CellFamily.UNIVERSAL, "avera:organic_mana_cell", "avera:organic_mana");
        CellFamily.registerNamedCell(
                CellFamily.BASIC, "ecera:quantum_coolant_cell", "ecera:quantum_coolant");

        assertEquals(
                builtinUniversalBefore,
                CellFamily.UNIVERSAL.namedLiquids(),
                "Built-in UNIVERSAL namedLiquids() must never include external addon IDs");
        assertEquals(
                builtinBasicBefore,
                CellFamily.BASIC.namedLiquids(),
                "Built-in BASIC namedLiquids() must never include external addon IDs");

        assertEquals(CellFamily.UNIVERSAL, CellFamily.of("avera:inorganic_mana_cell"));
        assertEquals(CellFamily.BASIC, CellFamily.of("ecera:quantum_coolant_cell"));
        assertEquals(
                "avera:inorganic_mana", CellFamily.fluidForNamedCell("avera:inorganic_mana_cell"));
        assertEquals(
                "avera:inorganic_mana_cell",
                CellFamily.namedCellIdForFluid(CellFamily.UNIVERSAL, "avera:inorganic_mana"));
        assertEquals(
                "ecera:quantum_coolant_cell",
                CellFamily.namedCellIdForFluid(CellFamily.BASIC, "ecera:quantum_coolant"));

        assertTrue(CellFamily.allNamedCellIds().contains("avera:inorganic_mana_cell"));
        assertTrue(CellFamily.allNamedCellIds().contains("ecera:quantum_coolant_cell"));

        // Full fluid transitions resolve directly to the registered named cell ID.
        assertEquals(
                "avera:inorganic_mana_cell",
                CellFamily.UNIVERSAL.resultingPath("avera:inorganic_mana", 1000));
        assertEquals("fluid_cell", CellFamily.UNIVERSAL.resultingPath("avera:inorganic_mana", 500));
        assertEquals("fluid_cell", CellFamily.UNIVERSAL.resultingPath("", 0));
        assertEquals(
                "ecera:quantum_coolant_cell",
                CellFamily.BASIC.resultingPath("ecera:quantum_coolant", 1000));
        assertEquals("empty_cell", CellFamily.BASIC.resultingPath("", 0));

        // Built-in water/lava cells remain untouched.
        assertEquals("water_cell", CellFamily.UNIVERSAL.resultingPath("minecraft:water", 1000));
        assertTrue(CellFamily.isEmptyShell("mhera:fluid_cell"));
        assertTrue(CellFamily.isEmptyShell("mhera:empty_cell"));
        assertFalse(CellFamily.isEmptyShell("avera:inorganic_mana_cell"));
        assertFalse(CellFamily.isEmptyShell("mhera:water_cell"));
    }

    @Test
    void reactorComponentSpiDrivesCustomFuelRodCoolantAndRadiation() {
        ReactorComponentRegistry.register(
                "ecera:thorium_rod",
                ReactorComponent.fuelRod(1, 500, 5.0, 2.0, 0.0, "ecera:depleted_thorium_rod"));
        ReactorComponentRegistry.register(
                "ecera:quantum_coolant_cell", ReactorComponent.coolantCell(90_000));
        ReactorComponentRegistry.register(
                "ecera:iridium_reflector", ReactorComponent.reflector(120_000));
        RadiationRules.registerExposure("ecera:thorium_rod", 300, 1);

        assertTrue(ReactorComponentRegistry.isRegistered("ecera:thorium_rod"));
        assertTrue(ReactorComponentRegistry.isDepletedOutput("ecera:depleted_thorium_rod"));
        assertEquals(500, ReactorComponentRegistry.get("ecera:thorium_rod").maxDurability());
        assertEquals(1, ReactorComponentRegistry.get("ecera:thorium_rod").fuelCells());

        var rad = RadiationRules.exposure("ecera:thorium_rod");
        assertNotNull(rad);
        assertEquals(300, rad.duration());
        assertEquals(1, rad.amplifier());

        // Run live ElectricReactor cycles with custom fuel rod + reflector + coolant cell.
        var reactor = new ElectricReactor();
        var grid = new SimpleGrid();
        grid.parts[0] = "ecera:thorium_rod";
        grid.parts[1] = "ecera:quantum_coolant_cell";
        grid.parts[9] = "ecera:iridium_reflector";

        reactor.cycle(grid, 0, true, 1.0);
        assertTrue(reactor.output() > 0, "Custom fuel rod must generate EU/t");
        assertEquals(1, grid.wear(0), "Custom fuel rod must wear 1 per cycle");
        assertTrue(grid.wear(1) > 0, "Adjacent custom coolant cell must absorb rod heat");
        assertEquals(1, grid.wear(9), "Adjacent custom reflector must wear on reflected pulse");
        assertEquals(0, reactor.heat(), "All rod heat should be absorbed by coolant cell");

        // Deplete custom rod on its final cycle.
        grid.wears[0] = 499;
        reactor.cycle(grid, 0, true, 1.0);
        assertEquals("ecera:depleted_thorium_rod", grid.part(0));
        assertEquals(0, grid.wear(0));
    }

    @Test
    void fluidFuelsThermalProcessesUuValuesRecyclerViewerAndRotorsSupportAddons() {
        // Built-in fluid fuels remain registered.
        assertNotNull(FluidFuelRegistry.findSemifluid("mhera:biogas", tag -> false));
        assertNotNull(FluidFuelRegistry.findFluidHeat("minecraft:lava", tag -> false));

        // Addon fluid fuels (exact and tag).
        FluidFuelRegistry.registerSemifluidFuel("avera:unstable_mana", 16, 10);
        FluidFuelRegistry.registerFluidHeatFuel("#c:fuels/bio_oil", 24, 1);
        var unstable = FluidFuelRegistry.findSemifluid("avera:unstable_mana", tag -> false);
        assertNotNull(unstable);
        assertEquals(160, unstable.euPerTick());
        var bioOil = FluidFuelRegistry.findFluidHeat("ecera:bio_oil", "c:fuels/bio_oil"::equals);
        assertNotNull(bioOil);
        assertEquals(24, bioOil.huPerTick());

        // Thermal processes & amplifiers.
        ThermalProcessRegistry.registerFermenter(
                new ThermalProcessRegistry.FermenterRecipe(
                        "avera:organic_mana_ferment",
                        "avera:organic_mana",
                        20,
                        "mhera:biogas",
                        60,
                        2_000,
                        "",
                        0,
                        0));
        ThermalProcessRegistry.registerCokeKiln(
                new ThermalProcessRegistry.CokeKilnRecipe(
                        "ecera:peat_coking",
                        "ecera:peat_brick",
                        "ecera:peat_coke",
                        1,
                        "mhera:creosote",
                        250,
                        600));
        ThermalProcessRegistry.registerElectrolyzer(
                new ThermalProcessRegistry.ElectrolyzerRecipe(
                        "avera:mana_electrolysis",
                        "avera:inorganic_mana",
                        50,
                        "mhera:hydrogen",
                        30,
                        "mhera:oxygen",
                        15,
                        2,
                        32));
        ThermalProcessRegistry.registerClassicElectrolyzer(
                new ThermalProcessRegistry.ClassicElectrolyzerRecipe(
                        "avera:discharge_mana_cell",
                        true,
                        "avera:mana_cell",
                        "avera:charged_mana_cell",
                        4_000,
                        16));
        ThermalProcessRegistry.registerAmplifier("avera:mana_catalyst", 25_000);
        assertEquals(25_000, ThermalProcessRegistry.amplifierValue("avera:mana_catalyst"));
        assertNotNull(ThermalProcessRegistry.findFermenter("avera:organic_mana", tag -> false));
        assertNotNull(ThermalProcessRegistry.findCokeKiln("ecera:peat_brick", tag -> false));
        assertNotNull(
                ThermalProcessRegistry.findElectrolyzer("avera:inorganic_mana", tag -> false));
        assertNotNull(ThermalProcessRegistry.findClassicElectrolyzer(true, "avera:mana_cell"));

        // UU values + Recycler blacklist + Recipe viewer catalysts.
        UuValues.registerScanCost("avera:astral_ingot", 24_000);
        UuValues.registerTagScanCost("c:gems/mana_crystal", 18_000);
        UuValues.registerAssemblyRecipe("avera:astral_ingot", 4, "avera:astral_ingot", 2);
        assertEquals(24_000, UuValues.scanCostMicroliters("avera:astral_ingot", tag -> false));
        assertEquals(
                18_000,
                UuValues.scanCostMicroliters("avera:blue_mana", "c:gems/mana_crystal"::equals));
        var assembly = UuValues.assemblyRecipe("avera:astral_ingot", tag -> false);
        assertNotNull(assembly);
        assertEquals(4, assembly.uuCost());

        RecyclerRules.registerBlacklist("avera:relic_core");
        assertTrue(
                RecyclerRules.isExcluded("avera:relic_core", tag -> false, List.of(), List.of()));

        MheraRecipeViewerApi.registerCatalyst("macerator", "ecera:rotary_macerator");
        assertTrue(
                MheraRecipeViewerApi.catalystsFor("macerator").contains("ecera:rotary_macerator"));

        // Rotor registry preserves built-ins 1..5 and assigns addon IDs >= 6.
        assertEquals(1, RotorRegistry.networkId("mhera:wooden_rotor"));
        assertEquals(5, RotorRegistry.networkId("mhera:carbon_rotor"));
        int iridiumId =
                RotorRegistry.register(
                        new RotorSpec(
                                "ecera:iridium_rotor",
                                200,
                                13,
                                10,
                                12,
                                1_209_600,
                                150,
                                true,
                                "ecera:textures/item/iridium_rotor_model.png"));
        assertTrue(iridiumId >= 6);
        var spec = RotorRegistry.byNetworkId(iridiumId);
        assertNotNull(spec);
        assertEquals("ecera", spec.textureNamespace());
        assertEquals("textures/item/iridium_rotor_model.png", spec.texturePath());
        assertEquals("item/iridium_rotor_model", spec.spritePath());
        assertTrue(RotorRegistry.isWaterAllowed("ecera:iridium_rotor"));
    }

    @Test
    void upgradeIdsRegistryAndProcessingUpgradesInjectCustomModifiers() {
        assertEquals("mhera:overclocker_upgrade", UpgradeIds.OVERCLOCKER);
        assertEquals("mhera:redstone_inverter_upgrade", UpgradeIds.REDSTONE_INVERTER);
        assertTrue(UpgradeIds.STANDARD_IDS.size() >= 10);

        UpgradeRegistry.register(
                new UpgradeRegistry.UpgradeSpec(
                        "ecera:quantum_overclocker",
                        true,
                        2,
                        1,
                        1,
                        (current, count, baseDuration, baseEnergy, reserve, baseTier) ->
                                new ProcessingUpgrades.Stats(
                                        Math.max(1, current.duration() / (1 + count)),
                                        current.energyPerTick(),
                                        current.capacity() + 50_000 * count,
                                        current.operations(),
                                        current.tier())));

        assertTrue(ProcessingUpgrades.accepts("ecera:quantum_overclocker"));
        var upgrades =
                ProcessingUpgrades.count(id -> "ecera:quantum_overclocker".equals(id) ? 1 : 0);
        assertEquals(2, upgrades.overclockers());
        assertEquals(1, upgrades.transformers());
        assertEquals(1, upgrades.storage());

        var baseStats = upgrades.stats(200, 4, 1_000, 1);
        var modifiedStats =
                upgrades.stats(
                        200, 4, 1_000, 1, id -> "ecera:quantum_overclocker".equals(id) ? 1 : 0);
        assertEquals(Math.max(1, baseStats.duration() / 2), modifiedStats.duration());
        assertEquals(baseStats.capacity() + 50_000, modifiedStats.capacity());
    }

    public static final class SampleExtensionProvider implements MachineraExtensionProvider {
        static final AtomicInteger INVOCATIONS = new AtomicInteger();

        @Override
        public String id() {
            return "sample_addon";
        }

        @Override
        public void register() {
            INVOCATIONS.incrementAndGet();
            RadiationRules.registerExposure("sample:glow_rod", 100, 0);
        }
    }

    @Test
    void serviceLoaderDiscoversMachineraExtensionProvider(@TempDir Path tempDir)
            throws IOException {
        SampleExtensionProvider.INVOCATIONS.set(0);
        Path serviceFile =
                tempDir.resolve(
                        "META-INF/services/com.machinera.mhera.api.MachineraExtensionProvider");
        Files.createDirectories(serviceFile.getParent());
        Files.writeString(
                serviceFile,
                SampleExtensionProvider.class.getName() + "\n",
                StandardCharsets.UTF_8);

        try (var loader =
                new URLClassLoader(
                        new URL[] {tempDir.toUri().toURL()},
                        MachineraExtensionProvider.class.getClassLoader())) {
            List<Throwable> errors = new ArrayList<>();
            List<String> loaded =
                    MachineraExtensions.loadFrom(loader, (id, err) -> errors.add(err));
            assertTrue(errors.isEmpty(), "Unexpected SPI errors: " + errors);
            assertEquals(List.of("sample_addon"), loaded);
            assertEquals(1, SampleExtensionProvider.INVOCATIONS.get());
            assertNotNull(RadiationRules.exposure("sample:glow_rod"));
        }
    }

    private static final class SimpleGrid implements ElectricReactor.Grid {
        final String[] parts = new String[ElectricReactor.SLOTS];
        final int[] wears = new int[ElectricReactor.SLOTS];

        SimpleGrid() {
            Arrays.fill(parts, "");
        }

        @Override
        public String part(int slot) {
            return parts[slot];
        }

        @Override
        public int wear(int slot) {
            return wears[slot];
        }

        @Override
        public void wear(int slot, int value) {
            wears[slot] = value;
        }

        @Override
        public void replace(int slot, String result) {
            parts[slot] = result;
            wears[slot] = 0;
        }
    }
}
