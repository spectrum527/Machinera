package com.machinera.mhera.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws only the general-purpose crop carrier and leaves existing static models untouched. */
@Mod.EventBusSubscriber(modid = "mhera", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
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
                        vertices.vertex(entry.pose(), x, y, z)
                                .color(255, 255, 255, 255)
                                .uv(u, v)
                                .overlayCoords(overlay)
                                .uv2(light)
                                .normal(entry.normal(), nx, 0, nz)
                                .endVertex());
    }
}
