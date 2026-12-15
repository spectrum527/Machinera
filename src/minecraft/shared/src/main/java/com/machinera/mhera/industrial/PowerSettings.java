package com.machinera.mhera.industrial;

import com.machinera.mhera.config.ActiveConfig;
import com.machinera.mhera.content.RecyclerRules;
import com.machinera.mhera.platform.ConfigFacade;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class PowerSettings {
    static ConfigFacade config;

    private PowerSettings() {}

    static double multiplier(String path) {
        String key = "balance/energy/generator/" + path;
        if (path.equals("solar") || path.equals("water") || path.equals("wind")) {
            return config.current()
                    .map(s -> s.get(ActiveConfig.scalarKey(key, Double.class)))
                    .orElse(1.0);
        }
        return config.current()
                .map(s -> s.get(ActiveConfig.scalarKey(key, Float.class)))
                .orElse(1.0F);
    }

    /** FE charged once per active chunk loader tick. */
    public static int chunkLoaderFe() {
        return Math.max(
                0,
                config.current()
                        .map(
                                s ->
                                        s.get(
                                                ActiveConfig.scalarKey(
                                                        "balance/chunkLoaderFePerTick",
                                                        Integer.class)))
                        .orElse(32));
    }

    static int pumpSourceThreshold() {
        var setting = ActiveConfig.PUMP_SOURCE_THRESHOLD;
        return config.current().map(s -> s.get(setting.key())).orElse(setting.defaultValue());
    }

    static boolean inventoryWeight() {
        return config.current()
                .map(
                        s ->
                                s.get(
                                        ActiveConfig.scalarKey(
                                                "balance/teleporterUseInventoryWeight",
                                                Boolean.class)))
                .orElse(true);
    }

    static boolean gameChargesEnabled() {
        return config.current()
                .map(s -> s.get(ActiveConfig.scalarKey("protection/enableNuke", Boolean.class)))
                .orElse(true);
    }

    static float gameChargeLimit() {
        return config.current()
                .map(
                        s ->
                                s.get(
                                        ActiveConfig.scalarKey(
                                                "protection/nukeExplosionPowerLimit", Float.class)))
                .orElse(60F);
    }

    static float explosionLimit() {
        return config.current()
                .map(
                        s ->
                                s.get(
                                        ActiveConfig.scalarKey(
                                                "protection/reactorExplosionPowerLimit",
                                                Float.class)))
                .orElse(45F);
    }

    static List<String> recyclerBlacklist() {
        return config == null
                ? RecyclerRules.DEFAULT_BLACKLIST
                : config.current()
                        .map(s -> s.get(RecyclerRules.BLACKLIST))
                        .orElse(RecyclerRules.DEFAULT_BLACKLIST);
    }

    static List<String> recyclerWhitelist() {
        return config == null
                ? List.of()
                : config.current().map(s -> s.get(RecyclerRules.WHITELIST)).orElse(List.of());
    }

    static boolean sun(ServerLevel world, BlockPos pos) {
        return world.dimensionType().hasSkyLight()
                && world.getSkyDarken() < 4
                && world.canSeeSky(pos.above())
                && !world.isRainingAt(pos.above());
    }
}
