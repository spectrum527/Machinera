package com.machinera.mhera.content;

import static com.machinera.mhera.content.PortableEquipment.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LithiumStorageTest {
    @Test
    void largerCellsRetainCrystalTiersAndStackRules() {
        for (var cell :
                java.util.List.of(
                        LEAD_ACID_BATTERY,
                        LITHIUM_IRON_PHOSPHATE_BATTERY,
                        TERNARY_LITHIUM_BATTERY)) {
            var crystal = cell == LEAD_ACID_BATTERY ? ENERGY_CRYSTAL : LAPOTRON_CRYSTAL;
            assertEquals(crystal.tier, cell.tier);
            if (cell != TERNARY_LITHIUM_BATTERY) assertEquals(crystal.rate, cell.rate);
            assertTrue(cell.capacity > crystal.capacity);
            assertEquals(Kind.BATTERY, cell.kind);
            assertEquals(16, cell.emptyStackSize());
            assertEquals(1, cell.chargeAmount(cell.rate, cell.capacity - 1, cell.tier));
            assertEquals(cell.rate, cell.dischargeAmount(cell.capacity, cell.capacity, cell.tier));
        }
        assertTrue(TERNARY_LITHIUM_BATTERY.capacity > LITHIUM_IRON_PHOSPHATE_BATTERY.capacity);
    }

    @Test
    void ternaryChargeAndDischargeFinishAtTheSameTickWithoutRoundingUp() {
        var cell = TERNARY_LITHIUM_BATTERY;
        assertEquals(160_000_000, cell.capacity);
        assertEquals(131_072, cell.rate);
        assertEquals(PowerGrid.cableRating("uhv_cable"), cell.rate);
        long stored = 0;
        for (int tick = 1; tick <= 1221; tick++) {
            long moved = (long) cell.chargeAmount(Long.MAX_VALUE, stored, cell.tier);
            assertEquals(tick == 1221 ? 92_160 : 131_072, moved);
            stored += moved;
        }
        assertEquals(cell.capacity, stored);
        assertEquals(0, cell.chargeAmount(cell.rate, stored, cell.tier));
        for (int tick = 1; tick <= 1221; tick++) {
            long moved = (long) cell.dischargeAmount(Long.MAX_VALUE, stored, cell.tier);
            assertEquals(tick == 1221 ? 92_160 : 131_072, moved);
            stored -= moved;
        }
        assertEquals(0, stored);
        assertEquals(0, cell.dischargeAmount(cell.rate, stored, cell.tier));
    }

    @Test
    void onlyTernaryCellsUseTheHigherLocalRateOnUhvUnits() {
        for (String id : java.util.List.of("batbox", "cesu", "mfe", "mfsu", "uhv_storage")) {
            var unit = PowerGrid.storage(id);
            for (var item : CATALOG) {
                boolean fast = id.equals("uhv_storage") && item == TERNARY_LITHIUM_BATTERY;
                assertEquals(fast ? 131_072 : unit.rate(), unit.itemRate("mhera:" + item.path));
            }
            assertEquals(unit.rate(), unit.itemRate("other:ternary_lithium_battery"));
            assertEquals(unit.rate(), unit.offer(unit.capacity()));
        }
    }

    @Test
    void unitAndPadUseTheCombinedCapacityOfTheirComponents() {
        var unit = PowerGrid.storage("uhv_storage");
        assertEquals(
                PowerGrid.storage("mfsu").capacity()
                        + 2L
                                * (LITHIUM_IRON_PHOSPHATE_BATTERY.capacity
                                        + TERNARY_LITHIUM_BATTERY.capacity),
                unit.capacity());
        assertEquals(32_768, unit.rate());
        assertEquals(1, unit.offer(1));
        assertEquals(MachineLayout.STORAGE, MachineLayout.byPath("uhv_storage"));
        assertEquals(MachineLayout.CHARGE_PAD, MachineLayout.byPath("uhv_storage_chargepad"));
    }
}
