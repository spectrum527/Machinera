package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

final class ElectricalTooltipCatalogTest {

    @Test
    void coversPoweredMachinesGeneratorsAndStorage() {
        assertEntry("mhera:macerator", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:alloy_furnace", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:generator", ElectricalTooltipCatalog.KEY_MACHINE, "128");
        assertEntry("mhera:batbox", ElectricalTooltipCatalog.KEY_MACHINE, "128");
        assertEntry("mhera:cesu", ElectricalTooltipCatalog.KEY_MACHINE, "512");
        assertEntry("mhera:mfe", ElectricalTooltipCatalog.KEY_MACHINE, "2048");
        assertEntry("mhera:mfsu", ElectricalTooltipCatalog.KEY_MACHINE, "8192");
        assertEntry("mhera:batbox_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "128");
        assertEntry("mhera:cesu_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "512");
        assertEntry("mhera:mfe_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "2048");
        assertEntry("mhera:mfsu_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "8192");
        assertEntry("mhera:uhv_storage", ElectricalTooltipCatalog.KEY_MACHINE, "32768");
        assertEntry("mhera:uhv_storage_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "32768");
        assertEntry("mhera:centrifuge", ElectricalTooltipCatalog.KEY_MACHINE, "12288");
        assertEntry("mhera:stirling_generator", ElectricalTooltipCatalog.KEY_MACHINE, "170");
        assertEntry("mhera:kinetic_generator", ElectricalTooltipCatalog.KEY_MACHINE, "2048");
        assertEntry("mhera:mass_fabricator", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:chemical_reaction_pool", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:fluid_recycler", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:fluid_spreader", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:tesla_coil", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:energy_o_mat", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:advanced_miner", ElectricalTooltipCatalog.KEY_MACHINE, "4096");
        assertEntry("mhera:creative_generator", ElectricalTooltipCatalog.KEY_MACHINE, "128–131072");
        assertEntry("mhera:nuclear_reactor", ElectricalTooltipCatalog.KEY_REACTOR);
        assertEntry("mhera:reactor_chamber", ElectricalTooltipCatalog.KEY_REACTOR);
    }

    @Test
    void coversTransformersAndCables() {
        assertEntry("mhera:lv_transformer", ElectricalTooltipCatalog.KEY_TRANSFORMER, "640", "128");
        assertEntry(
                "mhera:mv_transformer", ElectricalTooltipCatalog.KEY_TRANSFORMER, "2560", "512");
        assertEntry(
                "mhera:hv_transformer", ElectricalTooltipCatalog.KEY_TRANSFORMER, "10240", "2048");
        assertEntry(
                "mhera:ev_transformer", ElectricalTooltipCatalog.KEY_TRANSFORMER, "40960", "8192");

        assertEntry("mhera:tin_cable", ElectricalTooltipCatalog.KEY_CABLE, "128");
        assertEntry("mhera:insulated_copper_cable", ElectricalTooltipCatalog.KEY_CABLE, "512");
        assertEntry("mhera:gold_cable", ElectricalTooltipCatalog.KEY_CABLE, "2048");
        assertEntry(
                "mhera:triple_insulated_iron_cable", ElectricalTooltipCatalog.KEY_CABLE, "8192");
        assertEntry("mhera:glass_fibre_cable", ElectricalTooltipCatalog.KEY_CABLE, "32768");
        assertEntry("mhera:splitter_cable", ElectricalTooltipCatalog.KEY_CABLE, "32768");
    }

    @Test
    void coversAllNewLinesAndExcludesRetiredAdapters() {
        for (String path : com.machinera.mhera.industrial.LegacyAdapters.ENERGY_ADAPTERS)
            assertNull(ElectricalTooltipCatalog.lookup(path));
        for (String path : java.util.List.of("uhv", "high_speed_detector", "high_speed_splitter")) {
            for (String suffix : java.util.List.of("_cable", "_foam_cable"))
                assertEntry(path + suffix, ElectricalTooltipCatalog.KEY_CABLE, "131072");
        }
    }

    @Test
    void excludesNonElectricBlocks() {
        assertNull(ElectricalTooltipCatalog.lookup("mhera:iron_furnace"));
        assertNull(ElectricalTooltipCatalog.lookup("mhera:blast_furnace"));
        assertNull(ElectricalTooltipCatalog.lookup("mhera:coke_kiln"));
        assertNull(ElectricalTooltipCatalog.lookup("mhera:trade_o_mat"));
        assertNull(ElectricalTooltipCatalog.lookup("mhera:item_buffer"));
        assertNull(ElectricalTooltipCatalog.lookup("mhera:wind_kinetic_generator"));
        assertNull(ElectricalTooltipCatalog.lookup("mhera:classic_mfe"));
        assertNull(ElectricalTooltipCatalog.lookup("mhera:classic_mfsu"));
        assertEquals(108, ElectricalTooltipCatalog.all().size());
    }

    private static void assertEntry(String id, String expectedKey, String... expectedArgs) {
        ElectricalTooltipCatalog.Entry entry = ElectricalTooltipCatalog.lookup(id);
        assertNotNull(entry, "Missing electrical tooltip entry for " + id);
        assertEquals(expectedKey, entry.translationKey());
        assertArrayEquals(expectedArgs, entry.args());
    }
}
