package com.machinera.mhera.logistics;

import com.machinera.mhera.content.TransportSpec;
import com.machinera.mhera.logistics.TransportNode.Nozzle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;

/** Shared socket mesh. Its mouth normal is local +Z and its marker follows the flow. */
final class PipeNozzleModel {
    final ModelPart trim = makeTrim();

    private static ModelPart makeTrim() {
        var mesh = new MeshDefinition();
        var pieces = CubeListBuilder.create().texOffs(0, 0);
        // Four narrow corner rails leave a window for cargo on every axis.
        for (int x : new int[] {-8, 6})
            for (int z : new int[] {-8, 6}) {
                pieces.addBox(x, -8, z, 2, 16, 2);
                pieces.addBox(-8, x, z, 16, 2, 2);
                pieces.addBox(x, z, -8, 2, 2, 16);
            }
        mesh.getRoot().addOrReplaceChild("trim", pieces, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("trim");
    }

    static void trimPose(PoseStack pose, int size) {
        float scale = (4.14F + 2 * size) / 16F;
        pose.translate(.5, .5, .5);
        pose.scale(scale, scale, scale);
    }

    private final ModelPart extraction = bake(true);
    private final ModelPart injection = bake(false);

    ModelPart part(Nozzle mode) {
        return mode == Nozzle.EXTRACTION ? extraction : injection;
    }

    static boolean steel(TransportSpec pipe) {
        return !pipe.path().startsWith("bronze_");
    }

    static void position(PoseStack pose, int size, Direction face, boolean connected) {
        // Native cores span 4, 6, 8 or 10 model pixels. A connected arm reaches the block edge.
        double distance = connected ? 31.75 / 64 : (4.25 + size) / 16;
        pose.translate(
                0.5 + face.getStepX() * distance,
                0.5 + face.getStepY() * distance,
                0.5 + face.getStepZ() * distance);
    }

    static void scale(PoseStack pose, int size) {
        float width = (5.25F + 2 * size) / 15;
        pose.scale(width, width, 0.62F);
    }

    private static ModelPart bake(boolean inward) {
        var mesh = new MeshDefinition();
        var socket =
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-7, -7, -5, 1.25F, 1.25F, 4)
                        .addBox(5.75F, -7, -5, 1.25F, 1.25F, 4)
                        .addBox(-7, 5.75F, -5, 1.25F, 1.25F, 4)
                        .addBox(5.75F, 5.75F, -5, 1.25F, 1.25F, 4)
                        .texOffs(0, 24)
                        .addBox(-7.5F, -7.5F, -1.15F, 15, 1.75F, 1.15F)
                        .texOffs(0, 24)
                        .addBox(-7.5F, 5.75F, -1.15F, 15, 1.75F, 1.15F)
                        .texOffs(0, 34)
                        .addBox(-7.5F, -5.75F, -1.15F, 1.75F, 11.5F, 1.15F)
                        .texOffs(0, 34)
                        .addBox(5.75F, -5.75F, -1.15F, 1.75F, 11.5F, 1.15F);
        float[] glyph = {1.1F, 1.1F, 3.5F, 2.5F, 0.65F};
        socket.texOffs(inward ? 1 : 21, 50);
        for (int band = 0; band < glyph.length; band++) {
            float half = glyph[band];
            float z = -4.7F + 0.68F * (inward ? glyph.length - band - 1 : band);
            socket.addBox(-half, -7.13F, z, half * 2, .16F, .68F)
                    .addBox(-half, 6.97F, z, half * 2, .16F, .68F)
                    .addBox(-7.13F, -half, z, .16F, half * 2, .68F)
                    .addBox(6.97F, -half, z, .16F, half * 2, .68F);
        }
        mesh.getRoot().addOrReplaceChild("socket", socket, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("socket");
    }
}
