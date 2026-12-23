package com.machinera.mhera.client.armor3d;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Extract immutable meshes on the client, before 26.x queues entity drawing. */
@EventBusSubscriber(modid = "mhera", value = Dist.CLIENT)
public final class MheraArmor3dEvents {
    static final ContextKey<List<ArmorVisuals.Draw>> GEAR =
            new ContextKey<>(ArmorPlatform.id("worn_gear"));

    private MheraArmor3dEvents() {}

    /** Rebuild the equipment snapshot when resource packs change. */
    @SubscribeEvent
    public static void reload(AddClientReloadListenersEvent event) {
        event.addListener(
                ArmorPlatform.id("armor_models"),
                (ResourceManagerReloadListener) ArmorVisuals::reload);
    }

    /**
     * Install layers with independent pose models for standard and slim players and both stand
     * sizes.
     */
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers event) {
        var models = event.getEntityModels();
        for (var skin : event.getSkins()) {
            var renderer = event.getPlayerRenderer(skin);
            if (renderer == null) continue;
            boolean slim = skin == PlayerModelType.SLIM;
            var pose =
                    new PlayerModel(
                            models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER),
                            slim);
            renderer.addLayer(new PackRenderLayer<>(renderer, pose, pose));
        }
        for (var type : event.getEntityTypes()) {
            if (!(event.getRenderer(type) instanceof ArmorStandRenderer stand)) continue;
            stand.addLayer(
                    new PackRenderLayer<>(
                            stand,
                            new ArmorStandArmorModel(models.bakeLayer(ModelLayers.ARMOR_STAND)),
                            new ArmorStandArmorModel(
                                    models.bakeLayer(ModelLayers.ARMOR_STAND_SMALL))));
        }
    }

    /** Do not replace equipment on mannequins or unrelated humanoid renderers. */
    @SubscribeEvent
    public static void modifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(
                new AvatarRenderStateModifier() {
                    @Override
                    public <T extends Avatar & ClientAvatarEntity> void accept(
                            T avatar, AvatarRenderState state) {
                        if (avatar instanceof AbstractClientPlayer player && !state.isSpectator)
                            extract(player, state);
                    }
                });
        event.registerEntityModifier(ArmorStandRenderer.class, MheraArmor3dEvents::extract);
    }

    private static void extract(LivingEntity entity, HumanoidRenderState state) {
        var gear = new ArrayList<ArmorVisuals.Draw>();
        for (var slot : ArmorVisuals.SLOTS) {
            var draw = ArmorVisuals.worn(entity.getItemBySlot(slot), slot);
            if (draw == null) continue;
            gear.add(draw);
            // Only suppress the vanilla equipment pass for a complete replacement.
            switch (slot) {
                case HEAD -> state.headEquipment = ItemStack.EMPTY;
                case CHEST -> state.chestEquipment = ItemStack.EMPTY;
                case LEGS -> state.legsEquipment = ItemStack.EMPTY;
                case FEET -> state.feetEquipment = ItemStack.EMPTY;
                default -> {}
            }
        }
        var back = ArmorVisuals.back(entity);
        if (back != null) gear.add(back);
        state.setRenderData(GEAR, List.copyOf(gear));
    }
}
