package com.machinera.mhera.machine;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.IndustrialMaterials;
import com.machinera.mhera.machine.FuelGenerator.Snapshot;
import java.util.function.IntSupplier;
import org.junit.jupiter.api.Test;

/** Generator contracts from energy/devices.md sections 2 and 5. */
class FuelGeneratorContractTest {
    private static final class Fuel implements IntSupplier, Runnable {
        private final int burnTime;
        private int count;
        private int consumed;

        private Fuel(int burnTime, int count) {
            this.burnTime = burnTime;
            this.count = count;
        }

        public int getAsInt() {
            return count == 0 ? 0 : burnTime;
        }

        public void run() {
            assertTrue(count > 0, "fuel was consumed more than once");
            count--;
            consumed++;
        }
    }

    private static FuelGenerator generator(Fuel fuel) {
        return new FuelGenerator(FuelGenerator.DEFAULT_ENERGY_PER_TICK, fuel, fuel);
    }

    private static void ticks(BlockEntityBase block, int count) {
        for (int i = 0; i < count; i++) {
            block.serverTick();
        }
    }

    @Test
    void real1600TickFuelBurnsFor400TicksAndProduces16000Fe() {
        assertEquals(40, FuelGenerator.DEFAULT_ENERGY_PER_TICK);
        assertEquals(16000, FuelGenerator.CAPACITY);
        assertEquals(128, FuelGenerator.BASE_OUTPUT_PER_TICK);
        var fuel = new Fuel(1600, 1);
        var generator = generator(fuel);
        var block = new BlockEntityBase(generator);
        block.onLoad();
        assertFalse(generator.isActive());
        ticks(block, 399);
        assertEquals(new Snapshot(1, 15960), generator.snapshot());
        assertEquals(1, fuel.consumed);
        assertTrue(generator.isActive());
        block.serverTick();
        assertEquals(new Snapshot(0, 16000), generator.snapshot());
        assertTrue(generator.isActive());
        block.serverTick();
        assertEquals(new Snapshot(0, 16000), generator.snapshot());
        assertFalse(generator.isActive());
        assertEquals(1, fuel.consumed);
    }

    @Test
    void newFuelNeedsOneTickOfSpaceButExistingFuelBurnsEvenWhenFull() {
        var fuel = new Fuel(1600, 1);
        var generator = generator(fuel);
        var block = new BlockEntityBase(generator);
        generator.restore(new Snapshot(0, 15964));
        block.onLoad();
        assertFalse(block.serverTick());
        assertEquals(new Snapshot(0, 15964), generator.snapshot());
        assertEquals(0, fuel.consumed);
        assertFalse(generator.isActive());
        generator.restore(new Snapshot(0, 15960));
        assertTrue(block.serverTick());
        assertEquals(new Snapshot(399, 16000), generator.snapshot());
        assertEquals(1, fuel.consumed);
        assertTrue(block.serverTick());
        assertEquals(new Snapshot(398, 16000), generator.snapshot());
        assertTrue(generator.isActive());

        generator.restore(new Snapshot(10, 16000));
        ticks(block, 10);
        assertEquals(new Snapshot(0, 16000), generator.snapshot());
        assertTrue(generator.isActive());
        assertFalse(block.serverTick());
        assertFalse(generator.isActive());
        assertEquals(1, fuel.consumed);
    }

    @Test
    void zeroOrTooShortFuelIsNotConsumedButSevenTicksProduceOneWorkTick() {
        for (int burnTime : new int[] {0, 3}) {
            var fuel = new Fuel(burnTime, 1);
            var generator = generator(fuel);
            var block = new BlockEntityBase(generator);
            block.onLoad();
            block.serverTick();
            assertEquals(new Snapshot(0, 0), generator.snapshot());
            assertEquals(0, fuel.consumed);
            assertFalse(generator.isActive());
        }
        var fuel = new Fuel(7, 1);
        var generator = generator(fuel);
        var block = new BlockEntityBase(generator);
        block.onLoad();
        block.serverTick();
        assertEquals(new Snapshot(0, 40), generator.snapshot());
        assertEquals(1, fuel.consumed);
        assertTrue(generator.isActive());
        block.serverTick();
        assertFalse(generator.isActive());
    }

    @Test
    void snapshotRestoresFuelAndEnergyWithoutOfflineProgressOrSharedState() {
        var first = generator(new Fuel(1600, 1));
        var firstBlock = new BlockEntityBase(first);
        firstBlock.onLoad();
        ticks(firstBlock, 25);
        var saved = first.snapshot();
        assertEquals(new Snapshot(375, 1000), saved);
        firstBlock.onUnload();
        assertFalse(first.isActive());
        ticks(firstBlock, 1000);
        assertEquals(saved, first.snapshot());

        var second = generator(new Fuel(1600, 0));
        second.restore(saved);
        var secondBlock = new BlockEntityBase(second);
        assertFalse(second.isActive());
        secondBlock.onLoad();
        ticks(secondBlock, 17);
        assertEquals(new Snapshot(358, 1680), second.snapshot());
        assertEquals(saved, first.snapshot());
        firstBlock.onLoad();
        firstBlock.serverTick();
        assertEquals(new Snapshot(374, 1040), first.snapshot());
        assertEquals(new Snapshot(358, 1680), second.snapshot());
    }

    @Test
    void losslessExtractionRespectsOutputLimitAndLastWholeFe() {
        var generator = generator(new Fuel(0, 0));
        var block = new BlockEntityBase(generator);
        generator.restore(new Snapshot(0, 400));
        block.onLoad();
        assertEquals(128.0, generator.extractEnergy(400), 0.0);
        assertEquals(new Snapshot(0, 272), generator.snapshot());
        assertEquals(40.0, generator.extractEnergy(40), 0.0);
        assertEquals(new Snapshot(0, 232), generator.snapshot());
        generator.restore(new Snapshot(0, 40));
        assertEquals(40.0, generator.extractEnergy(100), 0.0);
        assertEquals(0.0, generator.extractEnergy(100), 0.0);
        assertEquals(new Snapshot(0, 0), generator.snapshot());
    }

    @Test
    void scrapAndScrapBoxBurnTimesGenerateExpectedFeWithoutRemainderLoss() {
        assertEquals(176, IndustrialMaterials.SCRAP_BURN_TIME_TICKS);
        assertEquals(1_600, IndustrialMaterials.SCRAP_BOX_BURN_TIME_TICKS);
        assertEquals(0, IndustrialMaterials.SCRAP_BURN_TIME_TICKS % 4);
        assertTrue(
                IndustrialMaterials.SCRAP_BURN_TIME_TICKS * 9
                        <= IndustrialMaterials.SCRAP_BOX_BURN_TIME_TICKS);

        var scrapFuel = new Fuel(IndustrialMaterials.SCRAP_BURN_TIME_TICKS, 1);
        var scrapGen = generator(scrapFuel);
        var scrapBlock = new BlockEntityBase(scrapGen);
        scrapBlock.onLoad();
        ticks(scrapBlock, 44);
        assertEquals(new Snapshot(0, 1_760), scrapGen.snapshot());
        assertEquals(1, scrapFuel.consumed);

        var boxFuel = new Fuel(IndustrialMaterials.SCRAP_BOX_BURN_TIME_TICKS, 1);
        var boxGen = generator(boxFuel);
        var boxBlock = new BlockEntityBase(boxGen);
        boxBlock.onLoad();
        ticks(boxBlock, 400);
        assertEquals(new Snapshot(0, 16_000), boxGen.snapshot());
        assertEquals(1, boxFuel.consumed);
    }
}
