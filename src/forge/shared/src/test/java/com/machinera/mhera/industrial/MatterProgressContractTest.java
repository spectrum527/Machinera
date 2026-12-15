package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MatterProgressContractTest {
    @Test
    void onlyACompleteUnitReadsOneHundredPercent() {
        assertEquals("0.00", WorkshopPanel.matterPercent(0));
        assertEquals("<0.01", WorkshopPanel.matterPercent(1));
        assertEquals("0.01", WorkshopPanel.matterPercent(400));
        assertEquals("62.50", WorkshopPanel.matterPercent(2_500_000));
        assertEquals("99.99", WorkshopPanel.matterPercent(3_999_999));
        assertEquals("100.00", WorkshopPanel.matterPercent(4_000_000));
    }

    @Test
    void allFabricatorsHaveASeparateCycleDisplayAndOnlyTheirRealOutputs() {
        for (var kind :
                List.of(
                        WorkshopKind.MASS_FABRICATOR,
                        WorkshopKind.CLASSIC_MASS,
                        WorkshopKind.MATTER_GENERATOR)) {
            assertTrue(WorkshopMatter.massFabricator(kind));
            assertEquals(WorkshopMatter.UU_ENERGY, kind.capacity);
            var layout = WorkshopLayout.of(kind);
            boolean liquid = kind == WorkshopKind.MATTER_GENERATOR;
            assertEquals(
                    liquid ? Set.of(0) : Set.of(0, WorkshopInventory.OUTPUT_START),
                    layout.slots.keySet());
            assertEquals(
                    liquid
                            ? List.of(
                                    WorkshopLayout.Readout.PROGRESS, WorkshopLayout.Readout.OUTLET)
                            : List.of(WorkshopLayout.Readout.PROGRESS),
                    layout.meters.stream().map(WorkshopLayout.Meter::value).toList());
            var display = layout.meters.get(0).area();
            assertTrue(display.y() + display.height() < layout.player.rows());
            assertTrue(layout.slot(0).x() + 16 <= display.x());
            int outputX =
                    liquid
                            ? layout.meters.get(1).area().x()
                            : layout.slot(WorkshopInventory.OUTPUT_START).x();
            assertTrue(display.x() + display.width() <= outputX);
        }
        assertFalse(WorkshopMatter.massFabricator(WorkshopKind.REPLICATOR));
        assertFalse(WorkshopMatter.massFabricator(WorkshopKind.UU_SCANNER));
    }
}
