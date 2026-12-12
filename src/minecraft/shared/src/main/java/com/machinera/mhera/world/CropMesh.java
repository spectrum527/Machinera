package com.machinera.mhera.world;

import com.machinera.mhera.network.CropDisplayPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;

/** Client-side crossed quads for the general-purpose carrier. Legacy blocks use baked models. */
final class CropMesh<L> {
    private static final String MISSING = "mhera:blocks/crop/wheat_0";
    private final Function<String, L> layer;
    private final Map<String, L> layers = new HashMap<>();
    private CropDisplayPacket definitions;

    CropMesh(Function<String, L> layer) {
        this.layer = layer;
    }

    // Instances live with the block entity renderer and are rebuilt on a client resource reload.
    private CropDisplayPacket current() {
        var packet = CropDisplay.snapshot();
        if (definitions != packet) {
            definitions = packet;
            layers.clear();
        }
        return packet;
    }

    L frame(CropPlot plot) {
        boolean crossed = plot.getBlockState().getValue(CropBlock.CROSSED);
        String sprite = current().frameTexture(plot.clientFrameId(), crossed);
        return layers.computeIfAbsent(sprite, key -> resolve(key, "mhera:blocks/crop/stick"));
    }

    L plant(CropPlot plot) {
        String id = plot.clientSpeciesId();
        if (id.isEmpty()) return null;
        var packet = current();
        var crop =
                packet.frames().containsKey(plot.clientFrameId()) ? packet.species().get(id) : null;
        String sprite =
                crop == null || !crop.available() ? MISSING : crop.texture(plot.clientStage());
        return layers.computeIfAbsent(sprite, key -> resolve(key, MISSING));
    }

    private L resolve(String sprite, String fallback) {
        if (!sprite.isEmpty()) {
            String path = texture(sprite);
            if (Minecraft.getInstance()
                    .getResourceManager()
                    .getResource(WorldNative.id(path))
                    .isPresent()) return layer.apply(path);
        }
        return layer.apply(texture(fallback));
    }

    private static String texture(String sprite) {
        int split = sprite.indexOf(':');
        return sprite.substring(0, split + 1) + "textures/" + sprite.substring(split + 1) + ".png";
    }

    @FunctionalInterface
    interface Vertex {
        void emit(float x, float y, float z, float u, float v, float nx, float nz);
    }

    static void draw(boolean frame, Vertex sink) {
        // Offset the two layers slightly to avoid z-fighting when a leaf crosses a stick.
        float shift = frame ? 0 : 0.002F;
        float low = 0.05F, high = 0.95F;
        plane(sink, low + shift, low, high + shift, high, -0.707107F, 0.707107F);
        plane(sink, high + shift, high, low + shift, low, 0.707107F, -0.707107F);
        plane(sink, low + shift, high, high + shift, low, 0.707107F, 0.707107F);
        plane(sink, high + shift, low, low + shift, high, -0.707107F, -0.707107F);
    }

    private static void plane(
            Vertex sink, float x0, float z0, float x1, float z1, float nx, float nz) {
        sink.emit(x0, 0, z0, 0, 1, nx, nz);
        sink.emit(x1, 0, z1, 1, 1, nx, nz);
        sink.emit(x1, 1, z1, 1, 0, nx, nz);
        sink.emit(x0, 1, z0, 0, 0, nx, nz);
    }
}
