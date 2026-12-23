package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;

final class ArmorVertices {
    private ArmorVertices() {}

    static void emit(
            PoseStack.Pose pose,
            VertexConsumer out,
            List<VanillaGeoModel.Vertex> vertices,
            int color,
            int light,
            int overlay,
            float offset) {
        for (var v : vertices) {
            float x = v.x() + v.nx() * offset,
                    y = v.y() + v.ny() * offset,
                    z = v.z() + v.nz() * offset;
            out.vertex(pose.pose(), x, y, z)
                    .color(color)
                    .uv(v.u(), v.v())
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(pose.normal(), v.nx(), v.ny(), v.nz())
                    .endVertex();
        }
    }
}
