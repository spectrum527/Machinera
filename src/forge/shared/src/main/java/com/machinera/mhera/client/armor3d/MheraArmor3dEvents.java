package com.machinera.mhera.client.armor3d;

import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Installs gear layers only on the two vanilla humanoid renderer families we support. */
@EventBusSubscriber(modid = "mhera", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class MheraArmor3dEvents {
    private MheraArmor3dEvents() {}

    /** Rebuild compiled meshes when resource packs change. */
    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) ArmorVisuals::reload);
    }

    /** Add pack and glow passes to vanilla players and armor stands. */
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer player)
                player.addLayer(new PackRenderLayer<>(player));
        }
        if (event.getRenderer(EntityType.ARMOR_STAND) instanceof ArmorStandRenderer stand)
            stand.addLayer(new PackRenderLayer<>(stand));
    }

    /** Forge dispatches arm events on the game bus. */
    @EventBusSubscriber(modid = "mhera", value = Dist.CLIENT)
    public static final class Arms {
        private Arms() {}

        /** Cancel the vanilla arm only after a complete replacement draw. */
        @SubscribeEvent
        public static void arm(RenderArmEvent event) {
            if (NanoArmorRenderer.arm(
                    event.getPlayer(),
                    event.getArm(),
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    event.getPackedLight())) event.setCanceled(true);
        }
    }
}
