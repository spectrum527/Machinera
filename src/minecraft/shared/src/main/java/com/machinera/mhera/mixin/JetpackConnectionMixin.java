package com.machinera.mhera.mixin;

import com.machinera.mhera.equipment.JetpackFlight;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Authorized thrust is supported flight on this connection, including on private LAN worlds. */
@Mixin(value = ServerGamePacketListenerImpl.class, remap = false)
abstract class JetpackConnectionMixin implements JetpackFlight.Connection {
    @Shadow(aliases = "f_9737_", remap = false)
    private int aboveGroundTickCount;

    @Override
    public void mhera$jetpackStep() {
        aboveGroundTickCount = 0;
    }
}
