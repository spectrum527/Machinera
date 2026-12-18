package com.machinera.mhera.audio;

import com.machinera.mhera.api.ExtensionRegistration;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Server-authoritative one-shot sounds and client-owned loops tied to a loaded machine position.
 */
public final class IndustrialSounds {
    interface Observer {
        void tick(Level level, BlockPos pos, BlockState state);
    }

    private static final ConcurrentHashMap<String, String> ADDON_LOOPS = new ConcurrentHashMap<>();
    private static Observer listener;

    private IndustrialSounds() {}

    static void install(Observer observer) {
        listener = observer;
    }

    /**
     * Registers a looping machine sound for an addon block ID.
     *
     * @param blockId full namespaced block ID (bare paths default to {@code mhera:})
     * @param soundEventId sound event ID (bare paths default to {@code mhera:})
     */
    public static void registerLoop(String blockId, String soundEventId) {
        if (blockId == null || blockId.isBlank()) {
            throw new IllegalArgumentException("blockId must not be blank");
        }
        if (soundEventId == null || soundEventId.isBlank()) {
            throw new IllegalArgumentException("soundEventId must not be blank");
        }
        String normalizedBlock = blockId.contains(":") ? blockId : "mhera:" + blockId;
        ExtensionRegistration.put(ADDON_LOOPS, normalizedBlock, soundEventId);
    }

    /** Looks up the configured loop sound event ID for a full {@code ns:path} or bare block ID. */
    public static String loopForBlock(String blockId) {
        return loop(blockId);
    }

    /** Clears addon loop registrations; intended strictly for isolated unit tests. */
    public static void clearAddonLoopsForTest() {
        ADDON_LOOPS.clear();
    }

    /**
     * Plays one registered sound on all nearby clients. Unqualified paths resolve under {@code
     * mhera:}; full {@code ns:path} IDs resolve via the game's sound event registry.
     */
    public static void play(ServerLevel level, BlockPos pos, String path) {
        play(level, pos, path, 0.65F, 1F);
    }

    /** Plays one registered sound on all nearby clients with explicit volume and pitch. */
    public static void play(
            ServerLevel level, BlockPos pos, String path, float volume, float pitch) {
        SoundEvent sound = SoundPlatform.event(path);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
        }
    }

    /**
     * Reconciles an active machine's loop on the physical client. Safe to invoke from a shared
     * ticker.
     */
    public static void observe(Level level, BlockPos pos, BlockState state) {
        if (listener != null && !(level instanceof ServerLevel)) listener.tick(level, pos, state);
    }

    static String loop(String machine) {
        if (machine == null || machine.isEmpty()) {
            return null;
        }
        String normalized = machine.contains(":") ? machine : "mhera:" + machine;
        String custom = ADDON_LOOPS.get(normalized);
        if (custom != null) {
            return custom;
        }
        if (!normalized.startsWith("mhera:")) {
            return null;
        }
        String local = normalized.substring("mhera:".length());
        return switch (local) {
            case "generator" -> "generator.generator.loop";
            case "geo_generator" -> "generator.geothermal.loop";
            case "nuclear_reactor" -> "generator.nuclear.loop";
            case "water_generator", "water_kinetic_generator" -> "generator.water.loop";
            case "wind_generator", "wind_kinetic_generator" -> "generator.wind.loop";
            case "macerator" -> "machine.macerator.operate";
            case "compressor" -> "machine.compressor.operate";
            case "extractor" -> "machine.extractor.operate";
            case "electric_furnace" -> "machine.furnace.electric.loop";
            case "induction_furnace", "alloy_furnace" -> "machine.furnace.induction.loop";
            case "iron_furnace" -> "machine.furnace.iron.operate";
            case "electrolyzer", "classic_electrolyzer" -> "machine.electrolyzer.loop";
            case "canner", "classic_canner", "solid_canner", "fluid_bottler" ->
                    "machine.canner.operate";
            case "mass_fabricator", "classic_mass_fabricator", "matter_generator" ->
                    "machine.fabricator.loop";
            case "miner", "advanced_miner" -> "machine.miner.operate";
            case "recycler", "fluid_recycler" -> "machine.recycler.operate";
            case "pump" -> "machine.pump.operate";
            case "terraformer" -> "machine.terraformer.loop";
            default -> null;
        };
    }
}
