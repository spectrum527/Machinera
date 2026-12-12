package com.machinera.mhera.audio;

import com.machinera.mhera.platform.NeoForgeVersion.Client;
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

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED =
                builder.comment(ClientMachineAudio.COMMENT)
                        .translation(ClientMachineAudio.OPTION)
                        .define("machineSounds", true);
        SPEC = builder.build();
    }

    private MachineSoundConfig() {}

    /** Installs the client file, mod-list settings screen and machine cue filter. */
    public static void install(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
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

    static boolean enabled() {
        return !SPEC.isLoaded() || ENABLED.get();
    }

    static void setEnabled(boolean enabled) {
        ENABLED.set(enabled);
        ENABLED.save();
    }
}
