package com.machinera.mhera.client.armor3d;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** mhera 純原版零依賴 3D 護甲、背包與工具渲染橋（無需 GeckoLib、不註冊任何假物品）。 */
public final class MheraArmor3dEvents {
    public static final String MOD_ID = "mhera";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    public static final String[] NANO_ITEM_PATHS = {
        "nano_helmet", "nano_chestplate", "nano_leggings", "nano_boots"
    };

    public static final String[] QUANTUM_ITEM_PATHS = {
        "quantum_helmet", "quantum_chestplate", "quantum_leggings", "quantum_boots"
    };

    public static final String[] HAZMAT_ITEM_PATHS = {
        "hazmat_helmet", "hazmat_chestplate", "hazmat_leggings", "rubber_boots"
    };

    private MheraArmor3dEvents() {}

    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static final class ClientEvents {
        private ClientEvents() {}

        @SubscribeEvent
        public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(
                    (ResourceManagerReloadListener)
                            resourceManager -> VanillaGeoModel.clearCache());
        }

        @SubscribeEvent
        public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
            registerSet(
                    event, NANO_ITEM_PATHS, new NanoArmorExtensions(NanoArmorRenderer::createNano));
            registerSet(
                    event,
                    QUANTUM_ITEM_PATHS,
                    new NanoArmorExtensions(NanoArmorRenderer::createQuantum));
            registerSet(
                    event,
                    HAZMAT_ITEM_PATHS,
                    new NanoArmorExtensions(NanoArmorRenderer::createHazmat));
            registerSet(
                    event,
                    new String[] {"batpack"},
                    new NanoArmorExtensions(() -> NanoArmorRenderer.createPack("batpack")));
            registerSet(
                    event,
                    new String[] {"advanced_batpack"},
                    new NanoArmorExtensions(
                            () -> NanoArmorRenderer.createPack("advanced_batpack")));
            registerSet(
                    event,
                    new String[] {"energy_pack"},
                    new NanoArmorExtensions(() -> NanoArmorRenderer.createPack("energy_pack")));
            registerSet(
                    event,
                    new String[] {"cf_pack"},
                    new NanoArmorExtensions(() -> NanoArmorRenderer.createPack("cf_pack")));
            registerSet(
                    event,
                    new String[] {"jetpack"},
                    new NanoArmorExtensions(() -> NanoArmorRenderer.createPack("jetpack")));
            registerSet(
                    event,
                    new String[] {"electric_jetpack"},
                    new NanoArmorExtensions(
                            () -> NanoArmorRenderer.createPack("electric_jetpack")));
            registerSet(
                    event,
                    new String[] {"solar_helmet"},
                    new NanoArmorExtensions(() -> NanoArmorRenderer.createExtra("solar_helmet")));
            registerSet(
                    event,
                    new String[] {"alloy_chestplate"},
                    new NanoArmorExtensions(
                            () -> NanoArmorRenderer.createExtra("alloy_chestplate")));
            registerSet(
                    event,
                    new String[] {"static_boots"},
                    new NanoArmorExtensions(() -> NanoArmorRenderer.createExtra("static_boots")));
            registerSet(
                    event,
                    new String[] {"night_vision_goggles"},
                    new NanoArmorExtensions(
                            () -> NanoArmorRenderer.createExtra("night_vision_goggles")));
        }

        @SubscribeEvent
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
                    playerRenderer.addLayer(new PackRenderLayer<>(playerRenderer));
                    LOG.info("[mhera/armor3d] 已為玩家皮膚 {} 掛載純原版 3D 背包渲染層", skin);
                }
            }
            for (EntityType<?> entityType : event.getEntityTypes()) {
                EntityRenderer<?> renderer = event.getRenderer((EntityType) entityType);
                if (renderer instanceof LivingEntityRenderer<?, ?> livingRenderer
                        && livingRenderer.getModel() instanceof HumanoidModel<?>) {
                    addPackLayerUnchecked(livingRenderer);
                }
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static void addPackLayerUnchecked(LivingEntityRenderer<?, ?> renderer) {
            ((LivingEntityRenderer<LivingEntity, HumanoidModel<LivingEntity>>) renderer)
                    .addLayer(
                            new PackRenderLayer<>(
                                    (LivingEntityRenderer<
                                                    LivingEntity, HumanoidModel<LivingEntity>>)
                                            renderer));
        }

        private static void registerSet(
                RegisterClientExtensionsEvent event, String[] paths, NanoArmorExtensions ext) {
            for (String path : paths) {
                final ResourceLocation id = ResourceLocation.fromNamespaceAndPath("mhera", path);
                final Item item = BuiltInRegistries.ITEM.get(id);
                if (item == null || item == Items.AIR) {
                    LOG.warn("[mhera/armor3d] 未找到物品 {}，跳過", id);
                    continue;
                }
                event.registerItem(ext, item);
                LOG.info("[mhera/armor3d] 已接管 {} 的純原版 3D 渲染", id);
            }
        }
    }
}
