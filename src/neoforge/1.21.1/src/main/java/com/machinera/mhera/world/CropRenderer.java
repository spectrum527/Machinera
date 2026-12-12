package com.machinera.mhera.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws only the general-purpose crop carrier and leaves existing static models untouched. */
@EventBusSubscriber(modid = "mhera", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CropRenderer implements BlockEntityRenderer<CropPlot> {
    private final CropMesh<RenderType> mesh =
            new CropMesh<>(path -> RenderType.entityCutout(WorldNative.id(path)));

    /** Binds the client renderer to the shared crop block entity type. */
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(WorldPlatform.plotType(), context -> new CropRenderer());
    }

    @Override
    public boolean shouldRender(CropPlot plot, Vec3 camera) {
        return plot.usesCarrier() && BlockEntityRenderer.super.shouldRender(plot, camera);
    }

    @Override
    public void render(
            CropPlot plot,
            float tick,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        if (!plot.usesCarrier()) return;
        draw(true, pose.last(), buffers.getBuffer(mesh.frame(plot)), light, overlay);
        var plant = mesh.plant(plot);
        if (plant != null) draw(false, pose.last(), buffers.getBuffer(plant), light, overlay);
    }

    private static void draw(
            boolean frame, PoseStack.Pose entry, VertexConsumer vertices, int light, int overlay) {
        CropMesh.draw(
                frame,
                (x, y, z, u, v, nx, nz) ->
                        vertices.addVertex(entry.pose(), x, y, z)
                                .setColor(255, 255, 255, 255)
                                .setUv(u, v)
                                .setOverlay(overlay)
                                .setLight(light)
                                .setNormal(entry, nx, 0, nz));
    }
}
