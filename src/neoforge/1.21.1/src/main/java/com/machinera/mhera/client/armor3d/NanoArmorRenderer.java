package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 純原版零依賴 3D 護甲與背包渲染器（完全脫離 GeckoLib）： - 直接繼承原版 HumanoidModel - 透過 RENDERTYPE_EYES_SHADER +
 * TRANSLUCENT_TRANSPARENCY + VIEW_OFFSET_Z_LAYERING 實現真夜間自發光（相容原版與 Iris 光影） - 支援第三人稱護甲、非 ArmorItem
 * 背包（PackRenderLayer）與第一人稱 3D 機械臂
 */
public class NanoArmorRenderer extends HumanoidModel<LivingEntity> {

    private static final class EmissiveRenderTypes extends RenderStateShard {
        static final Function<ResourceLocation, RenderType> ARMOR_EMISSIVE =
                Util.memoize(
                        loc ->
                                RenderType.create(
                                        "mhera_armor_emissive",
                                        DefaultVertexFormat.NEW_ENTITY,
                                        VertexFormat.Mode.QUADS,
                                        1536,
                                        false,
                                        true,
                                        RenderType.CompositeState.builder()
                                                .setShaderState(RENDERTYPE_EYES_SHADER)
                                                .setTextureState(
                                                        new TextureStateShard(loc, false, false))
                                                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                                                .setCullState(NO_CULL)
                                                .setWriteMaskState(COLOR_WRITE)
                                                .setOverlayState(OVERLAY)
                                                .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                                                .createCompositeState(false)));

        private EmissiveRenderTypes() {
            super("", () -> {}, () -> {});
        }
    }

    private enum FirstPersonArm {
        NONE,
        RIGHT,
        LEFT
    }

    private final ResourceLocation geoLocation;
    private final ResourceLocation textureLocation;
    private final ResourceLocation glowmaskLocation;

    private Entity currentEntity;
    private ItemStack currentStack = ItemStack.EMPTY;
    private EquipmentSlot currentSlot = EquipmentSlot.CHEST;
    private HumanoidModel<?> baseModel;
    private FirstPersonArm firstPersonArm = FirstPersonArm.NONE;
    private boolean backModuleOnly = false;
    private boolean renderBackWings = false;
    private float backOffsetZ = 0.0F;
    private ResourceLocation overrideTexture = null;
    private ResourceLocation overrideGlowmask = null;

    public NanoArmorRenderer(String geoPath, String texturePath, String glowmaskPath) {
        super(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        this.geoLocation = ResourceLocation.fromNamespaceAndPath("mhera", geoPath);
        this.textureLocation = ResourceLocation.fromNamespaceAndPath("mhera", texturePath);
        this.glowmaskLocation =
                glowmaskPath != null
                        ? ResourceLocation.fromNamespaceAndPath("mhera", glowmaskPath)
                        : null;
    }

    public static NanoArmorRenderer createNano() {
        return new NanoArmorRenderer(
                "geo/nano_armor.geo.json",
                "textures/armor/nano_layer_1.png",
                "textures/armor/nano_layer_1_glowmask.png");
    }

    public static NanoArmorRenderer createQuantum() {
        return new NanoArmorRenderer(
                "geo/quantum_armor.geo.json",
                "textures/armor/quantum_layer_1.png",
                "textures/armor/quantum_layer_1_glowmask.png");
    }

    public static NanoArmorRenderer createHazmat() {
        return new NanoArmorRenderer(
                "geo/hazmat_armor.geo.json",
                "textures/armor/hazmat_layer_1.png",
                "textures/armor/hazmat_layer_1_glowmask.png");
    }

    public static NanoArmorRenderer createPack(String packId) {
        return new NanoArmorRenderer(
                "geo/" + packId + ".geo.json",
                "textures/armor/packs_layer_1.png",
                "textures/armor/packs_layer_1_glowmask.png");
    }

    public static NanoArmorRenderer createSuitBackPack(String suitPrefix, String packId) {
        return new NanoArmorRenderer(
                "geo/" + suitPrefix + "_pack_" + packId + ".geo.json",
                "textures/armor/packs_layer_1_" + suitPrefix + ".png",
                "textures/armor/packs_layer_1_" + suitPrefix + "_glowmask.png");
    }

    public static NanoArmorRenderer createExtra(String id) {
        return new NanoArmorRenderer(
                "geo/" + id + ".geo.json",
                "textures/armor/extra_armor_layer_1.png",
                "textures/armor/extra_armor_layer_1_glowmask.png");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void prepForRender(
            Entity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        this.currentEntity = entity;
        this.currentStack = stack != null ? stack : ItemStack.EMPTY;
        this.currentSlot = slot;
        this.baseModel = original;
        if (original != null) {
            ((HumanoidModel) original).copyPropertiesTo(this);
        }
    }

    @Override
    public void renderToBuffer(
            PoseStack poseStack,
            VertexConsumer buffer,
            int packedLight,
            int packedOverlay,
            int color) {
        if (this.baseModel == null) {
            return;
        }
        MultiBufferSource bufferSource = NanoPlayerVisibilityHandler.currentBufferSource();
        renderInternal(poseStack, bufferSource, packedLight, packedOverlay, color);
    }

    public void renderPackOnEntity(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            Entity entity,
            ItemStack stack,
            EquipmentSlot slot,
            HumanoidModel<?> parentModel,
            float partialTick) {
        this.firstPersonArm = FirstPersonArm.NONE;
        this.backModuleOnly = false;
        this.backOffsetZ = 0.0F;
        this.overrideTexture = null;
        this.overrideGlowmask = null;
        this.prepForRender(entity, stack, slot, parentModel);
        renderInternal(poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
    }

    public void renderBackModuleOnEntity(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            Entity entity,
            ItemStack stack,
            HumanoidModel<?> parentModel,
            float offsetZPx,
            ResourceLocation texOverride,
            ResourceLocation glowOverride,
            boolean showWings) {
        this.firstPersonArm = FirstPersonArm.NONE;
        this.backModuleOnly = true;
        this.renderBackWings = showWings;
        this.backOffsetZ = offsetZPx;
        this.overrideTexture = texOverride;
        this.overrideGlowmask = glowOverride;
        try {
            this.prepForRender(entity, stack, EquipmentSlot.CHEST, parentModel);
            renderInternal(
                    poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        } finally {
            this.backModuleOnly = false;
            this.renderBackWings = false;
            this.backOffsetZ = 0.0F;
            this.overrideTexture = null;
            this.overrideGlowmask = null;
        }
    }

    public void renderFirstPersonArm(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            AbstractClientPlayer player,
            ItemStack chestStack,
            HumanoidModel<?> playerModel,
            boolean isRight) {
        this.firstPersonArm = isRight ? FirstPersonArm.RIGHT : FirstPersonArm.LEFT;
        try {
            this.prepForRender(player, chestStack, EquipmentSlot.CHEST, playerModel);
            renderInternal(
                    poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        } finally {
            this.firstPersonArm = FirstPersonArm.NONE;
        }
    }

    private void renderInternal(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay,
            int color) {
        VanillaGeoModel model = VanillaGeoModel.getOrLoad(this.geoLocation);
        boolean hasFoil = !this.currentStack.isEmpty() && this.currentStack.hasFoil();

        ResourceLocation activeTex =
                this.overrideTexture != null ? this.overrideTexture : this.textureLocation;
        ResourceLocation activeGlow =
                this.overrideGlowmask != null ? this.overrideGlowmask : this.glowmaskLocation;

        // Pass 1: Main opaque/cutout armor pass
        VertexConsumer baseConsumer =
                ItemRenderer.getArmorFoilBuffer(
                        bufferSource, RenderType.armorCutoutNoCull(activeTex), hasFoil);
        renderActiveBones(model, poseStack, baseConsumer, packedLight, packedOverlay, color, 0.0F);

        // Pass 2: Self-emissive glowmask pass (RENDERTYPE_EYES_SHADER + VIEW_OFFSET_Z_LAYERING +
        // micro normal offset)
        if (activeGlow != null
                && (this.currentEntity == null || !this.currentEntity.isInvisible())) {
            VertexConsumer glowConsumer =
                    bufferSource.getBuffer(EmissiveRenderTypes.ARMOR_EMISSIVE.apply(activeGlow));
            renderActiveBones(
                    model,
                    poseStack,
                    glowConsumer,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    0xFFFFFFFF,
                    0.0006F);
        }
    }

    private void renderActiveBones(
            VanillaGeoModel model,
            PoseStack poseStack,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color,
            float normalOffset) {
        poseStack.pushPose();

        if (this.young) {
            if (this.currentSlot == EquipmentSlot.HEAD) {
                poseStack.scale(0.75F, 0.75F, 0.75F);
                poseStack.translate(0.0F, 1.0F, 0.0F);
            } else {
                poseStack.scale(0.5F, 0.5F, 0.5F);
                poseStack.translate(0.0F, 1.5F, 0.0F);
            }
        }

        poseStack.translate(0.0F, 1.5F, 0.0F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);

        if (this.firstPersonArm == FirstPersonArm.RIGHT) {
            renderSyncedPart(
                    model.getBone("armorRightArm"),
                    this.baseModel.rightArm,
                    5.0F,
                    2.0F,
                    poseStack,
                    consumer,
                    packedLight,
                    packedOverlay,
                    color,
                    normalOffset);
        } else if (this.firstPersonArm == FirstPersonArm.LEFT) {
            renderSyncedPart(
                    model.getBone("armorLeftArm"),
                    this.baseModel.leftArm,
                    -5.0F,
                    2.0F,
                    poseStack,
                    consumer,
                    packedLight,
                    packedOverlay,
                    color,
                    normalOffset);
        } else {
            switch (this.currentSlot) {
                case HEAD ->
                        renderHeadPart(
                                model.getBone("armorHead"),
                                this.baseModel.head,
                                poseStack,
                                consumer,
                                packedLight,
                                packedOverlay,
                                color,
                                normalOffset);
                case CHEST -> {
                    if (this.backModuleOnly) {
                        renderBackPart(
                                model.getBone("armorBack"),
                                this.baseModel.body,
                                this.backOffsetZ,
                                poseStack,
                                consumer,
                                packedLight,
                                packedOverlay,
                                color,
                                normalOffset);
                        if (this.renderBackWings) {
                            renderBackPart(
                                    model.getBone("armorWings"),
                                    this.baseModel.body,
                                    this.backOffsetZ,
                                    poseStack,
                                    consumer,
                                    packedLight,
                                    packedOverlay,
                                    color,
                                    normalOffset);
                        }
                    } else {
                        renderHeadPart(
                                model.getBone("armorBody"),
                                this.baseModel.body,
                                poseStack,
                                consumer,
                                packedLight,
                                packedOverlay,
                                color,
                                normalOffset);
                        renderHeadPart(
                                model.getBone("armorBack"),
                                this.baseModel.body,
                                poseStack,
                                consumer,
                                packedLight,
                                packedOverlay,
                                color,
                                normalOffset);
                        renderSyncedPart(
                                model.getBone("armorRightArm"),
                                this.baseModel.rightArm,
                                5.0F,
                                2.0F,
                                poseStack,
                                consumer,
                                packedLight,
                                packedOverlay,
                                color,
                                normalOffset);
                        renderSyncedPart(
                                model.getBone("armorLeftArm"),
                                this.baseModel.leftArm,
                                -5.0F,
                                2.0F,
                                poseStack,
                                consumer,
                                packedLight,
                                packedOverlay,
                                color,
                                normalOffset);
                    }
                }
                case LEGS -> {
                    renderSyncedPart(
                            model.getBone("armorRightLeg"),
                            this.baseModel.rightLeg,
                            2.0F,
                            12.0F,
                            poseStack,
                            consumer,
                            packedLight,
                            packedOverlay,
                            color,
                            normalOffset);
                    renderSyncedPart(
                            model.getBone("armorLeftLeg"),
                            this.baseModel.leftLeg,
                            -2.0F,
                            12.0F,
                            poseStack,
                            consumer,
                            packedLight,
                            packedOverlay,
                            color,
                            normalOffset);
                }
                case FEET -> {
                    renderSyncedPart(
                            model.getBone("armorRightBoot"),
                            this.baseModel.rightLeg,
                            2.0F,
                            12.0F,
                            poseStack,
                            consumer,
                            packedLight,
                            packedOverlay,
                            color,
                            normalOffset);
                    renderSyncedPart(
                            model.getBone("armorLeftBoot"),
                            this.baseModel.leftLeg,
                            -2.0F,
                            12.0F,
                            poseStack,
                            consumer,
                            packedLight,
                            packedOverlay,
                            color,
                            normalOffset);
                }
                default -> {}
            }
        }

        poseStack.popPose();
    }

    private static void renderHeadPart(
            VanillaGeoModel.Bone bone,
            ModelPart part,
            PoseStack poseStack,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color,
            float normalOffset) {
        VanillaGeoModel.renderBone(
                bone,
                poseStack,
                consumer,
                part.x,
                -part.y,
                part.z,
                -part.xRot,
                -part.yRot,
                part.zRot,
                packedLight,
                packedOverlay,
                color,
                normalOffset);
    }

    private static void renderBackPart(
            VanillaGeoModel.Bone bone,
            ModelPart part,
            float localOffsetZ,
            PoseStack poseStack,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color,
            float normalOffset) {
        VanillaGeoModel.renderBone(
                bone,
                poseStack,
                consumer,
                part.x,
                -part.y,
                part.z,
                -part.xRot,
                -part.yRot,
                part.zRot,
                packedLight,
                packedOverlay,
                color,
                normalOffset,
                localOffsetZ);
    }

    private static void renderSyncedPart(
            VanillaGeoModel.Bone bone,
            ModelPart part,
            float baseOffsetX,
            float baseOffsetY,
            PoseStack poseStack,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color,
            float normalOffset) {
        VanillaGeoModel.renderBone(
                bone,
                poseStack,
                consumer,
                part.x + baseOffsetX,
                baseOffsetY - part.y,
                part.z,
                -part.xRot,
                -part.yRot,
                part.zRot,
                packedLight,
                packedOverlay,
                color,
                normalOffset);
    }
}
