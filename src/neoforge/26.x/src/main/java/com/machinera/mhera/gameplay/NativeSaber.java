package com.machinera.mhera.gameplay;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.IEventBus;

/** Named melee attributes for 26.x. */
final class NativeSaber {
    static final AttributeModifier ACTIVE_DAMAGE =
            new AttributeModifier(
                    Identifier.fromNamespaceAndPath("mhera", "saber_damage"),
                    20,
                    AttributeModifier.Operation.ADD_VALUE);
    static final AttributeModifier IDLE_DAMAGE =
            new AttributeModifier(
                    Identifier.fromNamespaceAndPath("mhera", "saber_damage"),
                    4,
                    AttributeModifier.Operation.ADD_VALUE);
    static final AttributeModifier SPEED =
            new AttributeModifier(
                    Identifier.fromNamespaceAndPath("mhera", "saber_speed"),
                    -3,
                    AttributeModifier.Operation.ADD_VALUE);

    private NativeSaber() {}

    static final class Client {
        static void install(IEventBus bus) {
            bus.addListener(
                    net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent.class,
                    SaberRenderer::register);
        }
    }
}
