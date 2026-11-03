package com.example.neurocanvas.port.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Small extractor-only primitives shared by the native HUD renderers. */
public final class HudRenderUtils {
    public static final int CARD_BACKGROUND = 0xDE10151F;
    public static final int CARD_BORDER = 0xFF35445E;
    public static final int ACCENT = 0xFF79D9FF;

    private HudRenderUtils() {
    }

    public static void card(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, CARD_BACKGROUND);
        graphics.outline(x, y, width, height, CARD_BORDER);
        graphics.fill(x, y, x + 3, y + height, ACCENT);
    }

    public static void text(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
        graphics.text(font, text, x, y, color, true);
    }

    public static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(value, maximum));
    }
}
