package com.machinera.mhera.audio;

import com.machinera.mhera.client.HudCorner;
import com.machinera.mhera.platform.NeoForgeVersion.Client;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client configuration and sound hooks, loaded only on the physical client. */
public final class MachineSoundConfig {
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.EnumValue<HudCorner> JETPACK_HUD;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED =
                builder.comment(ClientMachineAudio.COMMENT)
                        .translation(ClientMachineAudio.OPTION)
                        .define("machineSounds", true);
        JETPACK_HUD =
                builder.comment("Corner for the jetpack flight display on this client.")
                        .translation(HudCorner.OPTION)
                        .defineEnum("jetpackHudPosition", HudCorner.DEFAULT);
        SPEC = builder.build();
    }

    private MachineSoundConfig() {}

    /** Installs the client file, mod-list settings screen and machine cue filter. */
    public static void install(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SPEC);
        container.registerExtensionPoint(
                IConfigScreenFactory.class,
                (mod, parent) -> new ConfigurationScreen(mod, parent, ClientSettings::new));
        NeoForge.EVENT_BUS.addListener(
                PlaySoundEvent.class,
                event -> {
                    var sound = event.getSound();
                    if (sound == null) return;
                    var id = Client.soundId(sound);
                    if (ClientMachineAudio.suppress(sound, id.getNamespace(), id.getPath())) {
                        event.setSound(null);
                    }
                });
    }

    // A file watcher may reload the previous save between a button click and Done. Replay
    // only this screen's edits, leaving unrelated configuration changes intact.
    private static final class ClientSettings
            extends ConfigurationScreen.ConfigurationSectionScreen {
        private HudCorner corner;
        private Boolean sounds;

        ClientSettings(Screen parent, ModConfig.Type type, ModConfig config, Component title) {
            super(parent, type, config, title);
        }

        @Override
        protected void onChanged(String key) {
            super.onChanged(key);
            if (key.equals("jetpackHudPosition")) corner = JETPACK_HUD.get();
            if (key.equals("machineSounds")) sounds = ENABLED.get();
        }

        @Override
        public void onClose() {
            if (corner != null) JETPACK_HUD.set(corner);
            if (sounds != null) ENABLED.set(sounds);
            super.onClose();
        }
    }

    /** The local HUD corner, including during client startup before config loading. */
    public static HudCorner jetpackHudPosition() {
        return SPEC.isLoaded() ? JETPACK_HUD.get() : HudCorner.DEFAULT;
    }

    static boolean enabled() {
        return !SPEC.isLoaded() || ENABLED.get();
    }

    static void setEnabled(boolean enabled) {
        ENABLED.set(enabled);
        ENABLED.save();
    }
}
