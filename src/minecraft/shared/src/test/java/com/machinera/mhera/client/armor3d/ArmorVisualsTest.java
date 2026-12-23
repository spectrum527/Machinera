package com.machinera.mhera.client.armor3d;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.HumanoidArm;
import org.junit.jupiter.api.Test;

class ArmorVisualsTest {
    private static final String QUANTUM = "geo/quantum_armor.geo.json";

    private static Optional<Resource> asset(String path) {
        var url = ArmorVisualsTest.class.getResource("/assets/mhera/" + path);
        return url == null ? Optional.empty() : Optional.of(new Resource(null, url::openStream));
    }

    private static ArmorVisuals.Draw draw(String id) {
        return ArmorVisuals.resolve(ArmorVisuals.ITEMS.get(id), false, false);
    }

    @Test
    void bakeOncePerGeometryAndUseEachPacksOwnSleeves() {
        var reads = new HashMap<String, Integer>();
        ArmorVisuals.bake(
                path -> {
                    if (path.startsWith("geo/")) reads.merge(path, 1, Integer::sum);
                    var resource = asset(path);
                    assertTrue(resource.isPresent(), path);
                    return resource;
                });
        assertEquals(23, reads.size());
        assertTrue(reads.values().stream().allMatch(count -> count == 1));
        assertEquals(22, ArmorVisuals.ITEMS.size());
        for (String id : ArmorVisuals.ITEMS.keySet()) assertNotNull(draw(id), id);
        var sleeves = new HashSet<List<VanillaGeoModel.Vertex>>();
        for (var entry : ArmorVisuals.ITEMS.entrySet()) {
            if (!entry.getValue().pack()) continue;
            var piece = draw(entry.getKey());
            assertEquals(entry.getKey(), entry.getValue().model());
            piece.arm(
                    new PoseStack(),
                    HumanoidArm.RIGHT,
                    (poses, vertices) -> {
                        assertFalse(vertices.isEmpty());
                        assertSame(piece.mesh().model().bones().get("armorRightArm"), vertices);
                        sleeves.add(vertices);
                    });
        }
        assertTrue(sleeves.size() > 1);
        var chest = draw("quantum_chestplate");
        assertSame(chest.mesh(), draw("quantum_helmet").mesh());
        assertNull(ArmorVisuals.resolve(ArmorVisuals.ITEMS.get("quantum_chestplate"), true, true));
    }

    @Test
    void missingMalformedAndIncompletePacksRecoverOnReload() throws IOException {
        for (String broken : List.of(QUANTUM, "textures/armor/quantum_layer_1.png")) {
            ArmorVisuals.bake(path -> path.equals(broken) ? Optional.empty() : asset(path));
            assertNull(draw("quantum_chestplate"));
            assertNotNull(draw("nano_chestplate"));
        }

        var original = asset(QUANTUM).orElseThrow();
        try (var reader = original.openAsReader()) {
            var json = JsonParser.parseReader(reader).getAsJsonObject();
            var bones =
                    json.getAsJsonArray("minecraft:geometry")
                            .get(0)
                            .getAsJsonObject()
                            .getAsJsonArray("bones");
            for (var bone : bones)
                if (bone.getAsJsonObject().get("name").getAsString().equals("armorLeftArm"))
                    bone.getAsJsonObject().remove("cubes");
            for (String override : List.of("{", json.toString())) {
                var resource =
                        new Resource(
                                null,
                                () ->
                                        new ByteArrayInputStream(
                                                override.getBytes(StandardCharsets.UTF_8)));
                ArmorVisuals.bake(
                        path -> path.equals(QUANTUM) ? Optional.of(resource) : asset(path));
                assertNull(draw("quantum_chestplate"));
                if (override.length() > 1) assertNotNull(draw("quantum_helmet"));
            }
        }
        ArmorVisuals.bake(ArmorVisualsTest::asset);
        assertNotNull(draw("quantum_chestplate"));
    }

    @Test
    void fullSuitUsesEachBoneOnceAndNeverChangesPlayerVisibility() {
        ArmorVisuals.bake(ArmorVisualsTest::asset);
        var model =
                new HumanoidModel<>(
                        HumanoidModel.createMesh(CubeDeformation.NONE, 0).getRoot().bake(64, 64));
        var poses = new PoseStack();
        var start = poses.last();
        var count = new AtomicInteger();
        for (String id :
                List.of(
                        "quantum_helmet",
                        "quantum_chestplate",
                        "quantum_leggings",
                        "quantum_boots")) {
            var piece = draw(id);
            assertEquals(6, piece.mesh().fit().size());
            piece.render(poses, model, (p, v) -> count.addAndGet(v.size()));
            assertThrows(
                    IllegalStateException.class,
                    () ->
                            piece.render(
                                    poses,
                                    model,
                                    (p, v) -> {
                                        throw new IllegalStateException("interrupted draw");
                                    }));
            assertSame(start, poses.last());
        }
        assertEquals(5112, count.get());
        assertTrue(model.body.visible && model.leftArm.visible && model.head.visible);
    }

    @Test
    void nestedArmAndThrowingConsumerRestoreCallerPose() {
        ArmorVisuals.bake(ArmorVisualsTest::asset);
        var outer = draw("quantum_chestplate");
        var inner = draw("cf_pack");
        var poses = new PoseStack();
        var original = poses.last();
        for (int i = 0; i < 100; i++) {
            assertThrows(
                    IllegalStateException.class,
                    () ->
                            outer.arm(
                                    poses,
                                    HumanoidArm.RIGHT,
                                    (p, vertices) -> {
                                        var before = p.last();
                                        inner.arm(
                                                p,
                                                HumanoidArm.LEFT,
                                                (nested, arm) -> assertFalse(arm.isEmpty()));
                                        assertSame(before, p.last());
                                        throw new IllegalStateException("injected consumer error");
                                    }));
            assertSame(original, poses.last());
        }
    }
}
