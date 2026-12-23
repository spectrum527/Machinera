package com.machinera.mhera.client.armor3d;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bedrock 1.12 per-face UV geometry by ngdaniel1404 (PR #121). Bake cube rotations once, in each
 * humanoid part's local coordinate system. No renderer or world belongs to this cache.
 */
record VanillaGeoModel(Map<String, List<Vertex>> bones) {
    record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {}

    static VanillaGeoModel read(Reader reader) {
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        var geos = root.getAsJsonArray("minecraft:geometry");
        require(
                "1.12.0".equals(root.get("format_version").getAsString()) && geos.size() == 1,
                "expected one Bedrock 1.12 geometry");
        var geo = geos.get(0).getAsJsonObject();
        var desc = geo.getAsJsonObject("description");
        float w = number(desc.get("texture_width")), h = number(desc.get("texture_height"));
        require(w > 0 && h > 0, "invalid texture dimensions");
        Map<String, List<Vertex>> bones = new HashMap<>();
        int remaining = 2048;
        for (var element : geo.getAsJsonArray("bones")) {
            var bone = element.getAsJsonObject();
            String name = bone.get("name").getAsString();
            require(
                    !bone.has("rotation") && !bones.containsKey(name),
                    "rotated or duplicate bone " + name);
            float[] pivot = vector(bone, "pivot", 3);
            List<Vertex> vertices = new ArrayList<>();
            if (bone.has("cubes")) {
                for (var cube : bone.getAsJsonArray("cubes")) {
                    require(--remaining >= 0, "too many cubes");
                    parseCube(cube.getAsJsonObject(), pivot, w, h, vertices);
                }
            }
            bones.put(name, List.copyOf(vertices));
        }
        return new VanillaGeoModel(Map.copyOf(bones));
    }

    boolean has(String name) {
        return !bones.getOrDefault(name, List.of()).isEmpty();
    }

    private static void parseCube(
            JsonObject cube, float[] pivot, float texW, float texH, List<Vertex> out) {
        float[] origin = vector(cube, "origin", 3);
        float[] size = vector(cube, "size", 3);
        float inflate = cube.has("inflate") ? number(cube.get("inflate")) : 0;
        // Bedrock Y points up. Reversing X in the original corner order preserves the atlas UVs.
        float x0 = origin[0] + size[0] + inflate, x1 = origin[0] - inflate;
        float y0 = origin[1] - inflate, y1 = origin[1] + size[1] + inflate;
        float z0 = origin[2] - inflate, z1 = origin[2] + size[2] + inflate;
        float[] bLB = {x0, y0, z0}, bRB = {x0, y0, z1}, tLB = {x0, y1, z0}, tRB = {x0, y1, z1};
        float[] tLF = {x1, y1, z0}, tRF = {x1, y1, z1}, bLF = {x1, y0, z0}, bRF = {x1, y0, z1};
        Rotation rotation =
                cube.has("rotation")
                        ? new Rotation(vector(cube, "pivot", 3), vector(cube, "rotation", 3))
                        : null;
        if (rotation != null) {
            for (float[] p : new float[][] {bLB, bRB, tLB, tRB, tLF, tRF, bLF, bRF})
                rotation.apply(p, true);
        }
        for (float[] p : new float[][] {bLB, bRB, tLB, tRB, tLF, tRF, bLF, bRF}) {
            p[0] = (p[0] - pivot[0]) / 16;
            p[1] = (pivot[1] - p[1]) / 16;
            p[2] = (p[2] - pivot[2]) / 16;
        }
        JsonObject faces = cube.getAsJsonObject("uv");
        var face = new Faces(faces, texW, texH, rotation, out);
        face.addFaceQuad("west", 1, 0, 0, tRB, tLB, bLB, bRB);
        face.addFaceQuad("east", -1, 0, 0, tLF, tRF, bRF, bLF);
        face.addFaceQuad("north", 0, 0, -1, tLB, tLF, bLF, bLB);
        face.addFaceQuad("south", 0, 0, 1, tRF, tRB, bRB, bRF);
        face.addFaceQuad("up", 0, 1, 0, tRB, tRF, tLF, tLB);
        face.addFaceQuad("down", 0, -1, 0, bLB, bLF, bRF, bRB);
    }

    private record Faces(
            JsonObject faces, float width, float height, Rotation rotation, List<Vertex> out) {
        void addFaceQuad(String key, float nx, float ny, float nz, float[]... corners) {
            var face = faces.getAsJsonObject(key);
            float[] uv = vector(face, "uv", 2), size = vector(face, "uv_size", 2);
            float[] normal = {nx, ny, nz};
            if (rotation != null) rotation.apply(normal, false);
            for (int i = 0; i < 4; i++) {
                float[] p = corners[i];
                float u = (uv[0] + (i == 0 || i == 3 ? size[0] : 0)) / width;
                float v = (uv[1] + (i >= 2 ? size[1] : 0)) / height;
                require(
                        u >= -1e-6f && v >= -1e-6f && u <= 1.000001f && v <= 1.000001f,
                        "UV outside texture");
                out.add(new Vertex(p[0], p[1], p[2], u, v, normal[0], -normal[1], normal[2]));
            }
        }
    }

    // X, Y, Z in Bedrock coordinates, equivalent to the original Rz * Ry * Rx pose transform.
    private record Rotation(float[] pivot, float[] degrees) {
        void apply(float[] p, boolean position) {
            if (position) for (int i = 0; i < 3; i++) p[i] -= pivot[i];
            for (int i = 0; i < 3; i++) {
                if (degrees[i] == 0) continue;
                int a = (i + 1) % 3, b = (i + 2) % 3;
                double radians = Math.toRadians(i == 1 ? degrees[i] : -degrees[i]);
                double sin = Math.sin(radians), cos = Math.cos(radians);
                float old = p[a];
                p[a] = (float) (old * cos - p[b] * sin);
                p[b] = (float) (old * sin + p[b] * cos);
            }
            if (position) for (int i = 0; i < 3; i++) p[i] += pivot[i];
        }
    }

    private static float[] vector(JsonObject obj, String key, int length) {
        JsonArray array = obj.getAsJsonArray(key);
        require(array != null && array.size() == length, "invalid " + key);
        float[] v = new float[length];
        for (int i = 0; i < length; i++) v[i] = number(array.get(i));
        return v;
    }

    private static float number(JsonElement element) {
        float value = element.getAsFloat();
        require(Float.isFinite(value) && Math.abs(value) <= 16384, "invalid coordinate");
        return value;
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new IllegalArgumentException(reason);
    }
}
