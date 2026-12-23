package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * 純原版非 ArmorItem 背包、特殊裝備與 Curios 背部飾品欄 3D 渲染層（無 GeckoLib/Curios 硬依賴）： -
 * 胸甲欄穿戴：完整渲染工業重工版戰術背心＋護臂＋背部模組（支援玩家與盔甲座） - Curios 背部飾品欄穿戴： * 配納米胸甲：自動切換為專屬「特戰 H
 * 型中空貼背模組」（直露納米脊椎核心＋槍灰外殼＋各自專屬分段光色） * 配量子胸甲：自動切換為專屬「機甲 V 型外展推進／電容模組」（直露量子青藍核心＋白陶瓷外殼＋僅裝鞘翅時展開二段導流副翼） *
 * 配其他胸甲／空身：渲染工業原色背部模組並自動貼合背板
 */
public class PackRenderLayer<T extends LivingEntity, M extends HumanoidModel<T>>
        extends RenderLayer<T, M> {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final ResourceLocation NANO_CHESTPLATE =
            ResourceLocation.fromNamespaceAndPath("mhera", "nano_chestplate");
    private static final ResourceLocation QUANTUM_CHESTPLATE =
            ResourceLocation.fromNamespaceAndPath("mhera", "quantum_chestplate");
    private static final ResourceLocation HAZMAT_CHESTPLATE =
            ResourceLocation.fromNamespaceAndPath("mhera", "hazmat_chestplate");

    private static final Map<ResourceLocation, Supplier<NanoArmorRenderer>> FACTORIES =
            new HashMap<>();
    private static final Map<ResourceLocation, Supplier<NanoArmorRenderer>> NANO_SUIT_FACTORIES =
            new HashMap<>();
    private static final Map<ResourceLocation, Supplier<NanoArmorRenderer>> QUANTUM_SUIT_FACTORIES =
            new HashMap<>();
    private static final Set<ResourceLocation> BACK_PACK_IDS = new HashSet<>();

    private static final Map<ResourceLocation, NanoArmorRenderer> RENDERERS = new HashMap<>();
    private static final Map<ResourceLocation, NanoArmorRenderer> NANO_SUIT_RENDERERS =
            new HashMap<>();
    private static final Map<ResourceLocation, NanoArmorRenderer> QUANTUM_SUIT_RENDERERS =
            new HashMap<>();

    static {
        registerSuitPack("batpack");
        registerSuitPack("advanced_batpack");
        registerSuitPack("energy_pack");
        registerSuitPack("jetpack");
        registerSuitPack("electric_jetpack");

        // cf_pack 僅胸甲欄使用，也保留在 FACTORIES 中
        ResourceLocation cfId = ResourceLocation.fromNamespaceAndPath("mhera", "cf_pack");
        FACTORIES.put(cfId, () -> NanoArmorRenderer.createPack("cf_pack"));
        BACK_PACK_IDS.add(cfId);

        registerExtra("solar_helmet");
        registerExtra("alloy_chestplate");
        registerExtra("static_boots");
        registerExtra("night_vision_goggles");
    }

    private static void registerSuitPack(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("mhera", path);
        FACTORIES.put(id, () -> NanoArmorRenderer.createPack(path));
        NANO_SUIT_FACTORIES.put(id, () -> NanoArmorRenderer.createSuitBackPack("nano", path));
        QUANTUM_SUIT_FACTORIES.put(id, () -> NanoArmorRenderer.createSuitBackPack("quantum", path));
        BACK_PACK_IDS.add(id);
    }

    private static void registerExtra(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("mhera", path);
        FACTORIES.put(id, () -> NanoArmorRenderer.createExtra(path));
    }

    private static boolean isBackPack(ItemStack stack) {
        return !stack.isEmpty()
                && BACK_PACK_IDS.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public PackRenderLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch) {
        boolean wearingChestPack = false;

        // 1. 檢查原版四個裝備欄中的非 ArmorItem 裝備（玩家與盔甲座皆支援）
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty() || stack.getItem() instanceof ArmorItem) {
                continue;
            }
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            Supplier<NanoArmorRenderer> factory = FACTORIES.get(key);
            if (factory == null) {
                continue;
            }
            if (slot == EquipmentSlot.CHEST && BACK_PACK_IDS.contains(key)) {
                wearingChestPack = true;
            }
            NanoArmorRenderer renderer = RENDERERS.computeIfAbsent(key, k -> factory.get());
            renderer.renderPackOnEntity(
                    poseStack,
                    bufferSource,
                    packedLight,
                    entity,
                    stack,
                    slot,
                    this.getParentModel(),
                    partialTick);
        }

        // 2. 檢查 Curios 背部飾品欄（back）並依胸甲動態切換專屬幾何與套裝塗裝
        if (!wearingChestPack) {
            ItemStack curioPack =
                    CuriosPackCompat.findVisibleBackPack(entity, PackRenderLayer::isBackPack);
            if (!curioPack.isEmpty()) {
                ResourceLocation packKey = BuiltInRegistries.ITEM.getKey(curioPack.getItem());
                ItemStack chestStack = entity.getItemBySlot(EquipmentSlot.CHEST);
                ResourceLocation chestKey =
                        chestStack.isEmpty()
                                ? null
                                : BuiltInRegistries.ITEM.getKey(chestStack.getItem());

                if (NANO_CHESTPLATE.equals(chestKey) && NANO_SUIT_FACTORIES.containsKey(packKey)) {
                    // 納米套專屬：特戰 H 型中空貼背模組（直露納米脊椎核心，零額外偏移）
                    NanoArmorRenderer renderer =
                            NANO_SUIT_RENDERERS.computeIfAbsent(
                                    packKey, k -> NANO_SUIT_FACTORIES.get(k).get());
                    renderer.renderBackModuleOnEntity(
                            poseStack,
                            bufferSource,
                            packedLight,
                            entity,
                            curioPack,
                            this.getParentModel(),
                            0.0F,
                            null,
                            null,
                            false);
                } else if (QUANTUM_CHESTPLATE.equals(chestKey)
                        && QUANTUM_SUIT_FACTORIES.containsKey(packKey)) {
                    // 量子套專屬：機甲 V 型中空外展模組（直露量子反應爐；僅在同時裝備鞘翅或滑翔時展開二段導流副翼）
                    NanoArmorRenderer renderer =
                            QUANTUM_SUIT_RENDERERS.computeIfAbsent(
                                    packKey, k -> QUANTUM_SUIT_FACTORIES.get(k).get());
                    boolean showAeroWings =
                            entity.isFallFlying() || CuriosPackCompat.hasVisibleElytra(entity);
                    renderer.renderBackModuleOnEntity(
                            poseStack,
                            bufferSource,
                            packedLight,
                            entity,
                            curioPack,
                            this.getParentModel(),
                            0.0F,
                            null,
                            null,
                            showAeroWings);
                } else {
                    Supplier<NanoArmorRenderer> factory = FACTORIES.get(packKey);
                    if (factory != null) {
                        NanoArmorRenderer renderer =
                                RENDERERS.computeIfAbsent(packKey, k -> factory.get());
                        float offsetZPx =
                                HAZMAT_CHESTPLATE.equals(chestKey)
                                        ? 2.0F
                                        : (!chestStack.isEmpty() ? 0.85F : -0.35F);
                        renderer.renderBackModuleOnEntity(
                                poseStack,
                                bufferSource,
                                packedLight,
                                entity,
                                curioPack,
                                this.getParentModel(),
                                offsetZPx,
                                null,
                                null,
                                false);
                    }
                }
            }
        }
    }
}
