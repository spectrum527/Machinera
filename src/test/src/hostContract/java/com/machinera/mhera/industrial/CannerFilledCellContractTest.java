package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Verifies that WorkshopPlans rejects filled fluid cells when matching empty container slots (e.g.
 * Canner / Solid Canner recipes expecting mhera:fluid_cell or mhera:empty_cell).
 */
class CannerFilledCellContractTest {
    @Test
    void rejectsFilledCellsWhenMatchingEmptyShells() {
        assertTrue(
                WorkshopPlans.rejectsFilledEmptyCell("mhera:fluid_cell", "mhera:fluid_cell", true),
                "Filled mhera:fluid_cell must never match an empty mhera:fluid_cell recipe input");
        assertTrue(
                WorkshopPlans.rejectsFilledEmptyCell("mhera:empty_cell", "mhera:empty_cell", true),
                "Filled mhera:empty_cell must never match an empty mhera:empty_cell recipe input");
        assertTrue(
                WorkshopPlans.rejectsFilledEmptyCell("avera:mana_cell", "mhera:fluid_cell", true),
                "Filled named cell must never match an empty shell input");
        assertFalse(
                WorkshopPlans.rejectsFilledEmptyCell("mhera:fluid_cell", "mhera:fluid_cell", false),
                "Genuinely empty mhera:fluid_cell must still match");
        assertFalse(
                WorkshopPlans.rejectsFilledEmptyCell("mhera:water_cell", "mhera:water_cell", true),
                "Explicitly expected filled named cell must still match");
    }
}
