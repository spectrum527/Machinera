package com.machinera.mhera.world;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Extracts the two display layers for the general-purpose carrier on NeoForge 26.x. */
@EventBusSubscriber(modid = "mhera", value = Dist.CLIENT)
public final class CropRenderer implements BlockEntityRenderer<CropPlot, CropRenderer.State> {
    private final CropMesh<RenderType> mesh =
            new CropMesh<>(path -> RenderTypes.entityCutoutCull(WorldNative.id(path)));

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
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            CropPlot plot, State state, float tick, Vec3 camera, CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(plot, state, tick, camera, crumbling);
        state.frame = plot.usesCarrier() ? mesh.frame(plot) : null;
        state.plant = plot.usesCarrier() ? mesh.plant(plot) : null;
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.frame != null) draw(true, state.frame, pose, collector, state.lightCoords);
        if (state.plant != null) draw(false, state.plant, pose, collector, state.lightCoords);
    }

    private static void draw(
            boolean frame,
            RenderType layer,
            PoseStack pose,
            SubmitNodeCollector collector,
            int light) {
        collector.submitCustomGeometry(
                pose,
                layer,
                (entry, vertices) ->
                        CropMesh.draw(
                                frame,
                                (x, y, z, u, v, nx, nz) ->
                                        vertices.addVertex(entry.pose(), x, y, z)
                                                .setColor(255, 255, 255, 255)
                                                .setUv(u, v)
                                                .setOverlay(OverlayTexture.NO_OVERLAY)
                                                .setLight(light)
                                                .setNormal(entry, nx, 0, nz)));
    }

    static final class State extends BlockEntityRenderState {
        RenderType frame;
        RenderType plant;
    }
}
