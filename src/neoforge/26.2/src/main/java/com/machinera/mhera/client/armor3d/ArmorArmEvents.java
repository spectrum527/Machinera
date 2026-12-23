package com.machinera.mhera.client.armor3d;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;

/** Client-only adapter for the first-person arm event. */
@EventBusSubscriber(modid = "mhera", value = Dist.CLIENT)
public final class ArmorArmEvents {
    private ArmorArmEvents() {}

    /** Leave the original arm visible if its armor resources are unavailable. */
    @SubscribeEvent
    public static void arm(RenderArmEvent<?> event) {
        if (PackRenderLayer.arm(
                event.getAvatar(),
                event.getArm(),
                event.getPoseStack(),
                event.getSubmitNodeCollector(),
                event.getLightCoords())) event.setCanceled(true);
    }
}
