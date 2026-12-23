package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;

/** Additional pass for glow masks and packs, which have no native armor material. */
final class PackRenderLayer<T extends LivingEntity, M extends EntityModel<T>>
        extends RenderLayer<T, M> {
    PackRenderLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(
            PoseStack poses,
            MultiBufferSource buffers,
            int light,
            T entity,
            float swing,
            float speed,
            float partial,
            float age,
            float yaw,
            float pitch) {
        if (entity.isSpectator() || !(getParentModel() instanceof HumanoidModel<?> model)) return;
        for (var slot : ArmorVisuals.SLOTS) {
            var piece = ArmorVisuals.worn(entity.getItemBySlot(slot), slot);
            if (piece != null)
                draw(
                        piece,
                        model,
                        poses,
                        buffers,
                        light,
                        entity.isInvisible(),
                        piece.bones().contains(ArmorVisuals.Bone.BACK));
        }
        var module = ArmorVisuals.back(entity);
        if (module != null) draw(module, model, poses, buffers, light, entity.isInvisible(), true);
    }

    private static void draw(
            ArmorVisuals.Draw piece,
            HumanoidModel<?> model,
            PoseStack poses,
            MultiBufferSource buffers,
            int light,
            boolean invisible,
            boolean base) {
        if (base)
            NanoArmorRenderer.render(
                    piece,
                    model,
                    poses,
                    NanoArmorRenderer.pass(ArmorPlatform.base(buffers, piece), light, 0));
        if (!invisible && piece.mesh().glow() != null)
            NanoArmorRenderer.render(
                    piece,
                    model,
                    poses,
                    NanoArmorRenderer.glow(piece, buffers, ArmorVisuals.BODY_GLOW_OFFSET));
    }
}
