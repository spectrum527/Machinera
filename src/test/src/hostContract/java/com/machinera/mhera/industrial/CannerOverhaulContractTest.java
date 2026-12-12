package com.machinera.mhera.industrial;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Host-adapter contracts covering the Fluid/Solid Canning Machine UI overhaul, atomic tank swap,
 * explicit tin-can recipe gating against dynamic food bypass, and full-hunger saturation eating on
 * filled tin cans.
 */
class CannerOverhaulContractTest {

    @Test
    void swapTankContentsExchangesAndMovesFluidsSafely() {
        var inlet = new WorkshopNode.Tank(8_000);
        var outlet = new WorkshopNode.Tank(8_000);

        assertFalse(
                WorkshopNode.swapTankContents(inlet, outlet),
                "Swapping two empty tanks should be a no-op");
        assertFalse(
                WorkshopNode.swapTankContents(inlet, inlet),
                "Swapping a tank with itself should be a no-op");

        assertEquals(3_000, inlet.fill("minecraft:water", 3_000, false));
        assertTrue(WorkshopNode.swapTankContents(inlet, outlet));
        assertEquals("", inlet.id);
        assertEquals(0, inlet.amount);
        assertEquals("minecraft:water", outlet.id);
        assertEquals(3_000, outlet.amount);

        assertEquals(5_000, inlet.fill("mhera:coolant", 5_000, false));
        assertTrue(WorkshopNode.swapTankContents(inlet, outlet));
        assertEquals("minecraft:water", inlet.id);
        assertEquals(3_000, inlet.amount);
        assertEquals("mhera:coolant", outlet.id);
        assertEquals(5_000, outlet.amount);

        var smaller = new WorkshopNode.Tank(4_000);
        assertFalse(
                WorkshopNode.swapTankContents(smaller, outlet),
                "Swap must reject transfers exceeding target tank capacity");
        assertEquals("", smaller.id);
        assertEquals(0, smaller.amount);
        assertEquals("mhera:coolant", outlet.id);
        assertEquals(5_000, outlet.amount);
    }

    @Test
    void explicitTinCanRecipesPreventDynamicFoodBypass() {
        var builtin = WorkshopRecipes.builtinForType(WorkshopRecipeRegistry.CANNER_BOTTLE);

        assertTrue(
                WorkshopPlans.hasExplicitTinCanRecipe(
                        builtin, stack -> "minecraft:rotten_flesh".equals(stack.id())),
                "Rotten flesh has an explicit pair recipe and must not bypass to dynamic canning");
        assertTrue(
                WorkshopPlans.hasExplicitTinCanRecipe(
                        builtin, stack -> "minecraft:poisonous_potato".equals(stack.id())),
                "Poisonous potato has an explicit pair recipe and must not bypass");
        assertFalse(
                WorkshopPlans.hasExplicitTinCanRecipe(
                        builtin, stack -> "othermod:mystery_fruit".equals(stack.id())),
                "Modded foods without explicit tin-can recipes should remain eligible for dynamic canning");
        assertFalse(
                WorkshopPlans.hasExplicitTinCanRecipe(
                        builtin, stack -> "mhera:uranium".equals(stack.id())),
                "Fuel rod recipes must not be misclassified as tin-can food recipes");

        try {
            WorkshopRecipeRegistry.registerAddon(
                    WorkshopRecipeRegistry.CANNER_BOTTLE,
                    new WorkshopRecipe(
                            "test:canner_bottle/dense_ration",
                            List.of(
                                    new WorkshopIngredient("mhera:tin_can", 2),
                                    new WorkshopIngredient("othermod:dense_ration", 2)),
                            List.of(new WorkshopOutput("mhera:filled_tin_can", 2)),
                            Map.of()));
            var active = WorkshopRecipes.forType(WorkshopRecipeRegistry.CANNER_BOTTLE);
            assertTrue(
                    WorkshopPlans.hasExplicitTinCanRecipe(
                            active, stack -> "othermod:dense_ration".equals(stack.id())),
                    "Addon explicit tin-can recipes must also block dynamic food bypass");
        } finally {
            WorkshopRecipeRegistry.clearAddonsForTest();
        }
    }

    @Test
    void filledTinCanAllowsEatingAtFullHungerUntilSaturationMaxed() {
        assertTrue(CannedFood.canConsume(17, 5.0F), "Hungry players can always eat filled cans");
        assertTrue(
                CannedFood.canConsume(20, 0.0F),
                "Full hunger with zero saturation should allow eating");
        assertTrue(
                CannedFood.canConsume(20, 5.0F),
                "Full hunger with partial saturation should allow eating");
        assertTrue(
                CannedFood.canConsume(20, 19.9F),
                "Full hunger with slightly below max saturation should allow eating");
        assertFalse(
                CannedFood.canConsume(20, 20.0F),
                "Maxed hunger and maxed saturation should stop eating to avoid wasting cans");
    }

    @Test
    void cannerLayoutExposesVerticalTanksModeButtonAndTankSwapControl() {
        var layout = WorkshopLayout.of(WorkshopKind.CANNER);
        assertNotNull(layout);
        assertEquals("guicanner", layout.atlas);
        assertEquals(176, layout.width);
        assertEquals(192, layout.height);
        assertNotNull(layout.player);
        assertEquals(8, layout.player.x());
        assertEquals(110, layout.player.rows());
        assertEquals(168, layout.player.hotbar());

        var inlet =
                layout.meters.stream()
                        .filter(m -> m.value() == WorkshopLayout.Readout.INLET)
                        .findFirst()
                        .orElseThrow();
        var outlet =
                layout.meters.stream()
                        .filter(m -> m.value() == WorkshopLayout.Readout.OUTLET)
                        .findFirst()
                        .orElseThrow();
        assertTrue(inlet.rises(), "Inlet tank should be a vertical rising gauge");
        assertTrue(outlet.rises(), "Outlet tank should be a vertical rising gauge");
        assertEquals(15, inlet.area().width());
        assertEquals(50, inlet.area().height());
        assertEquals(15, outlet.area().width());
        assertEquals(50, outlet.area().height());
        assertNotNull(inlet.overlay());
        assertNotNull(outlet.overlay());

        assertEquals(2, layout.controls.size());
        var modeControl =
                layout.controls.stream().filter(c -> c.action() == 0).findFirst().orElseThrow();
        var swapControl =
                layout.controls.stream().filter(c -> c.action() == 1).findFirst().orElseThrow();
        assertEquals("mode", modeControl.label());
        assertEquals("canner_mode", modeControl.icon());
        assertEquals("swap_tanks", swapControl.label());
        assertEquals("canner_swap", swapControl.icon());
    }
}
