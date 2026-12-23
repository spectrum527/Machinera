package com.machinera.mhera.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;

/**
 * Fit the closed inner panels of powered suits over the vanilla outer skin. Bake one transform per
 * bone, leaving the exported art and the first-person mesh untouched. All dimensions here are in
 * model pixels. Vanilla sleeves add 0.25 pixels on each side, the hat adds 0.5.
 */
record SkinFit(
        float cx, float cy, float cz, float x, float y, float width, float height, float depth) {
    private static final float GAP = 0.03F;

    static Map<ArmorVisuals.Bone, SkinFit> measure(String name, VanillaGeoModel model) {
        if (!name.equals("nano_armor") && !name.equals("quantum_armor")) return Map.of();
        var fits = new EnumMap<ArmorVisuals.Bone, SkinFit>(ArmorVisuals.Bone.class);
        for (var bone : ArmorVisuals.Bone.values()) {
            if (!model.has(bone.key)) continue;
            switch (bone) {
                case HEAD -> fit(fits, model, bone, 0, -4, 9, 9, 9);
                case BODY -> fit(fits, model, bone, 0, 6, 8.5f, 12.5f, 4.5f);
                case LEFT_ARM, RIGHT_ARM ->
                        fit(
                                fits,
                                model,
                                bone,
                                bone == ArmorVisuals.Bone.LEFT_ARM ? 1 : -1,
                                4,
                                4.5f,
                                12.5f,
                                4.5f);
                case LEFT_LEG, RIGHT_LEG -> fit(fits, model, bone, 0, 3.75f, 4.5f, 8, 4.5f);
                default -> {}
            }
        }
        return Map.copyOf(fits);
    }

    private static void fit(
            Map<ArmorVisuals.Bone, SkinFit> fits,
            VanillaGeoModel model,
            ArmorVisuals.Bone bone,
            float x,
            float y,
            float width,
            float height,
            float depth) {
        // The first cube is the inner panel in these two exports. Leave other resource-pack
        // layouts alone if they have no comparably sized panel in that position.
        var vertices = model.bones().get(bone.key);
        float minX = Float.POSITIVE_INFINITY, minY = minX, minZ = minX;
        float maxX = Float.NEGATIVE_INFINITY, maxY = maxX, maxZ = maxX;
        for (var v : vertices.subList(0, 24)) {
            minX = Math.min(minX, v.x() * 16);
            maxX = Math.max(maxX, v.x() * 16);
            minY = Math.min(minY, v.y() * 16);
            maxY = Math.max(maxY, v.y() * 16);
            minZ = Math.min(minZ, v.z() * 16);
            maxZ = Math.max(maxZ, v.z() * 16);
        }
        float sx = (width + 2 * GAP) / (maxX - minX),
                sy = (height + 2 * GAP) / (maxY - minY),
                sz = (depth + 2 * GAP) / (maxZ - minZ);
        if (Math.max(sx, Math.max(sy, sz)) > 1.25f || Math.min(sx, Math.min(sy, sz)) < 0.95f)
            return;
        fits.put(
                bone,
                new SkinFit(
                        (minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2, x, y, sx, sy, sz));
    }

    void apply(PoseStack poses) {
        poses.translate(x / 16, y / 16, 0);
        poses.scale(width, height, depth);
        poses.translate(-cx / 16, -cy / 16, -cz / 16);
    }
}
