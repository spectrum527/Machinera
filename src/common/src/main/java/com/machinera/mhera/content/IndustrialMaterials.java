package com.machinera.mhera.content;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Passive industrial materials shared by each loader's item registry and the resource generator.
 */
public final class IndustrialMaterials {
    /**
     * Standard furnace burn duration for Coal Coke ({@code mhera:coke}) in ticks (2x vanilla coal:
     * smelts 16 items, generates 8,000 EU in the Fuel Generator or 16,000 HU in the Solid Heat
     * Generator).
     */
    public static final int COKE_BURN_TIME_TICKS = 3_200;

    /**
     * Standard furnace burn duration for Scrap ({@code mhera:scrap}) in ticks, aligned to the
     * 4-tick generator and solid heater step (44 working ticks: 1,760 FE in the Fuel Generator or
     * 880 HU in the Solid Heat Generator; 9 Scrap total 1,584 ticks, staying below a 1,600-tick
     * Scrap Box).
     */
    public static final int SCRAP_BURN_TIME_TICKS = 176;

    /**
     * Standard furnace burn duration for Scrap Box ({@code mhera:scrap_box}) in ticks, matching
     * vanilla Coal (smelts 8 items in a Furnace or 10 in an Iron Furnace; generates 16,000 FE in
     * the Fuel Generator or 8,000 HU in the Solid Heat Generator).
     */
    public static final int SCRAP_BOX_BURN_TIME_TICKS = 1_600;

    /**
     * Unqualified Machinera item paths, excluding the foundation items already registered by the
     * hosts.
     */
    public static final List<String> ADDITIONAL =
            rows("industrial-materials.tsv").stream()
                    .map(id -> id.substring("mhera:".length()))
                    .toList();

    private IndustrialMaterials() {}

    /** Reads UTF-8 observation rows packaged with the industrial content, skipping the header. */
    public static List<String> rows(String file) {
        var input =
                Objects.requireNonNull(IndustrialMaterials.class.getResourceAsStream(file), file);
        try (var reader =
                new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            return reader.lines().skip(1).filter(line -> !line.isBlank()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(file, e);
        }
    }
}
