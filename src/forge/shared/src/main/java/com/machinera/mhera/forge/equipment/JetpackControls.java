package com.machinera.mhera.forge.equipment;

import com.machinera.mhera.equipment.JetpackClient;
import com.machinera.mhera.equipment.JetpackFlight;
import com.machinera.mhera.equipment.JetpackFrame;
import com.machinera.mhera.forge.ForgeVersion;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.lwjgl.glfw.GLFW;

/** Forge event adapters. The pilot state and movement rules are shared by all five targets. */
final class JetpackControls {
    private record Input(int keys) {}

    static void install(IEventBus modBus, IEventBus gameBus) {
        var channel =
                NetworkRegistry.newSimpleChannel(
                        new ResourceLocation("mhera", "jetpack_input"),
                        () -> "4",
                        "4"::equals,
                        "4"::equals);
        var controls =
                new JetpackFlight(
                        (player, frame) ->
                                channel.send(PacketDistributor.PLAYER.with(() -> player), frame),
                        (player, message) -> player.displayClientMessage(message, true),
                        ForgeVersion::jetpackImpact);
        channel.messageBuilder(Input.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((input, buffer) -> buffer.writeByte(input.keys()))
                .decoder(buffer -> new Input(buffer.readUnsignedByte()))
                .consumerMainThread(
                        (input, context) -> {
                            var player = context.get().getSender();
                            if (player != null) controls.accept(player, input.keys());
                        })
                .add();
        channel.messageBuilder(JetpackFrame.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(JetpackFrame::write)
                .decoder(JetpackFrame::read)
                .consumerMainThread((frame, context) -> JetpackClient.receive(frame))
                .add();
        gameBus.addListener(
                (TickEvent.PlayerTickEvent event) -> {
                    if (event.phase == TickEvent.Phase.END
                            && event.player instanceof ServerPlayer player)
                        controls.tick(player, ForgeVersion.serverLevel(player));
                });
        gameBus.addListener(
                (LivingJumpEvent event) -> {
                    if (event.getEntity() instanceof ServerPlayer player) controls.jump(player);
                });
        if (FMLEnvironment.dist == Dist.CLIENT) Client.install(modBus, gameBus, channel);
    }

    private static final class Client {
        static void install(IEventBus modBus, IEventBus gameBus, SimpleChannel channel) {
            var mode =
                    new KeyMapping(
                            "key.mhera.jetpack_hover", GLFW.GLFW_KEY_G, "key.categories.mhera");
            var boost =
                    new KeyMapping(
                            "key.mhera.quantum_boost",
                            InputConstants.UNKNOWN.getValue(),
                            "key.categories.mhera");
            var client = new JetpackClient(mode, boost);
            modBus.addListener(
                    (RegisterKeyMappingsEvent event) -> {
                        event.register(mode);
                        event.register(boost);
                    });
            gameBus.addListener(
                    (TickEvent.ClientTickEvent event) -> {
                        if (event.phase == TickEvent.Phase.END)
                            client.tick(
                                    Minecraft.getInstance().getConnection() == null
                                            ? null
                                            : keys -> channel.sendToServer(new Input(keys)),
                                    Minecraft.getInstance().player != null
                                            && ForgeVersion.onGround(
                                                    Minecraft.getInstance().player));
                    });
            gameBus.addListener(
                    (RenderGuiEvent.Post event) -> ForgeVersion.Client.jetpackHud(event));
        }
    }
}
