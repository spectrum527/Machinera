package com.machinera.mhera.client.armor3d;

import com.machinera.mhera.equipment.ArmorEffects;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Installs gear layers only on the two vanilla humanoid renderer families we support. */
@EventBusSubscriber(modid = "mhera", value = Dist.CLIENT)
public final class MheraArmor3dEvents {
    private MheraArmor3dEvents() {}

    /** Rebuild compiled meshes when resource packs change. */
    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) ArmorVisuals::reload);
    }

    /** Share one stateless extension among the registered armor items. */
    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        var extensions = new NanoArmorExtensions();
        for (var piece : ArmorEffects.PIECES) {
            var item = BuiltInRegistries.ITEM.get(ArmorPlatform.id(piece.path()));
            if (item != Items.AIR) event.registerItem(extensions, item);
        }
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
