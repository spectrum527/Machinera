package com.machinera.mhera.audio;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Controls machine audio on this client, independently of the current world or server. */
public final class ClientMachineAudio {
    /** Translation key for the optional gameplay shortcut. */
    public static final String TOGGLE_KEY = "key.mhera.toggle_machine_sounds";

    static final String OPTION = "mhera.configuration.machineSounds";
    static final String COMMENT = "Play machine and generator sounds on this client.";
    private static final Map<BlockPos, Loop> PLAYING = new HashMap<>();
    // Short cues have no tick callback. The sound engine owns their lifetime.
    private static final Set<SoundInstance> CUES = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean enabled = true;
    private static Level current;

    private ClientMachineAudio() {}

    static void install() {
        IndustrialSounds.install(ClientMachineAudio::update);
    }

    /** Applies loader configuration changes on the client thread, once per tick. */
    public static void refresh() {
        boolean next = MachineSoundConfig.enabled();
        if (enabled == next) return;
        enabled = next;
        if (!enabled) {
            var manager = Minecraft.getInstance().getSoundManager();
            PLAYING.values().forEach(manager::stop);
            CUES.forEach(manager::stop);
            CUES.clear();
            clearLoops();
        }
    }

    /** Toggles the local preference and returns the translated action bar message. */
    public static Component toggle() {
        MachineSoundConfig.setEnabled(!MachineSoundConfig.enabled());
        refresh();
        return Component.translatable(
                enabled ? "message.mhera.machine_sounds_on" : "message.mhera.machine_sounds_off");
    }

    static boolean suppress(SoundInstance sound, String namespace, String path) {
        if (sound instanceof Loop) return !enabled;
        if (sound.getSource() != SoundSource.BLOCKS
                || !"mhera".equals(namespace)
                || !(path.startsWith("machine.") || path.startsWith("generator."))) return false;
        if (!enabled) return true;
        CUES.add(sound);
        return false;
    }

    static void unload(Level level) {
        if (current == level) clearLoops();
    }

    private static void clearLoops() {
        PLAYING.values().forEach(Loop::finish);
        PLAYING.clear();
        current = null;
    }

    private static boolean active(BlockState state) {
        var p = state.getBlock().getStateDefinition().getProperty("active");
        return p instanceof BooleanProperty b && state.getValue(b);
    }

    private static void update(Level level, BlockPos pos, BlockState state) {
        if (!enabled) return;
        if (level != current && current != null) clearLoops();
        if (!active(state) || PLAYING.containsKey(pos)) return;
        var player = Minecraft.getInstance().player;
        if (player == null
                || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)
                        > 32 * 32) return;
        String path = IndustrialSounds.loop(SoundPlatform.blockId(state));
        if (path != null) {
            var sound = SoundPlatform.event(path);
            if (sound == null) return;
            current = level;
            var loop = new Loop(level, pos.immutable(), state, sound);
            PLAYING.put(pos.immutable(), loop);
            Minecraft.getInstance().getSoundManager().play(loop);
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        final Level world;
        final BlockPos pos;
        final BlockState initial;

        Loop(Level world, BlockPos pos, BlockState state, net.minecraft.sounds.SoundEvent sound) {
            super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.world = world;
            this.pos = pos;
            this.initial = state;
            x = pos.getX() + 0.5;
            y = pos.getY() + 0.5;
            z = pos.getZ() + 0.5;
            volume = .44F;
            looping = true;
        }

        void finish() {
            stop();
        }

        @Override
        public void tick() {
            var client = Minecraft.getInstance();
            if (client.level != world
                    || client.player == null
                    || client.player.distanceToSqr(x, y, z) > 36 * 36
                    || !world.hasChunkAt(pos)) {
                finish();
                PLAYING.remove(pos, this);
                if (PLAYING.isEmpty()) current = null;
                return;
            }
            var now = world.getBlockState(pos);
            if (!now.is(initial.getBlock()) || !active(now)) {
                finish();
                PLAYING.remove(pos, this);
                if (PLAYING.isEmpty()) current = null;
            }
        }
    }
}
