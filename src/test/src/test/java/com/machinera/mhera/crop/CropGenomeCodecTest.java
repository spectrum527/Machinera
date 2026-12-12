package com.machinera.mhera.crop;

import static org.junit.jupiter.api.Assertions.*;

import com.machinera.mhera.api.crop.CropGenome;
import com.machinera.mhera.crop.CropGenomeCodec.Seed;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CropGenomeCodecTest {
    @Test
    void oldScannedPotatoesRemainStackable() {
        for (int scan = 0; scan <= 4; scan++) {
            var text = "potato,1,1,1," + scan;
            Seed seed = CropGenomeCodec.decode(text);
            assertEquals("mhera:potato", seed.speciesId());
            assertEquals(scan, seed.scan());
            assertEquals(CropGenomeCodec.original(1, 1, 1), seed.genes());
            assertEquals(text, CropGenomeCodec.encode(seed));
        }
        assertEquals(
                "potato,0,31,4,4",
                CropGenomeCodec.encode(CropGenomeCodec.decode("potato,-2,90,4,99")));
    }

    @Test
    void unavailableTraitsAreOpaqueAndOrderedById() {
        var a = new LinkedHashMap<String, String>();
        a.put("orchard:flower", "蓝,白|=🌾");
        a.put("garden:water", "0.05");
        a.put("gone:arbitrary", "");
        var seed = new Seed("orchard:rare/species", new CropGenome(a), 15);
        String text = CropGenomeCodec.encode(seed);
        assertTrue(text.startsWith("v1|orchard:rare/species|15|garden:water="));
        assertEquals(seed, CropGenomeCodec.decode(text));
        var other = new LinkedHashMap<>(a);
        other.put("orchard:flower", "white");
        assertNotEquals(
                text,
                CropGenomeCodec.encode(new Seed(seed.speciesId(), new CropGenome(other), 15)));
        assertEquals(CropGenome.EMPTY, CropGenomeCodec.decode("v1|orchard:none|0").genes());
    }

    @Test
    void invalidBagsDoNotProducePlantableSeeds() {
        for (String text :
                List.of(
                        "",
                        "potato,1",
                        "potato,1,2,X,0",
                        "v1|:|0",
                        "v2|mhera:wheat|0",
                        "v1|addon:x|0|bad",
                        "v1|addon:x|0|a:b=MA|a:b=MQ",
                        "v1|addon:x|0|a:b=%%%",
                        "v1|addon:x|0|a:b=_w",
                        "x".repeat(24001))) {
            assertNull(CropGenomeCodec.decode(text));
        }
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        CropGenomeCodec.encode(
                                new Seed(
                                        "mod:large",
                                        new CropGenome(Map.of("mod:gene", "x".repeat(19000))),
                                        0)));
    }
}
