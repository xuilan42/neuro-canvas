package com.example.neurocanvas.port.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Objects;

/** Extractor-only animated toast for the currently playing track or activity. */
public final class NowPlayingToastRenderer {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("neurocanvas", "now_playing");
    private static final long ENTER_DURATION_MS = 250L;
    private static final long DISPLAY_DURATION_MS = 4_000L;
    private static final long EXIT_DURATION_MS = 350L;
    private static final int WIDTH = 224;
    private static final int HEIGHT = 52;
    private static final int MARGIN = 10;

    private Component title = Component.literal("Nothing playing");
    private Component artist = Component.empty();
    private long startedAtMs = Long.MIN_VALUE;

    public void show(Component title, Component artist) {
        this.title = Objects.requireNonNull(title, "title");
        this.artist = Objects.requireNonNull(artist, "artist");
        startedAtMs = System.currentTimeMillis();
    }

    public void hide() {
        startedAtMs = Long.MIN_VALUE;
    }

    public boolean isVisible() {
        return startedAtMs != Long.MIN_VALUE;
    }

    public void render(GuiGraphicsExtractor graphics) {
        if (!isVisible()) {
            return;
        }

        long elapsed = Math.max(0L, System.currentTimeMillis() - startedAtMs);
        long totalDuration = ENTER_DURATION_MS + DISPLAY_DURATION_MS + EXIT_DURATION_MS;
        if (elapsed >= totalDuration) {
            hide();
            return;
        }

        float visibility = visibility(elapsed);
        int x = graphics.guiWidth() - MARGIN - WIDTH + Math.round((1.0F - visibility) * (WIDTH + MARGIN));
        int y = MARGIN;
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;

        HudRenderUtils.card(graphics, x, y, WIDTH, HEIGHT);
        graphics.fill(x + 12, y + 14, x + 35, y + 37, 0xFF1C2C43);
        graphics.fill(x + 20, y + 18, x + 23, y + 33, HudRenderUtils.ACCENT);
        graphics.fill(x + 16, y + 24, x + 27, y + 27, HudRenderUtils.ACCENT);
        HudRenderUtils.text(graphics, font, Component.literal("NOW PLAYING"), x + 44, y + 8, HudRenderUtils.ACCENT);
        HudRenderUtils.text(graphics, font, title, x + 44, y + 21, 0xFFFFFFFF);
        HudRenderUtils.text(graphics, font, artist, x + 44, y + 35, 0xFFB8C6D9);
    }

    private static float visibility(long elapsed) {
        if (elapsed < ENTER_DURATION_MS) {
            return elapsed / (float) ENTER_DURATION_MS;
        }
        long exitStart = ENTER_DURATION_MS + DISPLAY_DURATION_MS;
        if (elapsed > exitStart) {
            return 1.0F - (elapsed - exitStart) / (float) EXIT_DURATION_MS;
        }
        return 1.0F;
    }
}
