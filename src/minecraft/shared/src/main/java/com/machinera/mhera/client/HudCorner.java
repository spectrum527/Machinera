package com.machinera.mhera.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Persistent client preference. Coordinates are GUI pixels, not framebuffer pixels. */
public enum HudCorner implements LocalizedChoice {
    BOTTOM_LEFT(false, true),
    TOP_LEFT(false, false),
    TOP_RIGHT(true, false),
    BOTTOM_RIGHT(true, true);

    /** Keep the default opposite The One Probe and clear of chat. */
    public static final HudCorner DEFAULT = BOTTOM_RIGHT;

    /** Translation key used by both mod-list screens. */
    public static final String OPTION = "mhera.configuration.jetpackHudPosition";

    private final boolean right, bottom;

    HudCorner(boolean right, boolean bottom) {
        this.right = right;
        this.bottom = bottom;
    }

    @Override
    public Component getTranslatedName() {
        return Component.translatable(OPTION + "." + name().toLowerCase(Locale.ROOT));
    }

    int x(int screenWidth) {
        int max = Math.max(0, screenWidth - JetpackHud.WIDTH);
        return right ? Math.max(0, max - 6) : Math.min(max, 6);
    }

    int y(int screenWidth, int screenHeight, boolean effects, boolean probe) {
        int max = Math.max(0, screenHeight - JetpackHud.HEIGHT);
        if (bottom) {
            // Clear the hotbar, offhand and survival bars when either side is too narrow.
            boolean narrow = screenWidth / 2 < JetpackHud.WIDTH + 6 + 118;
            return Math.max(0, max - (narrow ? 58 : 6));
        }
        // Keep the anchor stable as the crosshair moves between machines and empty space.
        if (!right && probe) return Math.min(max, 94);
        return Math.min(max, right && effects ? 56 : 6);
    }
}
