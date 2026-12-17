package com.machinera.mhera.fluids;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client-side rendering of the authored sprites with the fluid tint. */
final class FluidAppearance {
    private FluidAppearance() {}

    static void install(IEventBus bus) {
        bus.addListener(
                FMLClientSetupEvent.class,
                event ->
                        event.enqueueWork(
                                () -> {
                                    for (var family : FluidContent.FAMILIES) {
                                        if (!family.spec.path().equals("ethanol")) continue;
                                        ItemBlockRenderTypes.setRenderLayer(
                                                family.source.get(), RenderType.translucent());
                                        ItemBlockRenderTypes.setRenderLayer(
                                                family.flow.get(), RenderType.translucent());
                                    }
                                }));
        bus.addListener(
                RegisterClientExtensionsEvent.class,
                event -> {
                    for (var family : FluidContent.FAMILIES)
                        event.registerFluidType(
                                new IClientFluidTypeExtensions() {
                                    @Override
                                    public ResourceLocation getStillTexture() {
                                        return ResourceLocation.fromNamespaceAndPath(
                                                "mhera", family.spec.still());
                                    }

                                    @Override
                                    public ResourceLocation getFlowingTexture() {
                                        return ResourceLocation.fromNamespaceAndPath(
                                                "mhera", family.spec.flow());
                                    }

                                    @Override
                                    public int getTintColor() {
                                        return family.spec.argb();
                                    }
                                },
                                family.type.get());
                });
    }
}
