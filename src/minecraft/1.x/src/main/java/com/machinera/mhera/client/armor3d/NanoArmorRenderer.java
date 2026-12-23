package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

/** Per-call vanilla armor model. The loader owns the base and glint consumers. */
abstract class NanoArmorRenderer extends Model {
    private final HumanoidModel<?> pose;
    private final ArmorVisuals.Draw draw;

    NanoArmorRenderer(HumanoidModel<?> pose, ArmorVisuals.Draw draw) {
        super(RenderType::armorCutoutNoCull);
        this.pose = pose;
        this.draw = draw;
    }

    static ArmorVisuals.Draw resolve(Entity entity, ItemStack stack, EquipmentSlot slot) {
        if (!(entity instanceof AbstractClientPlayer || entity instanceof ArmorStand)) return null;
        return ArmorVisuals.worn(stack, slot);
    }

    final void base(PoseStack poses, VertexConsumer buffer, int light, int overlay, int color) {
        render(
                draw,
                pose,
                poses,
                (p, v) -> ArmorVertices.emit(p.last(), buffer, v, color, light, overlay, 0));
    }

    static void render(
            ArmorVisuals.Draw piece,
            HumanoidModel<?> model,
            PoseStack poses,
            ArmorVisuals.Geometry output) {
        poses.pushPose();
        try {
            if (model.young) {
                boolean head = piece.bones().contains(ArmorVisuals.Bone.HEAD);
                float scale = head ? 0.75f : 0.5f;
                poses.scale(scale, scale, scale);
                poses.translate(0, head ? 1 : 1.5f, 0);
            }
            piece.render(poses, model, output);
        } finally {
            poses.popPose();
        }
    }

    static ArmorVisuals.Geometry pass(VertexConsumer out, int light, float offset) {
        return (p, v) ->
                ArmorVertices.emit(p.last(), out, v, -1, light, OverlayTexture.NO_OVERLAY, offset);
    }

    static ArmorVisuals.Geometry glow(
            ArmorVisuals.Draw piece, MultiBufferSource buffers, float offset) {
        var type = RenderType.eyes(ArmorPlatform.id(piece.mesh().glow()));
        return pass(buffers.getBuffer(type), LightTexture.FULL_BRIGHT, offset);
    }

    static boolean arm(
            AbstractClientPlayer player,
            HumanoidArm arm,
            PoseStack poses,
            MultiBufferSource buffers,
            int light) {
        var draw =
                ArmorVisuals.worn(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST);
        if (draw == null || player.isInvisible() || player.isSpectator()) return false;
        draw.arm(poses, arm, pass(ArmorPlatform.base(buffers, draw), light, 0));
        if (draw.mesh().glow() != null)
            draw.arm(poses, arm, glow(draw, buffers, ArmorVisuals.ARM_GLOW_OFFSET));
        return true;
    }
}
