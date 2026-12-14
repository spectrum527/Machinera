package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.energy.graph.EnergyGraph;
import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import com.machinera.mhera.energy.graph.EnergyGraph.Position;
import com.machinera.mhera.machine.FuelGenerator;
import com.machinera.mhera.platform.CapabilityFacade.Face;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Gameplay accounting from the repaired release observations and the approved M09 correction. */
class IndustrialLineTest {
    @Test
    void laserNamesAndShotCostsFollowTheSameSavedModeThroughWraparound() {
        var names =
                List.of(
                        "mining",
                        "low_focus",
                        "long_range",
                        "horizontal",
                        "super_heat",
                        "scatter",
                        "explosive",
                        "three_by_three");
        var energy = List.of(1250, 100, 5000, 3000, 2500, 10000, 5000, 3000);
        for (int index = -1; index <= 8; index++) {
            int expected = Math.floorMod(index, names.size());
            assertEquals(
                    "item.mhera.mining_laser.mode." + names.get(expected),
                    MiningLaserModes.translationKey(index));
            assertEquals(4 * energy.get(expected).intValue(), MiningLaserModes.get(index).cost());
            assertEquals((expected + 1) % names.size(), MiningLaserModes.next(index));
        }
    }

    @Test
    void disposableBatteriesOnlyWasteEnergyInBuffersSmallerThanOneBattery() {
        var cell = PortableEquipment.SINGLE_USE_BATTERY;
        assertEquals(0, cell.disposableCharge(0, 600, 1));
        assertEquals(1, cell.disposableCharge(1, 600, 1));
        assertEquals(600, cell.disposableCharge(600, 600, 1));
        assertEquals(0, cell.disposableCharge(4_799, 4_800, 1));
        assertEquals(4_800, cell.disposableCharge(4_800, 4_800, 1));
        assertEquals(0, cell.disposableCharge(4_799.99, 40_000, 1));
        assertEquals(4_800, cell.disposableCharge(9_600, 40_000, 4));
        assertEquals(4800, cell.disposableCharge(4800, 40_000, 0));
        assertEquals(0, cell.disposableCharge(Double.NaN, 40_000, 1));
        assertEquals(0, PortableEquipment.RE_BATTERY.disposableCharge(4_800, 40_000, 1));
    }

    @Test
    void twoCoalFinishOnTicks300And600WithOneChargePerTick() {
        var mill = new ProcessingMachine("macerator");
        var coal = ProcessingMachine.recipe("macerator", "minecraft:coal");
        assertEquals(4800, mill.receive(6400));
        int input = 2;
        int output = 0;
        for (int tick = 1; tick <= 600; tick++) {
            double before = mill.energy();
            boolean finished = mill.tick(coal, input, 64 - output);
            assertEquals(8, before - mill.energy(), 0.00001);
            assertEquals(tick % 300 == 0, finished);
            if (finished) {
                input -= coal.inputCount();
                output += coal.outputCount();
            }
            assertEquals(tick % 300, mill.progress());
            if (tick == 299) {
                var reloaded = new ProcessingMachine("macerator");
                reloaded.restore(mill.energy(), mill.progress(), mill.recipeKey());
                mill = reloaded;
            }
        }
        assertEquals(0, input);
        assertEquals(2, output);
        assertEquals(0, mill.energy());
        assertFalse(mill.active());
    }

    @Test
    void invalidInputPartialSpacePowerLossAndRecipeChangesAreDistinguished() {
        var mill = new ProcessingMachine("macerator");
        var block = ProcessingMachine.recipe("macerator", "minecraft:coal_block");
        assertEquals(9, block.outputCount());
        mill.receive(800);
        assertFalse(mill.tick(block, 1, 8));
        assertEquals(800, mill.energy());
        for (int i = 0; i < 150; i++) {
            assertFalse(mill.tick(block, 1, 9));
        }
        assertEquals(100, mill.progress());
        assertEquals(0, mill.energy());
        var iron = ProcessingMachine.recipe("macerator", "minecraft:iron_ingot");
        mill.receive(400);
        assertFalse(mill.tick(iron, 1, 1));
        assertEquals(1, mill.progress());
        assertFalse(mill.tick(iron, 0, 1));
        assertEquals(0, mill.progress());
        assertEquals(392, mill.energy());
    }

    @Test
    void measuredCapacitiesAndSuccessfulOperationCostsMatchTheReference() {
        var melt = new ProcessingMachine("electric_furnace");
        var rawIron =
                new ProcessingMachine.Recipe("minecraft:raw_iron", 1, "minecraft:iron_ingot", 1);
        assertEquals(2400, melt.receive(4800));
        melt.restore(4800, 0, "");
        assertEquals(0, melt.receive(10));
        for (int i = 1; i <= 100; i++) {
            assertEquals(i == 100, melt.tick(rawIron, 1, 1));
        }
        assertEquals(3600, melt.energy());
        for (String path : List.of("compressor", "extractor")) {
            var machine = new ProcessingMachine(path);
            var r =
                    ProcessingMachine.recipe(
                            path, path.equals("extractor") ? "mhera:resin" : "minecraft:snowball");
            assertEquals(4800, machine.receive(8000));
            assertFalse(machine.tick(r, r.inputCount() - 1, 64));
            assertFalse(machine.tick(r, r.inputCount(), r.outputCount() - 1));
            assertEquals(4800, machine.energy());
            for (int i = 1; i <= 300; i++) {
                assertEquals(i == 300, machine.tick(r, r.inputCount(), r.outputCount()));
            }
            assertEquals(2400, machine.energy());
        }
    }

    @Test
    void graphTakesResidualBranchAndNeverRelaysThroughADevice() {
        var graph = new EnergyGraph();
        Set<Face> all = Set.of(Face.values());
        var wire = new Ports(all, all, true);
        var source = new Position(0, 0, 0);
        var sink = new Position(2, 0, 0);
        graph.put(source, new Ports(Set.of(), all, false));
        graph.put(new Position(1, 0, 0), wire);
        for (int x = 0; x < 3; x++) {
            graph.put(new Position(x, 0, 1), wire);
        }
        graph.put(sink, new Ports(all, all, false));
        graph.put(new Position(3, 0, 0), new Ports(all, Set.of(), false));
        var routes = graph.routes(source, false, p -> true);
        assertEquals(1, routes.size());
        assertEquals(sink, routes.get(0).sink());
        assertEquals(1, routes.get(0).conductors().size());
        assertEquals(3, graph.routes(source, false, p -> p.z() != 0).get(0).conductors().size());
        graph.remove(new Position(1, 0, 1));
        assertEquals(1, graph.routes(source, false, p -> true).size());
        assertTrue(graph.routes(source, false, p -> p.z() != 0).isEmpty());
        graph.remove(new Position(1, 0, 0));
        assertTrue(graph.routes(source, false, p -> true).isEmpty());
    }

    @Test
    void sourcePaysOnlyTheAcceptedEnergy() {
        var box = PowerGrid.storage("batbox");
        assertEquals(31, box.offer(31.999));
        assertEquals(100, box.offer(100));
        assertEquals(128, box.offer(129));
        assertEquals(0, PowerGrid.transfer(32, 1.002, true, q -> 0));
        assertEquals(10, PowerGrid.transfer(32, 1.002, true, q -> Math.min(10, q)));
        assertEquals(10, PowerGrid.transfer(32, .202, false, q -> Math.min(10, q)));
        assertEquals(1, PowerGrid.transfer(1, 1.002, true, q -> q));
        var generator = new FuelGenerator(10, () -> 1600, () -> {});
        for (int i = 0; i < 20; i++) {
            generator.serverTick();
        }
        assertEquals(64, generator.extractEnergy(64));
        assertEquals(64, generator.extractLocalEnergy(64));
        assertEquals(72, generator.snapshot().storedEnergy());
    }
}
