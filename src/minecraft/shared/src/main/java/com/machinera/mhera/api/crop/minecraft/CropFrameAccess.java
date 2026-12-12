package com.machinera.mhera.api.crop.minecraft;

import com.machinera.mhera.world.CropFrames;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Placement entry for add-on farming machines that supply their own materials. */
public final class CropFrameAccess {
    private CropFrameAccess() {}

    /**
     * Place on eligible soil in an already loaded, unoccupied space. The caller owns permission
     * checks and must reserve the frame material(s), consuming them only on success.
     */
    public static boolean place(ServerLevel level, BlockPos pos, String frameId, boolean crossed) {
        return CropFrames.place(level, pos, frameId, crossed);
    }
}
