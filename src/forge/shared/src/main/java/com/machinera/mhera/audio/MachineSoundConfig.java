package com.machinera.mhera.audio;

import com.machinera.mhera.client.HudCorner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.SimpleOptionsSubScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Forge client configuration and sound hooks, loaded only on the physical client. */
public final class MachineSoundConfig {
    private static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue ENABLED;
    private static final ForgeConfigSpec.EnumValue<HudCorner> JETPACK_HUD;

    static {
        var builder = new ForgeConfigSpec.Builder();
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
    public static void install(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.CLIENT, SPEC);
        context.registerExtensionPoint(
                ConfigScreenFactory.class,
                () -> new ConfigScreenFactory(MachineSoundConfig::screen));
        MinecraftForge.EVENT_BUS.addListener(
                (PlaySoundEvent event) -> {
                    var sound = event.getSound();
                    if (sound == null) return;
                    var id = sound.getLocation();
                    if (ClientMachineAudio.suppress(sound, id.getNamespace(), id.getPath())) {
                        event.setSound(null);
                    }
                });
    }

    private static Screen screen(Minecraft client, Screen parent) {
        var tooltip = Component.translatable(ClientMachineAudio.OPTION + ".tooltip");
        var sounds =
                OptionInstance.createBoolean(
                        ClientMachineAudio.OPTION,
                        OptionInstance.cachedConstantTooltip(tooltip),
                        enabled(),
                        MachineSoundConfig::setEnabled);
        var hud =
                new OptionInstance<>(
                        HudCorner.OPTION + ".short",
                        OptionInstance.cachedConstantTooltip(
                                Component.translatable(HudCorner.OPTION + ".tooltip")),
                        (caption, corner) -> corner.getTranslatedName(),
                        new OptionInstance.Enum<>(
                                java.util.List.of(HudCorner.values()),
                                com.mojang.serialization.Codec.STRING.xmap(
                                        HudCorner::valueOf, HudCorner::name)),
                        jetpackHudPosition(),
                        corner -> {
                            JETPACK_HUD.set(corner);
                            JETPACK_HUD.save();
                        });
        return new SimpleOptionsSubScreen(
                parent,
                client.options,
                Component.translatable("mhera.configuration.title"),
                new OptionInstance<?>[] {sounds, hud}) {};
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
