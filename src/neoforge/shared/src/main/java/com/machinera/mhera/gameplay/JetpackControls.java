package com.machinera.mhera.gameplay;

import com.machinera.mhera.equipment.JetpackClient;
import com.machinera.mhera.equipment.JetpackFlight;
import com.machinera.mhera.equipment.JetpackFrame;
import com.machinera.mhera.platform.NeoForgeVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** NeoForge key and motion payloads; the server decides every flight step. */
final class JetpackControls {
    static void install(IEventBus modBus, IEventBus gameBus, Dist side) {
        var controls =
                new JetpackFlight(
                        (player, frame) -> PacketDistributor.sendToPlayer(player, new Step(frame)),
                        NativeGameplay::overlay,
                        NativeGameplay::jetpackImpact);
        modBus.addListener(
                RegisterPayloadHandlersEvent.class,
                event -> {
                    var registrar = event.registrar("4");
                    registrar.playToServer(
                            Input.TYPE,
                            Input.CODEC,
                            (input, ctx) -> {
                                if (ctx.player() instanceof ServerPlayer player)
                                    controls.accept(player, input.keys());
                            });
                    NativeGameplay.registerFlightStep(registrar);
                });
        gameBus.addListener(
                PlayerTickEvent.Post.class,
                event -> {
                    if (event.getEntity() instanceof ServerPlayer player)
                        controls.tick(player, (ServerLevel) player.level());
                });
        gameBus.addListener(
                LivingJumpEvent.class,
                event -> {
                    if (event.getEntity() instanceof ServerPlayer player) controls.jump(player);
                });
        if (side == Dist.CLIENT) Client.install(modBus, gameBus);
    }

    private record Input(int keys) implements CustomPacketPayload {
        static final Type<Input> TYPE = NativeGameplay.packetType("jetpack_input");
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC =
                StreamCodec.of(
                        (out, payload) -> out.writeByte(payload.keys()),
                        in -> new Input(in.readUnsignedByte()));

        @Override
        public Type<Input> type() {
            return TYPE;
        }
    }

    record Step(JetpackFrame frame) implements CustomPacketPayload {
        static final Type<Step> TYPE = NativeGameplay.packetType("jetpack_step");
        static final StreamCodec<RegistryFriendlyByteBuf, Step> CODEC =
                StreamCodec.of(
                        (out, payload) -> payload.frame().write(out),
                        in -> new Step(JetpackFrame.read(in)));

        @Override
        public Type<Step> type() {
            return TYPE;
        }
    }

    private static final class Client {
        static void install(IEventBus modBus, IEventBus gameBus) {
            var mode = NeoForgeVersion.Client.jetpackKey();
            var boost = NeoForgeVersion.Client.gameplayKey("key.mhera.quantum_boost");
            var client = new JetpackClient(mode, boost);
            NativeGameplay.installFlightClient(modBus);
            modBus.addListener(
                    RegisterKeyMappingsEvent.class,
                    event -> {
                        event.register(mode);
                        event.register(boost);
                    });
            gameBus.addListener(
                    ClientTickEvent.Post.class,
                    event -> {
                        var connection = Minecraft.getInstance().getConnection();
                        client.tick(
                                connection == null || !connection.hasChannel(new Input(0))
                                        ? null
                                        : keys -> connection.send(new Input(keys)),
                                Minecraft.getInstance().player != null
                                        && Minecraft.getInstance().player.onGround());
                    });
        }
    }
}
