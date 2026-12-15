package com.machinera.mhera.mixin;

import com.machinera.mhera.migration.WorldMigration;
import java.io.IOException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gate dedicated server startup before level.dat, registries, and data packs are consumed. */
@Mixin(value = LevelStorageSource.class, remap = false)
abstract class ServerWorldAccessMixin {
    @Inject(
            method = {"validateAndCreateAccess", "m_289864_", "createAccess", "m_78260_"},
            at = @At("RETURN"),
            remap = false)
    private void mhera$checkWorld(String id, CallbackInfoReturnable<LevelStorageAccess> result)
            throws IOException {
        WorldMigration.prepare(result.getReturnValue());
    }
}
