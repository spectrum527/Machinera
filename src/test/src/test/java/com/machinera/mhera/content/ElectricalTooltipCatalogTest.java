package com.machinera.mhera.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

final class ElectricalTooltipCatalogTest {

    @Test
    void coversPoweredMachinesGeneratorsAndStorage() {
        assertEntry("mhera:macerator", ElectricalTooltipCatalog.KEY_MACHINE, "1", "32");
        assertEntry("mhera:generator", ElectricalTooltipCatalog.KEY_MACHINE, "1", "32");
        assertEntry("mhera:batbox", ElectricalTooltipCatalog.KEY_MACHINE, "1", "32");
        assertEntry("mhera:cesu", ElectricalTooltipCatalog.KEY_MACHINE, "2", "128");
        assertEntry("mhera:mfe", ElectricalTooltipCatalog.KEY_MACHINE, "3", "512");
        assertEntry("mhera:mfsu", ElectricalTooltipCatalog.KEY_MACHINE, "4", "2048");
        assertEntry("mhera:batbox_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "1", "32");
        assertEntry("mhera:cesu_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "2", "128");
        assertEntry("mhera:mfe_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "3", "512");
        assertEntry("mhera:mfsu_chargepad", ElectricalTooltipCatalog.KEY_MACHINE, "4", "2048");
        assertEntry("mhera:centrifuge", ElectricalTooltipCatalog.KEY_MACHINE, "2", "128");
        assertEntry("mhera:kinetic_generator", ElectricalTooltipCatalog.KEY_MACHINE, "3", "512");
        assertEntry("mhera:mass_fabricator", ElectricalTooltipCatalog.KEY_MACHINE, "4", "2048");
        assertEntry(
                "mhera:chemical_reaction_pool", ElectricalTooltipCatalog.KEY_MACHINE, "1", "32");
        assertEntry("mhera:fluid_spreader", ElectricalTooltipCatalog.KEY_MACHINE, "1", "32");
        assertEntry("mhera:tesla_coil", ElectricalTooltipCatalog.KEY_MACHINE, "2", "128");
        assertEntry("mhera:energy_o_mat", ElectricalTooltipCatalog.KEY_MACHINE, "4", "2048");
        assertEntry("mhera:advanced_miner", ElectricalTooltipCatalog.KEY_MACHINE, "3", "512");
        assertEntry(
                "mhera:creative_generator", ElectricalTooltipCatalog.KEY_MACHINE, "1-5", "32-8192");
        assertEntry("mhera:nuclear_reactor", ElectricalTooltipCatalog.KEY_REACTOR);
        assertEntry("mhera:reactor_chamber", ElectricalTooltipCatalog.KEY_REACTOR);
    }

    @Test
    void coversTransformersAndCables() {
        assertEntry("mhera:lv_transformer", ElectricalTooltipCatalog.KEY_TRANSFORMER, "128", "32");
        assertEntry("mhera:mv_transformer", ElectricalTooltipCatalog.KEY_TRANSFORMER, "512", "128");
        assertEntry(
                "mhera:hv_transformer", ElectricalTooltipCatalog.KEY_TRANSFORMER, "2048", "512");
        assertEntry(
                "mhera:ev_transformer", ElectricalTooltipCatalog.KEY_TRANSFORMER, "8192", "2048");

        assertEntry("mhera:tin_cable", ElectricalTooltipCatalog.KEY_CABLE, "32", "0.2");
        assertEntry(
                "mhera:insulated_copper_cable", ElectricalTooltipCatalog.KEY_CABLE, "128", "0.2");
        assertEntry("mhera:gold_cable", ElectricalTooltipCatalog.KEY_CABLE, "512", "0.4");
        assertEntry(
                "mhera:triple_insulated_iron_cable",
                ElectricalTooltipCatalog.KEY_CABLE,
                "2048",
                "0.8");
        assertEntry("mhera:glass_fibre_cable", ElectricalTooltipCatalog.KEY_CABLE, "8192", "0.025");
        assertEntry("mhera:splitter_cable", ElectricalTooltipCatalog.KEY_CABLE, "8192", "0.5");
    }

    @Test
    void coversBothAdapterRates() {
        assertEntry("lv_energy_adapter", ElectricalTooltipCatalog.KEY_ADAPTER, "32", "128");
        assertEntry("mv_energy_adapter", ElectricalTooltipCatalog.KEY_ADAPTER, "128", "512");
        assertEntry("hv_energy_adapter", ElectricalTooltipCatalog.KEY_ADAPTER, "512", "2048");
        assertEntry("ev_energy_adapter", ElectricalTooltipCatalog.KEY_ADAPTER, "2048", "8192");
        assertEntry("iv_energy_adapter", ElectricalTooltipCatalog.KEY_ADAPTER, "8192", "32768");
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
        assertEquals(86, ElectricalTooltipCatalog.all().size());
    }

    private static void assertEntry(String id, String expectedKey, String... expectedArgs) {
        ElectricalTooltipCatalog.Entry entry = ElectricalTooltipCatalog.lookup(id);
        assertNotNull(entry, "Missing electrical tooltip entry for " + id);
        assertEquals(expectedKey, entry.translationKey());
        assertArrayEquals(expectedArgs, entry.args());
    }
}
