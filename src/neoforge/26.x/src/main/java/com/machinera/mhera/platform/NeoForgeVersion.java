package com.machinera.mhera.platform;

import com.machinera.mhera.machine.NeoForgeMachineBlockEntity;
import com.machinera.mhera.network.EchoProtocol;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.Codec;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;

/** Bindings to host APIs that differ across the supported NeoForge versions. */
public final class NeoForgeVersion {
    private NeoForgeVersion() {}

    /** Adds an old registry key for content whose namespace changed. */
    public static void addAlias(
            net.neoforged.neoforge.registries.DeferredRegister<?> registry,
            String oldId,
            String newId) {
        registry.addAlias(Identifier.parse(oldId), Identifier.parse(newId));
    }

    /** Looks up a stack's smelting fuel value using this game's active fuel API. */
    public static int furnaceBurnTime(ItemStack stack, Level level) {
        return stack.getBurnTime(RecipeType.SMELTING, level.fuelValues());
    }

    /** Connects a machine's portable save format to the native block entity load and save hooks. */
    public abstract static class MachineEntity<S> extends NeoForgeMachineBlockEntity {
        private final SavedState<S> format;

        /** Constructs a persistent host for one type of machine snapshot. */
        protected MachineEntity(
                BlockEntityType<?> type, BlockPos pos, BlockState state, SavedState<S> format) {
            super(type, pos, state);
            this.format = format;
        }

        /** Captures the machine's current persistent state. */
        protected abstract S savedState();

        /** Adopts the complete snapshot read from the native save. */
        protected abstract void restoreState(S snapshot);

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.store(format.key(), format.codec(), savedState());
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            restoreState(format.decode(input.read(format.key(), Codec.PASSTHROUGH), getBlockPos()));
        }
    }

    static boolean canReload(CommandSourceStack source) {
        return Commands.LEVEL_GAMEMASTERS.check(source.permissions());
    }

    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String fullId) {
        return new CustomPacketPayload.Type<>(Identifier.parse(fullId));
    }

    /** {@return the namespaced identifier of the level's dimension} */
    public static String dimension(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    /** Resolves a registered {@link net.minecraft.sounds.SoundEvent} by full {@code ns:path} ID. */
    public static net.minecraft.sounds.SoundEvent soundEvent(String fullId) {
        var key = Identifier.tryParse(fullId);
        return key == null
                ? null
                : net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT
                        .getOptional(key)
                        .orElse(null);
    }

    static void installPayloadRegistration(
            IEventBus modBus, Dist side, Supplier<NeoForgeNetwork.Bindings> bindings) {
        modBus.addListener(
                RegisterPayloadHandlersEvent.class,
                event -> {
                    var registrar =
                            event.registrar(EchoProtocol.VERSION).executesOn(HandlerThread.MAIN);
                    var packets = bindings.get();
                    for (var packet : packets.serverbound()) {
                        registrar.playToServer(packet.type(), packet.codec(), packet.handler());
                    }
                    for (var packet : packets.clientbound()) {
                        registrar.playToClient(packet.type(), packet.codec());
                    }
                });
        if (side == Dist.CLIENT) {
            Client.installPayloadReceivers(modBus, bindings);
        }
    }

    /** Host bindings used by the physical client after side selection. */
    public static final class Client {
        private static final KeyMapping.Category CATEGORY =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mhera", "general"));

        private Client() {}

        /** The legacy binding name keeps existing player overrides. */
        public static KeyMapping jetpackKey() {
            return new KeyMapping(
                    "key.mhera.jetpack_hover",
                    KeyConflictContext.IN_GAME,
                    InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_G),
                    CATEGORY);
        }

        private static void installPayloadReceivers(
                IEventBus modBus, Supplier<NeoForgeNetwork.Bindings> bindings) {
            modBus.addListener(
                    RegisterClientPayloadHandlersEvent.class,
                    event -> {
                        for (var packet : bindings.get().clientbound()) {
                            event.register(packet.type(), HandlerThread.MAIN, packet.handler());
                        }
                    });
        }

        /** {@return an unbound key mapping active in gameplay} */
        public static KeyMapping gameplayKey(String translationKey) {
            return new KeyMapping(
                    translationKey, KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, CATEGORY);
        }

        /** Returns the namespaced event ID of a sound being played locally. */
        public static Identifier soundId(SoundInstance sound) {
            return sound.getIdentifier();
        }

        /** Displays a local action bar message without sending a packet. */
        public static void overlay(LocalPlayer player, Component message) {
            player.sendOverlayMessage(message);
        }

        /** Opens the named resource from the currently selected client resource packs. */
        public static BufferedReader openResource(ResourceManager manager, String resourceId)
                throws IOException {
            return manager.openAsReader(Identifier.parse(resourceId));
        }

        /** Registers a named reload listener in this version's client setup window. */
        public static void registerReload(
                IEventBus modBus, String listenerId, PreparableReloadListener listener) {
            var id = Identifier.parse(listenerId);
            modBus.addListener(
                    AddClientReloadListenersEvent.class, event -> event.addListener(id, listener));
        }
    }
}
