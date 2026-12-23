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
            out.addVertex(pose.pose(), x, y, z)
                    .setColor(color)
                    .setUv(v.u(), v.v())
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(pose, v.nx(), v.ny(), v.nz());
        }
    }
}
