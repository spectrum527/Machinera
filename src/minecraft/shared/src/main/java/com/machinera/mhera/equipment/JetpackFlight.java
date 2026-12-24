package com.machinera.mhera.equipment;

import com.machinera.mhera.compat.CuriosBack;
import com.machinera.mhera.content.Jetpack.Mode;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Server flight controller. Clients report keys, never energy, speed, position or damage. */
public final class JetpackFlight {
    /** Scoped to a single approved movement step on this player's connection. */
    public interface Connection {
        /** Clears accumulated unsupported airtime without changing player flight abilities. */
        void mhera$jetpackStep();
    }

    static final int JUMP = 1, CROUCH = 2, CYCLE = 4, POWER = 8, BOOST = 16;
    private final Map<ServerPlayer, Pilot> pilots = new WeakHashMap<>();
    private final Map<ServerPlayer, Integer> boosts = new WeakHashMap<>();
    private final BiConsumer<ServerPlayer, JetpackFrame> send;
    private final BiConsumer<ServerPlayer, Component> overlay;
    private final BiConsumer<ServerPlayer, Float> impact;

    /** Loader hooks are only responsible for packet delivery and native effects. */
    public JetpackFlight(
            BiConsumer<ServerPlayer, JetpackFrame> send,
            BiConsumer<ServerPlayer, Component> overlay,
            BiConsumer<ServerPlayer, Float> impact) {
        this.send = send;
        this.overlay = overlay;
        this.impact = impact;
    }

    private static final class Pilot {
        Mode mode = Mode.NORMAL;
        boolean enabled = true, reverse, backup, warned, emergency, empty;
        int until;
        Vec3 momentum;
        Vec3 lastPosition;
    }

    /** Checks both body and functional back slots, excluding purely cosmetic gear. */
    public static boolean equipped(LivingEntity wearer) {
        return !CuriosBack.preferChest(wearer, stack -> JetpackSupply.read(stack) != null)
                .isEmpty();
    }

    /** The independent quantum boots shortcut still requires an actual jump. */
    public void jump(ServerPlayer player) {
        if (boosts.getOrDefault(player, -1) >= player.tickCount) ArmorEffects.boost(player);
    }

    /** Updates short-lived key levels and consumes each power or mode edge just once. */
    public void accept(ServerPlayer player, int keys) {
        if ((keys & BOOST) != 0 && ArmorEffects.hasBoostBoots(player))
            boosts.put(player, player.tickCount + 12);
        else boosts.remove(player);
        var state = pilots.get(player);
        var equipment = JetpackSupply.select(player, state == null ? Mode.NORMAL : state.mode);
        if (equipment == null) {
            pilots.remove(player);
            return;
        }
        if (state == null) {
            state = new Pilot();
            pilots.put(player, state);
        }
        state.until = (keys & JUMP) != 0 ? player.tickCount + 12 : 0;
        state.reverse = (keys & (JUMP | CROUCH)) == (JUMP | CROUCH);
        var kind = equipment.source().kind();
        state.mode = kind.supported(state.mode);
        if ((keys & POWER) != 0) {
            state.enabled = !state.enabled;
            state.momentum = null;
            overlay.accept(player, state.enabled ? label(state.mode) : message("off"));
        } else if ((keys & CYCLE) != 0 && state.enabled) {
            state.mode = kind.next(state.mode);
            state.momentum = null;
            overlay.accept(player, label(state.mode));
        }
    }

    static Component label(Mode mode) {
        return message(
                switch (mode) {
                    case NORMAL -> "normal";
                    case HOVER -> "hover";
                    case HIGH_SPEED -> "high_speed";
                });
    }

    static Component message(String suffix) {
        return Component.translatable("item.mhera.jetpack." + suffix);
    }

    /** Runs exactly once at the end of a server player tick, even in an integrated world. */
    public void tick(ServerPlayer player, ServerLevel level) {
        var state = pilots.get(player);
        if (state == null) return;
        var equipment = JetpackSupply.select(player, state.mode);
        if (equipment == null || !player.isAlive()) {
            pilots.remove(player);
            return;
        }
        var pack = equipment.source();
        var kind = pack.kind();
        boolean thrust = state.until > 0 && player.tickCount <= state.until;
        boolean grounded = ArmorPlatform.grounded(player);
        Vec3 pos = player.position();
        Vec3 step =
                state.lastPosition == null
                        ? player.getDeltaMovement()
                        : pos.subtract(state.lastPosition);
        state.lastPosition = pos;
        if (!state.enabled
                || player.isPassenger()
                || player.isSpectator()
                || player.isUnderWater()
                || player.getAbilities().flying
                || player.isFallFlying()) {
            state.momentum = null;
            state.until = 0;
            return;
        }
        var supported = kind.supported(state.mode);
        if (equipment.backup() && (!state.backup || supported != state.mode)) {
            overlay.accept(
                    player, Component.translatable("item.mhera.jetpack.backup", label(supported)));
            state.warned = false;
        } else if (supported != state.mode) overlay.accept(player, label(supported));
        state.mode = supported;
        state.backup = equipment.backup();
        if (state.mode != Mode.HIGH_SPEED || grounded) state.momentum = null;
        if (grounded) state.emergency = false;
        boolean reverse = thrust && state.reverse && state.mode != Mode.NORMAL;
        if (grounded && (!thrust || reverse)) return;
        if (!thrust && state.mode == Mode.NORMAL && !state.emergency) return;

        boolean creative = player.isCreative();
        int cost = kind.cost(state.mode);
        boolean emergency =
                equipment.last() && !creative && pack.available() < kind.reserve() + cost;
        if (emergency && grounded) {
            if (!state.empty)
                overlay.accept(
                        player,
                        message(pack.available() < kind.cost(Mode.HOVER) ? "empty" : "reserve"));
            state.empty = true;
            return;
        }
        boolean gliding = state.mode == Mode.HIGH_SPEED && !thrust && !emergency;
        Mode payment = emergency ? Mode.HOVER : state.mode;
        if (!gliding && !pack.pay(payment, creative)) {
            if (!state.empty) overlay.accept(player, message("empty"));
            state.empty = true;
            state.momentum = null;
            state.emergency = false;
            return;
        }
        state.empty = false;
        int gauge = pack.gauge(gliding || creative ? 0 : kind.cost(payment));
        if (emergency && !state.emergency) overlay.accept(player, message("reserve"));
        else if (gauge < 1000 && !state.warned && !emergency)
            overlay.accept(player, message("low"));
        state.warned = gauge < 1000;
        state.emergency = emergency;
        Vec3 target = Vec3.ZERO;
        if (emergency) {
            target = new Vec3(0, -.15, 0);
            state.momentum = null;
        } else if (state.mode == Mode.HOVER) {
            target = new Vec3(0, reverse ? -.15 : thrust ? .22 : 0, 0);
        } else if (state.mode == Mode.HIGH_SPEED) {
            Vec3 velocity = state.momentum;
            if (velocity == null) {
                velocity = step.lengthSqr() > 4 ? Vec3.ZERO : step;
                if (grounded) velocity = JetpackMotion.vertical(velocity, 0);
            } else {
                velocity = collide(player, level, velocity);
            }
            target = JetpackMotion.jet(velocity, player.getLookAngle(), thrust, reverse, grounded);
            state.momentum = target;
        }
        var frame = new JetpackFrame(player.getId(), state.mode, emergency, gauge, target);
        player.setDeltaMovement(frame.apply(player.getDeltaMovement()));
        player.resetFallDistance();
        if (player.connection instanceof Connection connection) connection.mhera$jetpackStep();
        send.accept(player, frame);
    }

    private Vec3 collide(ServerPlayer player, ServerLevel level, Vec3 velocity) {
        // Use the server's actual wall contact. A key release, a turn, and the brake must
        // never inflict impact damage. Keep the component parallel to a glancing collision.
        var box = player.getBoundingBox().deflate(.001);
        boolean hitX =
                velocity.x != 0
                        && !level.noCollision(
                                player, box.move(Math.copySign(.025, velocity.x), 0, 0));
        boolean hitZ =
                velocity.z != 0
                        && !level.noCollision(
                                player, box.move(0, 0, Math.copySign(.025, velocity.z)));
        if (!hitX && !hitZ) return velocity;
        float amount =
                JetpackMotion.impact(Math.hypot(hitX ? velocity.x : 0, hitZ ? velocity.z : 0));
        if (amount > 0) impact.accept(player, amount);
        return new Vec3(hitX ? 0 : velocity.x, velocity.y, hitZ ? 0 : velocity.z);
    }
}
