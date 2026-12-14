package com.machinera.mhera.industrial;

import java.util.List;

/** Identifiers and scale of the 3.9.9 migration fixtures only. */
public final class LegacyAdapters {
    private LegacyAdapters() {}

    /** Number of whole FE represented by one EU in an energy adapter. */
    public static final int FE_PER_EU = 4;

    /** Energy adapter registry paths in ascending order, starting at tier one. */
    public static final List<String> ENERGY_ADAPTERS =
            List.of(
                    "lv_energy_adapter",
                    "mv_energy_adapter",
                    "hv_energy_adapter",
                    "ev_energy_adapter",
                    "iv_energy_adapter");
}
