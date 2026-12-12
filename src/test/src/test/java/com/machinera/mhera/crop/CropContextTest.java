package com.machinera.mhera.crop;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.api.crop.CropCatalog;
import com.machinera.mhera.api.crop.CropContext;
import com.machinera.mhera.api.crop.CropEngine;
import com.machinera.mhera.api.crop.CropEnvironment;
import com.machinera.mhera.api.crop.CropGenome;
import com.machinera.mhera.api.crop.PlotSnapshot;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class CropContextTest {
    @Test
    void maturePlantsOnlyReadClimateIfARuleNeedsIt() {
        var catalog =
                CropCatalog.load(
                        Map.of("example:species/vine", Map.of("schema", 1, "stages", 3)),
                        "mhera:standard");
        var plot =
                new PlotSnapshot(
                        "example:vine",
                        "mhera:crop_stick",
                        false,
                        2,
                        5,
                        15,
                        10,
                        4,
                        1,
                        CropGenome.EMPTY);
        var reads = new AtomicInteger();
        var context =
                CropContext.lazy(
                        catalog,
                        plot,
                        () -> {
                            reads.incrementAndGet();
                            return new CropEnvironment(
                                    14,
                                    4,
                                    "a:b",
                                    "a:c",
                                    "a:d",
                                    "a:e",
                                    true,
                                    x -> false,
                                    x -> false);
                        },
                        (x, y, z) -> null);
        var result =
                CropEngine.grow(
                        context,
                        bound -> {
                            throw new AssertionError("Unexpected roll");
                        });
        assertEquals(14, result.hydration());
        assertEquals(9, result.nutrients());
        assertEquals(3, result.protection());
        assertEquals(0, reads.get());
        assertTrue(context.environment().raining());
        assertEquals(14, context.environment().light());
        assertEquals(1, reads.get());
    }
}
