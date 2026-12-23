package com.machinera.mhera.mixin;

import com.machinera.mhera.equipment.ArmorEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Updates the local lightmap render state without changing the player's effects. */
@Mixin(value = LightmapRenderStateExtractor.class, remap = false)
abstract class QuantumLightmapMixin {
    @Shadow(remap = false)
    private boolean needsUpdate;

    @Unique private boolean mhera$active;

    @Inject(method = "extract", at = @At("HEAD"), remap = false)
    private void mhera$begin(LightmapRenderState state, float partialTick, CallbackInfo callback) {
        var client = Minecraft.getInstance();
        boolean active = ArmorEffects.nightVision(client.player, client.level);
        if (active != mhera$active) needsUpdate = true;
        mhera$active = active;
    }

    @Inject(method = "extract", at = @At("TAIL"), remap = false)
    private void mhera$render(LightmapRenderState state, float partialTick, CallbackInfo callback) {
        if (state.needsUpdate && mhera$active) state.nightVisionEffectIntensity = 1;
    }
}
