package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;

/**
 * Unit and packaged-JAR contract tests for Q = I^2 * R * t Electric Heater and heat-source GUIs.
 */
class ElectricHeaterPhysicsTest {
    @Test
    void jouleHeatingTableMatchesFormulaAcrossAllCoilsAndCurrentGears() {
        int[] expectedCurrents = {2, 3, 4, 1};
        for (int mode = 0; mode < ElectricHeaterPhysics.MODE_COUNT; mode++) {
            assertEquals(expectedCurrents[mode], ElectricHeaterPhysics.currentAmps(mode));
        }
        assertEquals(1, ElectricHeaterPhysics.currentAmps(-1));
        assertEquals(2, ElectricHeaterPhysics.currentAmps(4));
        assertEquals(3, ElectricHeaterPhysics.currentAmps(5));

        double prevEfficiency = 0.0;
        for (int coils = 0; coils <= ElectricHeaterPhysics.MAX_COILS; coils++) {
            int r = ElectricHeaterPhysics.resistanceOhms(coils);
            assertEquals(coils * 2, r);
            if (coils == 0) {
                assertEquals(0, ElectricHeaterPhysics.totalResistanceOhms(0));
                assertEquals(0.0, ElectricHeaterPhysics.efficiency(0), 1e-12);
                for (int mode = 0; mode < ElectricHeaterPhysics.MODE_COUNT; mode++) {
                    assertEquals(0, ElectricHeaterPhysics.ratedHeatPerTick(0, mode));
                    assertEquals(0.0, ElectricHeaterPhysics.ratedEuPerTick(0, mode), 1e-12);
                }
                continue;
            }
            assertEquals(r + 1, ElectricHeaterPhysics.totalResistanceOhms(coils));
            double eff = ElectricHeaterPhysics.efficiency(coils);
            assertEquals((double) r / (r + 1), eff, 1e-12);
            assertTrue(eff > prevEfficiency && eff < 1.0);
            prevEfficiency = eff;

            for (int mode = 0; mode < ElectricHeaterPhysics.MODE_COUNT; mode++) {
                int current = ElectricHeaterPhysics.currentAmps(mode);
                int ratedHeat = ElectricHeaterPhysics.ratedHeatPerTick(coils, mode);
                double ratedEu = ElectricHeaterPhysics.ratedEuPerTick(coils, mode);
                assertEquals(current * current * r, ratedHeat);
                assertEquals((current * current * (r + 1)) * 2.0, ratedEu, 1e-12);
                assertEquals(ratedEu, ElectricHeaterPhysics.euCost(coils, ratedHeat), 1e-12);
                // The water-cooled Stirling cycle recovers at most 2 FE per HU.
                assertTrue(ratedHeat / ratedEu < 0.5);
            }
        }
        assertEquals(80, ElectricHeaterPhysics.ratedHeatPerTick(10, 0));
        assertEquals(180, ElectricHeaterPhysics.ratedHeatPerTick(10, 1));
        assertEquals(320, ElectricHeaterPhysics.ratedHeatPerTick(10, 2));
        assertEquals(20, ElectricHeaterPhysics.ratedHeatPerTick(10, 3));
        assertEquals(168.0, ElectricHeaterPhysics.ratedEuPerTick(10, 0), 1e-12);
        assertEquals(378.0, ElectricHeaterPhysics.ratedEuPerTick(10, 1), 1e-12);
        assertEquals(672.0, ElectricHeaterPhysics.ratedEuPerTick(10, 2), 1e-12);
        assertEquals(42.0, ElectricHeaterPhysics.ratedEuPerTick(10, 3), 1e-12);
    }

    @Test
    void edgeCasesGuardZeroNegativeNanOverflowAndExactRationalAffordability() {
        assertEquals(0, ElectricHeaterPhysics.calculateTransfer(0, 0, 10_000, 0, 100).heatUnits());
        assertEquals(0, ElectricHeaterPhysics.calculateTransfer(-3, 0, 10_000, 0, 100).heatUnits());
        assertEquals(0, ElectricHeaterPhysics.calculateTransfer(10, 0, 0.0, 0, 100).heatUnits());
        assertEquals(0, ElectricHeaterPhysics.calculateTransfer(10, 0, -50.0, 0, 100).heatUnits());
        assertEquals(
                0.0, ElectricHeaterPhysics.calculateTransfer(10, 0, -50.0, 0, 100).remainingEu());
        assertEquals(
                0, ElectricHeaterPhysics.calculateTransfer(10, 0, Double.NaN, 0, 100).heatUnits());
        assertEquals(
                0,
                ElectricHeaterPhysics.calculateTransfer(10, 0, Double.POSITIVE_INFINITY, 0, 100)
                        .heatUnits());
        assertEquals(0, ElectricHeaterPhysics.calculateTransfer(10, 0, 10_000, 0, 0).heatUnits());
        assertEquals(0, ElectricHeaterPhysics.calculateTransfer(10, 0, 10_000, 0, -10).heatUnits());

        // Extreme finite EU must not overflow availableEu * 2 * R.
        var maxEu = ElectricHeaterPhysics.calculateTransfer(10, 2, Double.MAX_VALUE, 0, 1_000);
        assertEquals(320, maxEu.heatUnits());
        assertEquals(672.0, maxEu.euSpent(), 1e-9);
        assertTrue(Double.isFinite(maxEu.remainingEu()) && maxEu.remainingEu() >= 0.0);

        // Coils > MAX_COILS clamp to 10.
        assertEquals(
                80, ElectricHeaterPhysics.calculateTransfer(25, 0, 10_000, 0, 500).heatUnits());

        // Exact rational boundary: at 10 coils (R=20, r=1), 1 HU costs exactly 21/10 = 2.1 EU.
        var exactOne = ElectricHeaterPhysics.calculateTransfer(10, 0, 2.1, 0, 100);
        assertEquals(1, exactOne.heatUnits());
        assertEquals(2.1, exactOne.euSpent(), 1e-12);
        assertEquals(0.0, exactOne.remainingEu(), 1e-12);

        var justBelowOne = ElectricHeaterPhysics.calculateTransfer(10, 0, 2.099999999, 0, 100);
        assertEquals(0, justBelowOne.heatUnits());
        assertEquals(0.0, justBelowOne.euSpent(), 1e-12);
        assertEquals(2.099999999, justBelowOne.remainingEu(), 1e-12);

        var exactSixty = ElectricHeaterPhysics.calculateTransfer(10, 0, 126.0, 0, 100);
        assertEquals(60, exactSixty.heatUnits());
        assertEquals(126.0, exactSixty.euSpent(), 1e-12);
        assertEquals(0.0, exactSixty.remainingEu(), 1e-12);
    }

    @Test
    void partialDemandAndMultiPullRespectDutyCycleAndTickCap() {
        // Duty-cycle partial pull: 1 HU on 4 A overdrive (320 HU/t rated) spends only 2.1 EU.
        var partial = ElectricHeaterPhysics.calculateTransfer(10, 2, 1_000.0, 0, 1);
        assertEquals(1, partial.heatUnits());
        assertEquals(2.1, partial.euSpent(), 1e-12);
        assertEquals(997.9, partial.remainingEu(), 1e-12);

        // Multiple pulls within the same tick share the single-tick I^2*R cap (80 HU/t at mode 0).
        var first = ElectricHeaterPhysics.calculateTransfer(10, 0, 1_000.0, 0, 30);
        assertEquals(30, first.heatUnits());
        var second = ElectricHeaterPhysics.calculateTransfer(10, 0, first.remainingEu(), 30, 60);
        assertEquals(50, second.heatUnits());
        var third = ElectricHeaterPhysics.calculateTransfer(10, 0, second.remainingEu(), 80, 10);
        assertEquals(0, third.heatUnits());
        assertEquals(second.remainingEu(), third.remainingEu(), 1e-12);

        // Negative alreadyDelivered never grants extra capacity above rated output.
        var negDelivered = ElectricHeaterPhysics.calculateTransfer(10, 0, 1_000.0, -50, 500);
        assertEquals(80, negDelivered.heatUnits());
    }

    @Test
    void batboxSteelLineConservesEnergyAndReachesWarmupWithinBudget() {
        // Simulates a 128,000 FE from a BatBox (128 FE/t for 1,000 ticks) feeding a default (2 A,
        // 10-coil)
        // Electric Heater connected to a Blast Furnace requiring 50,000 HU warmup + 6,000 cushion.
        double buffer = 0.0;
        long totalHeat = 0;
        int warmupTick = -1;
        for (int tick = 1; tick <= 1_000; tick++) {
            buffer += 128.0;
            var result = ElectricHeaterPhysics.calculateTransfer(10, 0, buffer, 0, 100_000);
            assertTrue(result.remainingEu() >= 0.0);
            buffer = result.remainingEu();
            totalHeat += result.heatUnits();
            if (warmupTick < 0 && totalHeat >= 50_000) {
                warmupTick = tick;
            }
        }
        assertEquals(60_952L, totalHeat);
        assertTrue(buffer >= 0.0 && buffer < 2.1);
        assertTrue(warmupTick > 0 && warmupTick <= 900, "Warmup tick was " + warmupTick);
        assertTrue(totalHeat >= 56_000L, "Must exceed 50k warmup + 6k steel smelt cushion");
    }

    @Test
    void prepaidHeatIsExactAcrossSplitsAndCoilChanges() {
        for (int n = 1; n <= 10; n++) {
            int credit = 0;
            long spent = 0;
            for (int i = 0; i < 1000; i++) {
                var part =
                        ElectricHeaterPhysics.supply(
                                n, 2, 100, 0, StirlingPhysics.KINETIC_HU, credit);
                assertEquals(6, part.heatUnits());
                credit = part.credit();
                spent += part.feSpent();
                assertTrue(credit >= 0 && credit < 2520);
            }
            assertEquals(6000L * (5040 + 2520 / n), spent * 2520 - credit);
            long recovered = 1000L * StirlingPhysics.KINETIC_KU;
            assertTrue(recovered < spent);
            if (n == 10) assertEquals(-760, recovered - spent - 160);
        }
        assertEquals(0, ElectricHeaterPhysics.supply(0, 0, 999, 0, 1, 0).heatUnits());
        assertEquals(0, ElectricHeaterPhysics.supply(10, 2, 2, 0, 1, 0).heatUnits());
        assertEquals(672, ElectricHeaterPhysics.supply(10, 2, Long.MAX_VALUE, 0, 321, 0).feSpent());
    }

    @Test
    void packagedJarsShipHeatSourceLayoutsBilingualKeysAndSymmetricWiki() throws IOException {
        var targets = List.of(requiredProperty("mhera.targets").split(",", -1));
        var requiredLangKeys =
                List.of(
                        "gui.mhera.workshop.electric_heat_generator.0",
                        "gui.mhera.workshop.electric_heat_generator.1",
                        "gui.mhera.workshop.electric_heat_generator.2",
                        "gui.mhera.workshop.electric_heat_generator.3",
                        "gui.mhera.workshop.heat_output",
                        "gui.mhera.workshop.heat_output_detail",
                        "gui.mhera.workshop.heat_buffer",
                        "gui.mhera.workshop.heater_current_short",
                        "gui.mhera.workshop.heater_resistance_short",
                        "gui.mhera.workshop.heater_current_hint",
                        "gui.mhera.workshop.heater_joule",
                        "gui.mhera.workshop.heater_efficiency",
                        "gui.mhera.workshop.heater_no_coils",
                        "gui.mhera.workshop.stirling_pending",
                        "top.mhera.heat_output");
        for (String target : targets) {
            Path jarPath = Path.of(requiredProperty("mhera.target." + target + ".jar"));
            try (var jar = new JarFile(jarPath.toFile())) {
                assertNotNull(
                        jar.getJarEntry("com/machinera/mhera/content/ElectricHeaterPhysics.class"),
                        target + ": missing ElectricHeaterPhysics.class");
                String layouts = readEntry(jar, "assets/mhera/gui/workshop-layouts.json");
                assertTrue(layouts.contains("\"text\": \"heat_output\""), target);
                assertTrue(layouts.contains("\"text\": \"heater_resistance\""), target);
                assertTrue(layouts.contains("\"icon\": \"heater_current\""), target);

                for (String lang : Set.of("en_us", "zh_cn")) {
                    String text = readEntry(jar, "assets/mhera/lang/" + lang + ".json");
                    for (String key : requiredLangKeys) {
                        assertTrue(
                                text.contains("\"" + key + "\""),
                                target + " " + lang + " missing " + key);
                    }
                    String wiki =
                            readEntry(
                                    jar,
                                    "assets/mhera/era_wiki/entries/"
                                            + lang
                                            + "/electric_heat_generator.json");
                    assertTrue(wiki.contains("Q = I²Rt"), target + " " + lang + " wiki");
                    assertTrue(wiki.contains("320 HU/t"), target + " " + lang + " wiki");
                    String entries = "assets/mhera/era_wiki/entries/" + lang + "/";
                    String ordinary = readEntry(jar, entries + "stirling_generator.json");
                    assertTrue(
                            ordinary.contains("10 HU")
                                    && ordinary.contains("17 FE")
                                    && ordinary.contains("170 FE/t"),
                            target + " " + lang);
                    String kinetic = readEntry(jar, entries + "stirling_kinetic_generator.json");
                    assertTrue(
                            kinetic.contains("6 HU")
                                    && kinetic.contains("12 KU")
                                    && kinetic.contains("760 FE"),
                            target + " " + lang);
                    assertTrue(
                            readEntry(jar, entries + "hot_water.json").contains("12 KU"),
                            target + " " + lang);
                    assertTrue(wiki.contains("\"id\": \"overview\""), target + " " + lang);
                    assertTrue(wiki.contains("\"id\": \"crafting_and_use\""), target + " " + lang);
                }
            }
        }
    }

    private static String readEntry(JarFile jar, String path) throws IOException {
        var entry = jar.getJarEntry(path);
        assertNotNull(entry, "Missing JAR entry " + path);
        try (var stream = jar.getInputStream(entry)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String requiredProperty(String key) {
        String value = System.getProperty(key);
        assertNotNull(value, "Missing system property " + key);
        assertFalse(value.isBlank(), "Blank system property " + key);
        return value;
    }
}
