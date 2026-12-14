package com.machinera.mhera.logistics;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.content.TransportSpec;
import com.machinera.mhera.content.TransportSpec.Kind;
import com.machinera.mhera.gui.DeviceAccessMenu;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Host-adapter contracts for fluid storage tank GUI controls, button action isolation, and
 * crafting-table emptying rule identifiers.
 */
class TankRetentionContractTest {
    @Test
    void allFiveFluidStoragesAreRegisteredAsTankSpecs() {
        Set<String> tankPaths =
                TransportSpec.DEVICES.values().stream()
                        .filter(spec -> spec.kind() == Kind.TANK)
                        .map(TransportSpec::path)
                        .collect(Collectors.toSet());
        assertEquals(
                Set.of("tank", "bronze_tank", "iron_tank", "steel_tank", "iridium_tank"),
                tankPaths);
    }

    @Test
    void emptyButtonActionNeverCollidesWithFluidWellOrSideAccessControls() {
        assertEquals(0, TankMenu.EXCHANGE_ACTION);
        assertEquals(1, TankMenu.EMPTY_ACTION);
        assertNotEquals(TankMenu.EXCHANGE_ACTION, TankMenu.EMPTY_ACTION);
        for (int face = 0; face < 6; face++) {
            for (int mode = 0; mode < 4; mode++) {
                int access = DeviceAccessMenu.accessButton(face, mode);
                assertNotEquals(TankMenu.EXCHANGE_ACTION, access);
                assertNotEquals(TankMenu.EMPTY_ACTION, access);
            }
        }
    }

    @Test
    void emptyButtonGeometrySitsCleanlyBetweenFluidWellAndUpgradeColumn() {
        assertEquals("gui.mhera.tank.empty", TankScreen.EMPTY_LABEL_KEY);
        assertEquals("gui.mhera.tank.empty.tooltip", TankScreen.EMPTY_TOOLTIP_KEY);
        assertEquals("gui.mhera.tank.empty.already_empty", TankScreen.ALREADY_EMPTY_TOOLTIP_KEY);

        // Inside the 176x166 panel frame, clear of fluid well (79..97, 35..53), upgrade slots
        // (151..169, 7..79), fluid name (y=24..33), amount text (y=63..72), and inventory (y>=83).
        assertTrue(TankScreen.EMPTY_X >= TankScreen.WELL_X + TankScreen.WELL_SIZE + 4);
        assertTrue(TankScreen.EMPTY_X + TankScreen.EMPTY_WIDTH <= 151 - 4);
        assertTrue(TankScreen.EMPTY_Y >= 34);
        assertTrue(TankScreen.EMPTY_Y + TankScreen.EMPTY_HEIGHT <= 60);

        assertTrue(TankScreen.inEmptyButton(TankScreen.EMPTY_X, TankScreen.EMPTY_Y));
        assertTrue(
                TankScreen.inEmptyButton(
                        TankScreen.EMPTY_X + TankScreen.EMPTY_WIDTH - 1,
                        TankScreen.EMPTY_Y + TankScreen.EMPTY_HEIGHT - 1));
        assertFalse(TankScreen.inEmptyButton(TankScreen.EMPTY_X - 1, TankScreen.EMPTY_Y));
        assertFalse(
                TankScreen.inEmptyButton(
                        TankScreen.EMPTY_X + TankScreen.EMPTY_WIDTH, TankScreen.EMPTY_Y));
        assertFalse(TankScreen.inEmptyButton(TankScreen.EMPTY_X, TankScreen.EMPTY_Y - 1));
        assertFalse(
                TankScreen.inEmptyButton(
                        TankScreen.EMPTY_X, TankScreen.EMPTY_Y + TankScreen.EMPTY_HEIGHT));

        // Fluid well and empty button hitboxes never overlap.
        for (int x = TankScreen.WELL_X; x < TankScreen.WELL_X + TankScreen.WELL_SIZE; x++) {
            for (int y = TankScreen.WELL_Y; y < TankScreen.WELL_Y + TankScreen.WELL_SIZE; y++) {
                assertTrue(TankScreen.inFluidWell(x, y));
                assertFalse(TankScreen.inEmptyButton(x, y));
            }
        }
    }

    @Test
    void emptyTankCraftingUseRoundTripsThroughSerializationKey() {
        assertEquals("empty_tank", CellCrafting.Use.EMPTY_TANK.key());
        assertEquals(CellCrafting.Use.EMPTY_TANK, CellCrafting.Use.parse("empty_tank"));
        assertEquals(CellCrafting.Use.EMPTY_TANK, CellCrafting.Use.parse("EMPTY_TANK"));
    }
}
