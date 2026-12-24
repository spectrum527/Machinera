package com.machinera.mhera.equipment;

import com.machinera.mhera.content.Jetpack.Mode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** Server-authorized flight step. Vertical steps never transmit the server's stale X/Z. */
public record JetpackFrame(int playerId, Mode mode, boolean emergency, int gauge, Vec3 velocity) {
    /** Only powered jet flight and its glide own the entire velocity. */
    public boolean vector() {
        return mode == Mode.HIGH_SPEED && !emergency;
    }

    /** Preserves live strafing, sprinting and external knockback on vertical steps. */
    public Vec3 apply(Vec3 current) {
        if (vector()) return velocity;
        double y = mode == Mode.NORMAL && !emergency ? Math.min(.45, current.y + .16) : velocity.y;
        return JetpackMotion.vertical(current, y);
    }

    /** Fixed fields, with X and Z present only in high-speed flight. */
    public void write(FriendlyByteBuf out) {
        out.writeVarInt(playerId);
        out.writeEnum(mode);
        out.writeBoolean(emergency);
        out.writeShort(gauge);
        out.writeFloat((float) velocity.y);
        if (vector()) {
            out.writeFloat((float) velocity.x);
            out.writeFloat((float) velocity.z);
        }
    }

    /** Decodes a flight response on the receiving client. */
    public static JetpackFrame read(FriendlyByteBuf in) {
        int player = in.readVarInt();
        var mode = in.readEnum(Mode.class);
        boolean emergency = in.readBoolean();
        int gauge = in.readUnsignedShort();
        double y = in.readFloat();
        var motion =
                mode == Mode.HIGH_SPEED && !emergency
                        ? new Vec3(in.readFloat(), y, in.readFloat())
                        : new Vec3(0, y, 0);
        return new JetpackFrame(player, mode, emergency, gauge, motion);
    }
}
