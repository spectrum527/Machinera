package com.machinera.mhera.client.armor3d;

import com.machinera.mhera.compat.CuriosBack;
import com.machinera.mhera.equipment.ArmorEffects;
import com.machinera.mhera.equipment.JetpackMount;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** One appearance table for worn gear, first-person sleeves and visible Curios back modules. */
final class ArmorVisuals {
    // The armor pass biases depth toward the camera. Lift the emissive mask by 1/20 of a
    // model pixel so the front panels remain visible at the third-person camera distance.
    static final float BODY_GLOW_OFFSET = 0.05f / 16;
    // The hand is close to the camera. A body-sized offset separates adjacent glowing faces.
    static final float ARM_GLOW_OFFSET = 0.006f / 16;

    static final List<EquipmentSlot> SLOTS =
            List.of(
                    EquipmentSlot.HEAD,
                    EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS,
                    EquipmentSlot.FEET);
    private static final Logger LOG = LoggerFactory.getLogger("mhera/armor3d");
    static final Map<String, Style> ITEMS;
    private static final Map<String, Style> MODULES;
    private static volatile Map<Style, Mesh> meshes = Map.of();

    private static boolean backUnavailable;

    private ArmorVisuals() {}

    enum Bone {
        HEAD("armorHead"),
        BODY("armorBody"),
        RIGHT_ARM("armorRightArm"),
        LEFT_ARM("armorLeftArm"),
        RIGHT_LEG("armorRightLeg"),
        LEFT_LEG("armorLeftLeg"),
        RIGHT_BOOT("armorRightBoot"),
        LEFT_BOOT("armorLeftBoot"),
        BACK("armorBack"),
        WINGS("armorWings");

        final String key;

        Bone(String key) {
            this.key = key;
        }

        ModelPart part(HumanoidModel<?> model) {
            return switch (this) {
                case HEAD -> model.head;
                case BODY, BACK, WINGS -> model.body;
                case RIGHT_ARM -> model.rightArm;
                case LEFT_ARM -> model.leftArm;
                case RIGHT_LEG, RIGHT_BOOT -> model.rightLeg;
                case LEFT_LEG, LEFT_BOOT -> model.leftLeg;
            };
        }
    }

    record Style(String model, String atlas, EquipmentSlot slot, List<Bone> bones, boolean pack) {}

    record Mesh(VanillaGeoModel model, Map<Bone, SkinFit> fit, String texture, String glow) {}

    record Draw(Mesh mesh, List<Bone> bones, boolean foil, float offset) {
        void render(PoseStack poses, HumanoidModel<?> model, Geometry consumer) {
            for (Bone bone : bones) {
                poses.pushPose();
                try {
                    bone.part(model).translateAndRotate(poses);
                    var fit = mesh.fit.get(bone);
                    if (fit != null) fit.apply(poses);
                    if (offset != 0) poses.translate(0, 0, offset / 16);
                    consumer.emit(poses, mesh.model.bones().get(bone.key));
                } finally {
                    poses.popPose();
                }
            }
        }

        void arm(PoseStack poses, HumanoidArm arm, Geometry consumer) {
            Bone bone = arm == HumanoidArm.RIGHT ? Bone.RIGHT_ARM : Bone.LEFT_ARM;
            poses.pushPose();
            try {
                // Neutral first-person pose. Never reset or mutate the shared player model.
                poses.translate((arm == HumanoidArm.RIGHT ? -5 : 5) / 16f, 2 / 16f, 0);
                consumer.emit(poses, mesh.model.bones().get(bone.key));
            } finally {
                poses.popPose();
            }
        }
    }

    interface Geometry {
        void emit(PoseStack poses, List<VanillaGeoModel.Vertex> vertices);
    }

    private static final List<Bone> CHEST = List.of(Bone.BODY, Bone.RIGHT_ARM, Bone.LEFT_ARM);
    private static final List<Bone> PACK =
            List.of(Bone.BODY, Bone.RIGHT_ARM, Bone.LEFT_ARM, Bone.BACK);
    private static final List<Bone> BACK = List.of(Bone.BACK);
    private static final List<Bone> WINGS = List.of(Bone.BACK, Bone.WINGS);

    static {
        var items = new HashMap<String, Style>();
        var modules = new HashMap<String, Style>();
        for (var piece : ArmorEffects.PIECES) {
            var material = piece.material();
            boolean suit =
                    switch (material) {
                        case "hazmat", "nano", "quantum" -> true;
                        default -> false;
                    };
            var bones =
                    switch (piece.slot()) {
                        case HEAD -> List.of(Bone.HEAD);
                        case CHEST -> CHEST;
                        case LEGS -> List.of(Bone.LEFT_LEG, Bone.RIGHT_LEG);
                        case FEET -> List.of(Bone.LEFT_BOOT, Bone.RIGHT_BOOT);
                        default -> List.<Bone>of();
                    };
            if (!bones.isEmpty())
                items.put(
                        piece.path(),
                        new Style(
                                suit ? material + "_armor" : piece.path(),
                                (suit ? material : "extra_armor") + "_layer_1",
                                piece.slot(),
                                bones,
                                false));
        }
        for (String id :
                List.of(
                        "batpack",
                        "advanced_batpack",
                        "energy_pack",
                        "cf_pack",
                        "jetpack",
                        "electric_jetpack",
                        "high_voltage_electric_jetpack",
                        "compressed_gas_jetpack")) {
            items.put(id, new Style(id, "packs_layer_1", EquipmentSlot.CHEST, PACK, true));
            if (id.equals("cf_pack")) continue;
            for (String suit : List.of("nano", "quantum")) {
                String name = suit + "_pack_" + id;
                modules.put(
                        name,
                        new Style(name, "packs_layer_1_" + suit, EquipmentSlot.CHEST, BACK, true));
            }
        }
        ITEMS = Map.copyOf(items);
        MODULES = Map.copyOf(modules);
    }

    static void reload(ResourceManager resources) {
        bake(path -> resources.getResource(ArmorPlatform.id(path)));
    }

    // Build the next snapshot completely before publishing it. Shared suits are read once even
    // when all four slots are occupied. A bad bone only disables the pieces that need it.
    static void bake(Function<String, Optional<Resource>> resources) {
        var loaded = new HashMap<String, Optional<Mesh>>();
        var next = new HashMap<Style, Mesh>();
        Stream.concat(ITEMS.values().stream(), MODULES.values().stream())
                .forEach(
                        style -> {
                            var result =
                                    loaded.computeIfAbsent(
                                            style.model, key -> load(style, resources));
                            if (result.isEmpty()) return;
                            var mesh = result.get();
                            for (Bone bone : style.bones) {
                                if (!mesh.model.has(bone.key)) {
                                    LOG.warn(
                                            "Skipping {} {} until resource reload, missing {}",
                                            style.model,
                                            style.slot,
                                            bone.key);
                                    return;
                                }
                            }
                            next.put(style, mesh);
                        });
        meshes = Map.copyOf(next);
        backUnavailable = false;
    }

    static Draw worn(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) return null;
        var style = ITEMS.get(ArmorPlatform.path(stack));
        if (style == null || style.slot != slot) return null;
        return resolve(style, ArmorPlatform.trimmed(stack), stack.hasFoil());
    }

    static Draw resolve(Style style, boolean trimmed, boolean foil) {
        var mesh = meshes.get(style);
        return mesh == null || trimmed ? null : new Draw(mesh, style.bones, foil, 0);
    }

    static Draw back(LivingEntity wearer) {
        var chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        String chestId = chest.isEmpty() ? "" : ArmorPlatform.path(chest);
        Style front = ITEMS.get(chestId);
        if (front != null && front.pack) return null;
        if (JetpackMount.installed(chest)) {
            return module(
                    chest, chestId, front, JetpackMount.device(chest).path, false, chest.hasFoil());
        }
        if (backUnavailable) return null;
        List<ItemStack> visible;
        try {
            visible = CuriosBack.visibleBack(wearer);
        } catch (LinkageError | IndexOutOfBoundsException error) {
            // Isolate incompatible Curios APIs and inventories resized during extraction.
            backUnavailable = true;
            LOG.warn("Skipping Curios back rendering until resource reload", error);
            return null;
        }
        for (var stack : visible) {
            String id = ArmorPlatform.path(stack);
            Style pack = ITEMS.get(id);
            if (pack == null || !pack.pack) continue;
            boolean gliding =
                    wearer.isFallFlying()
                            || visible.stream()
                                    .anyMatch(
                                            s ->
                                                    s.getItem() == Items.ELYTRA
                                                            || ArmorPlatform.glider(s, wearer));
            return module(chest, chestId, front, id, gliding, stack.hasFoil());
        }
        return null;
    }

    private static Draw module(
            ItemStack chest,
            String chestId,
            Style front,
            String id,
            boolean gliding,
            boolean foil) {
        Style pack = ITEMS.get(id);
        if (pack == null) return null;
        Style variant =
                switch (chestId) {
                    case "nano_chestplate" -> MODULES.get("nano_pack_" + id);
                    case "quantum_chestplate" -> MODULES.get("quantum_pack_" + id);
                    default -> null;
                };
        Mesh mesh =
                variant == null
                                || front == null
                                || !meshes.containsKey(front)
                                || ArmorPlatform.trimmed(chest)
                        ? null
                        : meshes.get(variant);
        float offset = 0;
        if (mesh == null) {
            mesh = meshes.get(pack);
            if (mesh == null) return null;
            offset = chest.isEmpty() ? -0.35f : chestId.equals("hazmat_chestplate") ? 2 : 0.85f;
        }
        boolean wings = mesh.model.has(Bone.WINGS.key) && gliding;
        return new Draw(mesh, wings ? WINGS : BACK, foil, offset);
    }

    private static Optional<Mesh> load(
            Style style, Function<String, Optional<Resource>> resources) {
        String atlas = "textures/armor/" + style.atlas;
        String texture = atlas + ".png", glow = atlas + "_glowmask.png";
        try {
            if (resources.apply(texture).isEmpty()) throw new IOException("Missing " + texture);
            var geo =
                    resources
                            .apply("geo/" + style.model + ".geo.json")
                            .orElseThrow(() -> new IOException("Missing geometry"));
            try (var reader = geo.openAsReader()) {
                var model = VanillaGeoModel.read(reader);
                return Optional.of(
                        new Mesh(
                                model,
                                SkinFit.measure(style.model, model),
                                texture,
                                resources.apply(glow).isPresent() ? glow : null));
            }
        } catch (IOException | RuntimeException error) {
            LOG.warn("Skipping {} until resource reload", style.model, error);
            return Optional.empty();
        }
    }
}
