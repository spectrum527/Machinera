package com.machinera.mhera.client.armor3d;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** 純原版零依賴 Bedrock 1.12.0 GeoJSON 幾何載入器與頂點烘焙器（完全不需要 GeckoLib）。 */
public final class VanillaGeoModel {

    private static final Map<ResourceLocation, VanillaGeoModel> CACHE = new ConcurrentHashMap<>();

    public static void clearCache() {
        CACHE.clear();
    }

    public static VanillaGeoModel getOrLoad(ResourceLocation geoLocation) {
        return CACHE.computeIfAbsent(geoLocation, VanillaGeoModel::load);
    }

    public record Vertex(float x, float y, float z, float u, float v) {}

    public record Quad(Vertex[] vertices, Vector3f normal) {}

    public record Cube(
            List<Quad> quads,
            float pivotX,
            float pivotY,
            float pivotZ,
            float rotX,
            float rotY,
            float rotZ,
            boolean hasRotation) {}

    public static final class Bone {
        public final String name;
        public final float pivotX;
        public final float pivotY;
        public final float pivotZ;
        public final float baseRotX;
        public final float baseRotY;
        public final float baseRotZ;
        public final List<Cube> cubes;

        public Bone(
                String name,
                float pivotX,
                float pivotY,
                float pivotZ,
                float baseRotX,
                float baseRotY,
                float baseRotZ,
                List<Cube> cubes) {
            this.name = name;
            this.pivotX = pivotX;
            this.pivotY = pivotY;
            this.pivotZ = pivotZ;
            this.baseRotX = baseRotX;
            this.baseRotY = baseRotY;
            this.baseRotZ = baseRotZ;
            this.cubes = cubes;
        }
    }

    private final Map<String, Bone> bonesByName;

    private VanillaGeoModel(Map<String, Bone> bonesByName) {
        this.bonesByName = bonesByName;
    }

    public Bone getBone(String name) {
        return this.bonesByName.get(name);
    }

    public static void renderBone(
            Bone bone,
            PoseStack poseStack,
            VertexConsumer consumer,
            float posX,
            float posY,
            float posZ,
            float rotX,
            float rotY,
            float rotZ,
            int packedLight,
            int packedOverlay,
            int argbColor,
            float normalOffset) {
        renderBone(
                bone,
                poseStack,
                consumer,
                posX,
                posY,
                posZ,
                rotX,
                rotY,
                rotZ,
                packedLight,
                packedOverlay,
                argbColor,
                normalOffset,
                0.0F);
    }

    public static void renderBone(
            Bone bone,
            PoseStack poseStack,
            VertexConsumer consumer,
            float posX,
            float posY,
            float posZ,
            float rotX,
            float rotY,
            float rotZ,
            int packedLight,
            int packedOverlay,
            int argbColor,
            float normalOffset,
            float localOffsetZ) {
        if (bone == null || bone.cubes.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        // 1. Translate bone dynamic offset & rotate around bone pivot (100% matching
        // Bedrock-to-Java humanoid space)
        poseStack.translate(-posX / 16.0F, posY / 16.0F, posZ / 16.0F);
        poseStack.translate(bone.pivotX / 16.0F, bone.pivotY / 16.0F, bone.pivotZ / 16.0F);

        float totalZ = bone.baseRotZ + rotZ;
        float totalY = bone.baseRotY + rotY;
        float totalX = bone.baseRotX + rotX;
        if (totalZ != 0.0F) {
            poseStack.mulPose(new Quaternionf().rotationZ(totalZ));
        }
        if (totalY != 0.0F) {
            poseStack.mulPose(new Quaternionf().rotationY(totalY));
        }
        if (totalX != 0.0F) {
            poseStack.mulPose(new Quaternionf().rotationX(totalX));
        }
        poseStack.translate(-bone.pivotX / 16.0F, -bone.pivotY / 16.0F, -bone.pivotZ / 16.0F);
        if (localOffsetZ != 0.0F) {
            poseStack.translate(0.0F, 0.0F, localOffsetZ / 16.0F);
        }

        Vector4f posTmp = new Vector4f();
        Vector3f normTmp = new Vector3f();

        for (Cube cube : bone.cubes) {
            poseStack.pushPose();
            if (cube.hasRotation) {
                poseStack.translate(cube.pivotX / 16.0F, cube.pivotY / 16.0F, cube.pivotZ / 16.0F);
                if (cube.rotZ != 0.0F) {
                    poseStack.mulPose(new Quaternionf().rotationZ(cube.rotZ));
                }
                if (cube.rotY != 0.0F) {
                    poseStack.mulPose(new Quaternionf().rotationY(cube.rotY));
                }
                if (cube.rotX != 0.0F) {
                    poseStack.mulPose(new Quaternionf().rotationX(cube.rotX));
                }
                poseStack.translate(
                        -cube.pivotX / 16.0F, -cube.pivotY / 16.0F, -cube.pivotZ / 16.0F);
            }

            PoseStack.Pose last = poseStack.last();
            Matrix4f poseMat = last.pose();
            Matrix3f normalMat = last.normal();

            for (Quad quad : cube.quads) {
                float qnx = quad.normal.x;
                float qny = quad.normal.y;
                float qnz = quad.normal.z;
                normalMat.transform(qnx, qny, qnz, normTmp);
                for (Vertex v : quad.vertices) {
                    float vx = v.x + qnx * normalOffset;
                    float vy = v.y + qny * normalOffset;
                    float vz = v.z + qnz * normalOffset;
                    poseMat.transform(vx, vy, vz, 1.0F, posTmp);
                    consumer.addVertex(
                            posTmp.x,
                            posTmp.y,
                            posTmp.z,
                            argbColor,
                            v.u,
                            v.v,
                            packedOverlay,
                            packedLight,
                            normTmp.x,
                            normTmp.y,
                            normTmp.z);
                }
            }
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static VanillaGeoModel load(ResourceLocation loc) {
        Map<String, Bone> map = new HashMap<>();
        try {
            Optional<Resource> resOpt =
                    Minecraft.getInstance().getResourceManager().getResource(loc);
            if (resOpt.isEmpty()) {
                MheraArmor3dEvents.LOG.error("[mhera/armor3d] 找不到模型資源: {}", loc);
                return new VanillaGeoModel(map);
            }
            try (InputStreamReader reader =
                    new InputStreamReader(resOpt.get().open(), StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray geos = root.getAsJsonArray("minecraft:geometry");
                if (geos == null || geos.isEmpty()) {
                    return new VanillaGeoModel(map);
                }
                JsonObject geo = geos.get(0).getAsJsonObject();
                JsonObject desc = geo.getAsJsonObject("description");
                float texW =
                        desc.has("texture_width") ? desc.get("texture_width").getAsFloat() : 64.0F;
                float texH =
                        desc.has("texture_height")
                                ? desc.get("texture_height").getAsFloat()
                                : 64.0F;

                JsonArray bones = geo.getAsJsonArray("bones");
                if (bones != null) {
                    for (JsonElement be : bones) {
                        JsonObject bo = be.getAsJsonObject();
                        String name = bo.get("name").getAsString();
                        float[] piv = readVec3(bo.get("pivot"));
                        float[] rot = readVec3(bo.get("rotation"));
                        float boneInflate =
                                bo.has("inflate") ? bo.get("inflate").getAsFloat() : 0.0F;

                        List<Cube> cubes = new ArrayList<>();
                        if (bo.has("cubes")) {
                            for (JsonElement ce : bo.getAsJsonArray("cubes")) {
                                Cube cube =
                                        parseCube(ce.getAsJsonObject(), texW, texH, boneInflate);
                                if (cube != null) {
                                    cubes.add(cube);
                                }
                            }
                        }

                        Bone bone =
                                new Bone(
                                        name,
                                        -piv[0],
                                        piv[1],
                                        piv[2],
                                        (float) Math.toRadians(-rot[0]),
                                        (float) Math.toRadians(-rot[1]),
                                        (float) Math.toRadians(rot[2]),
                                        cubes);
                        map.put(name, bone);
                    }
                }
            }
        } catch (Exception e) {
            MheraArmor3dEvents.LOG.error("[mhera/armor3d] 解析 GeoJSON 失敗: {}", loc, e);
        }
        return new VanillaGeoModel(map);
    }

    private static Cube parseCube(JsonObject co, float texW, float texH, float defaultInflate) {
        float[] origin = readVec3(co.get("origin"));
        float[] size = readVec3(co.get("size"));
        float[] piv = readVec3(co.get("pivot"));
        float[] rot = readVec3(co.get("rotation"));
        float inflate =
                (co.has("inflate") ? co.get("inflate").getAsFloat() : defaultInflate) / 16.0F;

        float ox = -(origin[0] + size[0]) / 16.0F;
        float oy = origin[1] / 16.0F;
        float oz = origin[2] / 16.0F;
        float sx = size[0] / 16.0F;
        float sy = size[1] / 16.0F;
        float sz = size[2] / 16.0F;

        float x0 = ox - inflate, x1 = ox + sx + inflate;
        float y0 = oy - inflate, y1 = oy + sy + inflate;
        float z0 = oz - inflate, z1 = oz + sz + inflate;

        // 8 corners matching VertexSet
        float[] bLB = {x0, y0, z0};
        float[] bRB = {x0, y0, z1};
        float[] tLB = {x0, y1, z0};
        float[] tRB = {x0, y1, z1};
        float[] tLF = {x1, y1, z0};
        float[] tRF = {x1, y1, z1};
        float[] bLF = {x1, y0, z0};
        float[] bRF = {x1, y0, z1};

        JsonElement uvEl = co.get("uv");
        if (uvEl == null || !uvEl.isJsonObject()) {
            return null;
        }
        JsonObject uvFaces = uvEl.getAsJsonObject();
        List<Quad> quads = new ArrayList<>(6);

        addFaceQuad(
                quads,
                uvFaces,
                "west",
                Direction.WEST,
                new float[][] {tRB, tLB, bLB, bRB},
                texW,
                texH);
        addFaceQuad(
                quads,
                uvFaces,
                "east",
                Direction.EAST,
                new float[][] {tLF, tRF, bRF, bLF},
                texW,
                texH);
        addFaceQuad(
                quads,
                uvFaces,
                "north",
                Direction.NORTH,
                new float[][] {tLB, tLF, bLF, bLB},
                texW,
                texH);
        addFaceQuad(
                quads,
                uvFaces,
                "south",
                Direction.SOUTH,
                new float[][] {tRF, tRB, bRB, bRF},
                texW,
                texH);
        addFaceQuad(
                quads, uvFaces, "up", Direction.UP, new float[][] {tRB, tRF, tLF, tLB}, texW, texH);
        addFaceQuad(
                quads,
                uvFaces,
                "down",
                Direction.DOWN,
                new float[][] {bLB, bLF, bRF, bRB},
                texW,
                texH);

        boolean hasRot = rot[0] != 0.0F || rot[1] != 0.0F || rot[2] != 0.0F;
        return new Cube(
                quads,
                -piv[0],
                piv[1],
                piv[2],
                (float) Math.toRadians(-rot[0]),
                (float) Math.toRadians(-rot[1]),
                (float) Math.toRadians(rot[2]),
                hasRot);
    }

    private static void addFaceQuad(
            List<Quad> out,
            JsonObject uvFaces,
            String key,
            Direction dir,
            float[][] corners,
            float texW,
            float texH) {
        if (!uvFaces.has(key)) {
            return;
        }
        JsonObject fo = uvFaces.getAsJsonObject(key);
        float[] uv = readVec2(fo.get("uv"));
        float[] uvSize = readVec2(fo.get("uv_size"));

        float uRight = (uv[0] + uvSize[0]) / texW;
        float vBottom = (uv[1] + uvSize[1]) / texH;
        float uLeft = uv[0] / texW;
        float vTop = uv[1] / texH;

        // Non-mirrored UV winding: (uRight, vTop), (uLeft, vTop), (uLeft, vBottom), (uRight,
        // vBottom)
        Vertex[] verts =
                new Vertex[] {
                    new Vertex(corners[0][0], corners[0][1], corners[0][2], uRight, vTop),
                    new Vertex(corners[1][0], corners[1][1], corners[1][2], uLeft, vTop),
                    new Vertex(corners[2][0], corners[2][1], corners[2][2], uLeft, vBottom),
                    new Vertex(corners[3][0], corners[3][1], corners[3][2], uRight, vBottom)
                };
        out.add(new Quad(verts, dir.step()));
    }

    private static float[] readVec3(JsonElement el) {
        if (el == null || !el.isJsonArray()) {
            return new float[] {0.0F, 0.0F, 0.0F};
        }
        JsonArray arr = el.getAsJsonArray();
        return new float[] {
            arr.size() > 0 ? arr.get(0).getAsFloat() : 0.0F,
            arr.size() > 1 ? arr.get(1).getAsFloat() : 0.0F,
            arr.size() > 2 ? arr.get(2).getAsFloat() : 0.0F
        };
    }

    private static float[] readVec2(JsonElement el) {
        if (el == null || !el.isJsonArray()) {
            return new float[] {0.0F, 0.0F};
        }
        JsonArray arr = el.getAsJsonArray();
        return new float[] {
            arr.size() > 0 ? arr.get(0).getAsFloat() : 0.0F,
            arr.size() > 1 ? arr.get(1).getAsFloat() : 0.0F
        };
    }
}
