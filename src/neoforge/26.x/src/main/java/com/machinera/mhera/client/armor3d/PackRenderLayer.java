package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/** Deferred geometry captures only immutable vertices and scalar parameters. */
final class PackRenderLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>>
        extends RenderLayer<S, M> {
    private final M normal;
    private final M small;

    PackRenderLayer(RenderLayerParent<S, M> parent, M normal, M small) {
        super(parent);
        this.normal = normal;
        this.small = small;
    }

    @Override
    public void submit(
            PoseStack poses,
            SubmitNodeCollector collector,
            int light,
            S state,
            float yRot,
            float xRot) {
        var gear = state.getRenderData(MheraArmor3dEvents.GEAR);
        if (gear == null || gear.isEmpty()) return;
        M pose = state instanceof ArmorStandRenderState stand && stand.isSmall ? small : normal;
        pose.setupAnim(state);
        for (var piece : gear) {
            piece.render(
                    poses,
                    pose,
                    passes(
                            collector,
                            light,
                            piece,
                            state.isInvisible,
                            ArmorVisuals.BODY_GLOW_OFFSET));
        }
    }

    static boolean arm(
            LivingEntity player,
            HumanoidArm arm,
            PoseStack poses,
            SubmitNodeCollector collector,
            int light) {
        if (player.isInvisible() || player.isSpectator()) return false;
        var draw =
                ArmorVisuals.worn(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST);
        if (draw == null) return false;
        draw.arm(poses, arm, passes(collector, light, draw, false, ArmorVisuals.ARM_GLOW_OFFSET));
        return true;
    }

    private static ArmorVisuals.Geometry passes(
            SubmitNodeCollector collector,
            int light,
            ArmorVisuals.Draw piece,
            boolean invisible,
            float glowOffset) {
        var base = RenderTypes.armorCutoutNoCull(ArmorPlatform.id(piece.mesh().texture()));
        var glow =
                invisible || piece.mesh().glow() == null
                        ? null
                        : RenderTypes.eyes(ArmorPlatform.id(piece.mesh().glow()));
        return (poses, vertices) -> {
            collector.submitCustomGeometry(
                    poses,
                    base,
                    (pose, out) ->
                            ArmorVertices.emit(
                                    pose, out, vertices, -1, light, OverlayTexture.NO_OVERLAY, 0));
            if (piece.foil()) {
                collector.submitCustomGeometry(
                        poses,
                        RenderTypes.armorEntityGlint(),
                        (pose, out) -> {
                            for (var v : vertices)
                                out.addVertex(pose.pose(), v.x(), v.y(), v.z()).setUv(v.u(), v.v());
                        });
            }
            if (glow != null)
                collector.submitCustomGeometry(
                        poses,
                        glow,
                        (pose, out) ->
                                ArmorVertices.emit(
                                        pose,
                                        out,
                                        vertices,
                                        -1,
                                        LightCoordsUtil.FULL_BRIGHT,
                                        OverlayTexture.NO_OVERLAY,
                                        glowOffset));
        };
    }
}
