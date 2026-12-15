package com.machinera.mhera.mixin;

import com.machinera.mhera.migration.WorldMigration;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Use the vanilla failed-access path before the integrated server reads any level data. */
@Mixin(value = WorldOpenFlows.class, remap = false)
abstract class ClientWorldAccessMixin {
    @Inject(
            method = {"createWorldAccess", "m_233155_"},
            at = @At("RETURN"),
            cancellable = true,
            remap = false)
    private void mhera$checkWorld(String id, CallbackInfoReturnable<LevelStorageAccess> result) {
        if (result.getReturnValue() == null) return;
        try {
            WorldMigration.prepare(result.getReturnValue());
        } catch (IOException failure) {
            result.setReturnValue(null);
            SystemToast.onWorldAccessFailure(
                    Minecraft.getInstance(), id + " (Machinera: logs/latest.log)");
        }
    }
}
