package com.machinera.mhera.equipment;

import com.machinera.mhera.audio.MachineSoundConfig;
import com.machinera.mhera.client.JetpackHud;
import com.machinera.mhera.gui.PanelCanvas;
import java.util.function.IntConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Physical client input and short-lived HUD state. No client-side spending. */
public final class JetpackClient {
    private final KeyMapping mode;
    private final KeyMapping boost;
    private int held, sent, interval;
    private static boolean coasting;
    private static JetpackFrame latest;
    private static int visibleUntil;
    private net.minecraft.client.player.LocalPlayer session;

    /** Key names stay stable so that custom bindings survive the update. */
    public JetpackClient(KeyMapping mode, KeyMapping boost) {
        this.mode = mode;
        this.boost = boost;
    }

    /** A long press fires once after half a second. Releasing it cannot cycle the mode. */
    public void tick(IntConsumer send, boolean grounded) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player != session || send == null) {
            session = player;
            latest = null;
            held = sent = interval = 0;
        }
        if (player == null || send == null) return;
        boolean worn = JetpackFlight.equipped(player);
        // During a normal unpowered coast there are no new thrust frames. Keep its
        // last gauge until touchdown, but do not revive a faded HUD on the next jump.
        if (grounded) coasting = false;
        else if (latest != null && coasting) visibleUntil = player.tickCount + 18;
        boolean clicked = false;
        while (mode.consumeClick()) clicked = true;
        int edges = 0;
        if (!worn) {
            latest = null;
            held = 0;
        } else if (mode.isDown()) {
            if (++held == 10) {
                edges = JetpackFlight.POWER;
                latest = null;
            }
        } else {
            if (held < 10 && (held > 0 || clicked)) edges = JetpackFlight.CYCLE;
            held = 0;
        }
        int keys = 0;
        if (worn && client.options.keyJump.isDown()) {
            keys |= JetpackFlight.JUMP;
            if (client.options.keyShift.isDown()) keys |= JetpackFlight.CROUCH;
        }
        if (boost.isDown() && ArmorEffects.hasBoostBoots(player)) keys |= JetpackFlight.BOOST;
        if (edges != 0 || keys != sent || keys != 0 && ++interval >= 5) {
            send.accept(keys | edges);
            sent = keys;
            interval = 0;
        }
    }

    /** Called only by the authenticated server-to-client play channel on the game thread. */
    public static void receive(JetpackFrame frame) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.getId() != frame.playerId() || !JetpackFlight.equipped(player))
            return;
        player.setDeltaMovement(frame.apply(player.getDeltaMovement()));
        player.resetFallDistance();
        latest = frame;
        coasting =
                frame.mode() == com.machinera.mhera.content.Jetpack.Mode.NORMAL
                        && !frame.emergency();
        visibleUntil = player.tickCount + 18;
    }

    /** Compact fuel gauge, mode and high-speed readout, fading over the last half second. */
    public static void draw(PanelCanvas canvas) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (latest == null || p == null || p.tickCount >= visibleUntil) return;
        int alpha = Math.min(255, (visibleUntil - p.tickCount) * 25);
        var window = mc.getWindow();
        JetpackHud.draw(
                canvas,
                mc.font,
                latest,
                alpha,
                MachineSoundConfig.jetpackHudPosition(),
                window.getGuiScaledWidth(),
                window.getGuiScaledHeight(),
                !p.getActiveEffects().isEmpty());
    }
}
