package com.machinera.mhera.gameplay;

import com.machinera.mhera.content.PortableEquipment;
import com.machinera.mhera.equipment.SaberHalo;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Named melee attributes and item-model binding for 1.21.1. */
final class NativeSaber {
    static final AttributeModifier ACTIVE_DAMAGE =
            new AttributeModifier(id("saber_damage"), 20, AttributeModifier.Operation.ADD_VALUE);
    static final AttributeModifier IDLE_DAMAGE =
            new AttributeModifier(id("saber_damage"), 4, AttributeModifier.Operation.ADD_VALUE);
    static final AttributeModifier SPEED =
            new AttributeModifier(id("saber_speed"), -3, AttributeModifier.Operation.ADD_VALUE);

    private NativeSaber() {}

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("mhera", name);
    }

    static final class Client {
        static void install(IEventBus bus) {
            bus.addListener(SaberRenderer::register);
            bus.addListener(
                    FMLClientSetupEvent.class,
                    (FMLClientSetupEvent event) ->
                            event.enqueueWork(
                                    () -> {
                                        for (var device :
                                                java.util.List.of(
                                                        PortableEquipment.NANO_SABER,
                                                        PortableEquipment.QUANTUM_SABER)) {
                                            ItemProperties.register(
                                                    BuiltInRegistries.ITEM.get(id(device.path)),
                                                    id("saber_active"),
                                                    (stack, world, entity, seed) ->
                                                            NeoSaber.active(stack) ? 1 : 0);
                                        }
                                        NeoForge.EVENT_BUS.addListener(
                                                EventPriority.LOWEST,
                                                (RenderLivingEvent.Pre<?, ?> e) ->
                                                        SaberHalo.begin(
                                                                e.getEntity(), e.getPoseStack()));
                                        NeoForge.EVENT_BUS.addListener(
                                                (RenderLivingEvent.Post<?, ?> e) ->
                                                        SaberHalo.end(
                                                                e.getEntity(), e.getPoseStack()));
                                    }));
        }
    }
}
