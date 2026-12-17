package com.machinera.mhera.logistics;

import com.machinera.mhera.content.TransportSpec.Kind;
import com.machinera.mhera.logistics.TransportNode.Nozzle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws installed pipe sockets, smoothly gliding items, and animated flowing fluids on Forge 1.19.2
 * clients.
 */
@Mod.EventBusSubscriber(modid = "mhera", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PipeNozzleRenderer implements BlockEntityRenderer<TransportNode> {
    private static final ResourceLocation BRONZE = sprite("bronze");
    private static final ResourceLocation STEEL = sprite("steel");
    private final PipeNozzleModel model = new PipeNozzleModel();
    private final float[] itemPos = new float[3];
    private final float[] quadPos = new float[12];
    private final float[] quadUv = new float[8];

    private static ResourceLocation sprite(String alloy) {
        return ResourceLocation.parse("mhera:blocks/transport/" + alloy + "/nozzle");
    }

    /** Adds both independently painted metal sleeves to the block atlas. */
    @SubscribeEvent
    public static void stitch(TextureStitchEvent.Pre event) {
        if (TextureAtlas.LOCATION_BLOCKS.equals(event.getAtlas().location())) {
            event.addSprite(BRONZE);
            event.addSprite(STEEL);
        }
    }

    /** Registers the client renderer for the existing pipe block entity. */
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                TransportPlatform.type(), context -> new PipeNozzleRenderer());
    }

    @Override
    public boolean shouldRender(TransportNode node, Vec3 camera) {
        return node.hasVisualRender() && BlockEntityRenderer.super.shouldRender(node, camera);
    }

    @Override
    public void render(
            TransportNode node,
            float partialTick,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        if (node.settings != null && node.settings.color != 0) {
            pose.pushPose();
            PipeNozzleModel.trimPose(pose, node.spec.size());
            model.trim.render(
                    pose,
                    buffers.getBuffer(
                            RenderType.entityCutout(
                                    ResourceLocation.parse(
                                            "minecraft:textures/block/"
                                                    + PipeSettings.COLORS[node.settings.color]
                                                    + "_concrete.png"))),
                    light,
                    overlay);
            pose.popPose();
        }
        if (node.hasNozzles()) {
            renderNozzles(node, pose, buffers, light, overlay);
        }
        if (node.spec.kind() == Kind.ITEM_PIPE && !node.cargo.isEmpty()) {
            for (var visual : node.transit.visuals)
                renderItemCargo(node, visual, partialTick, pose, buffers, light, overlay);
        } else if (node.spec.kind() == Kind.FLUID_PIPE || node.spec.kind() == Kind.TANK) {
            renderFluidStream(node, pose, buffers, light, overlay);
        }
    }

    private void renderNozzles(
            TransportNode node, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var sprite =
                Minecraft.getInstance()
                        .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                        .apply(PipeNozzleModel.steel(node.spec) ? STEEL : BRONZE);
        var vertices = sprite.wrap(buffers.getBuffer(Sheets.cutoutBlockSheet()));
        int size = node.spec.size();
        for (var face : TransportNode.SIDES) {
            var mode = node.nozzle(face);
            if (mode == Nozzle.NONE) continue;
            pose.pushPose();
            PipeNozzleModel.position(
                    pose, size, face, TransportBlock.connected(node.getBlockState(), face));
            pose.mulPose(
                    face.getAxis().isVertical()
                            ? Vector3f.XP.rotationDegrees(-90 * face.getStepY())
                            : Vector3f.YP.rotationDegrees(-face.toYRot()));
            PipeNozzleModel.scale(pose, size);
            model.part(mode).render(pose, vertices, light, overlay);
            pose.popPose();
        }
    }

    private void renderItemCargo(
            TransportNode node,
            ItemTransit.Visual visual,
            float partialTick,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        PipeVisuals.itemPosition(node, visual, partialTick, itemPos);
        float scale = PipeVisuals.itemScale(node.spec.size());
        pose.pushPose();
        pose.translate(itemPos[0], itemPos[1], itemPos[2]);
        pose.mulPose(Vector3f.YP.rotationDegrees(PipeVisuals.itemSpinDegrees(node, partialTick)));
        pose.scale(scale, scale, scale);
        int seed = (int) node.getBlockPos().asLong();
        Minecraft.getInstance()
                .getItemRenderer()
                .renderStatic(
                        visual.stack(),
                        ItemTransforms.TransformType.FIXED,
                        light,
                        overlay,
                        pose,
                        buffers,
                        seed);
        pose.popPose();
    }

    private void renderFluidStream(
            TransportNode node, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float fill = PipeVisuals.smoothFluidFill(node);
        if (fill <= 0.004F || node.visualFluid() == null) return;
        var stack = node.visualFluid().stack(Math.max(1, node.amount));
        if (stack.isEmpty()) return;
        var fluid = stack.getFluid();
        var ext = IClientFluidTypeExtensions.of(fluid);
        ResourceLocation flowingTexture = ext.getFlowingTexture(stack);
        ResourceLocation stillTexture = ext.getStillTexture(stack);
        if (flowingTexture == null) flowingTexture = stillTexture;
        if (stillTexture == null) stillTexture = flowingTexture;
        if (flowingTexture == null) return;
        var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        TextureAtlasSprite flowingSprite = atlas.apply(flowingTexture);
        TextureAtlasSprite stillSprite =
                stillTexture.equals(flowingTexture) ? flowingSprite : atlas.apply(stillTexture);
        float flowingUvScale = flowingSprite.getWidth() > stillSprite.getWidth() ? 0.5F : 1.0F;
        boolean gas = fluid.getFluidType().isLighterThanAir();
        int tint =
                node.getLevel() != null
                        ? ext.getTintColor(
                                fluid.defaultFluidState(), node.getLevel(), node.getBlockPos())
                        : ext.getTintColor(stack);
        if ((tint & 0xFFFFFF) == 0 && (tint >>> 24) == 0) tint = 0xFFFFFFFF;
        int alpha = (tint >>> 24) & 0xFF;
        if (alpha == 0) alpha = 0xFF;
        int finalAlpha = gas ? Math.min(alpha, 0xB8) : Math.max(alpha, 0xD8);
        int red = (tint >>> 16) & 0xFF;
        int green = (tint >>> 8) & 0xFF;
        int blue = tint & 0xFF;
        int emissive = fluid.getFluidType().getLightLevel(stack);
        int fluidLight =
                emissive > 0
                        ? (light & 0xFFFF0000) | Math.max(light & 0xFFFF, emissive << 4)
                        : light;
        VertexConsumer consumer =
                buffers.getBuffer(RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS));
        PoseStack.Pose entry = pose.last();
        PipeVisuals.FluidQuadSink sink =
                (face, x0, y0, z0, x1, y1, z1, flowDir) ->
                        emitQuad(
                                entry,
                                consumer,
                                flowDir == null ? stillSprite : flowingSprite,
                                flowDir == null ? 1.0F : flowingUvScale,
                                face,
                                x0,
                                y0,
                                z0,
                                x1,
                                y1,
                                z1,
                                flowDir,
                                red,
                                green,
                                blue,
                                finalAlpha,
                                fluidLight,
                                overlay);
        if (node.spec.kind() == Kind.TANK) {
            PipeVisuals.emitTankFluidGeometry(fill, gas, sink);
        } else {
            PipeVisuals.emitFluidGeometry(
                    node.getBlockState(), node.spec.size(), fill, gas, node.fluidFlowMask, sink);
        }
    }

    private void emitQuad(
            PoseStack.Pose entry,
            VertexConsumer consumer,
            TextureAtlasSprite sprite,
            float uvScale,
            Direction face,
            float x0,
            float y0,
            float z0,
            float x1,
            float y1,
            float z1,
            Direction flowDir,
            int r,
            int g,
            int b,
            int a,
            int light,
            int overlay) {
        PipeVisuals.buildQuad(face, x0, y0, z0, x1, y1, z1, flowDir, quadPos, quadUv);
        float u0 = sprite.getU0();
        float uSpan = (sprite.getU1() - u0) * uvScale;
        float v0 = sprite.getV0();
        float vSpan = (sprite.getV1() - v0) * uvScale;
        float nx = face.getStepX();
        float ny = face.getStepY();
        float nz = face.getStepZ();
        for (int i = 0; i < 4; i++) {
            int pi = i * 3;
            int ui = i * 2;
            consumer.vertex(entry.pose(), quadPos[pi], quadPos[pi + 1], quadPos[pi + 2])
                    .color(r, g, b, a)
                    .uv(u0 + uSpan * quadUv[ui], v0 + vSpan * quadUv[ui + 1])
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(entry.normal(), nx, ny, nz)
                    .endVertex();
        }
    }
}
