package com.example.neurocanvas.port.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Objects;

/** A movable status card suitable for direct invocation from a HUD callback. */
public final class StatusHudCardRenderer {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("neurocanvas", "status_card");
    private static final int WIDTH = 164;
    private static final int HEIGHT = 48;
    private static final int MARGIN = 8;

    private int x = MARGIN;
    private int y = MARGIN;
    private Component title = Component.literal("Neuro Canvas");
    private Component status = Component.literal("Ready");

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void moveBy(int deltaX, int deltaY) {
        x += deltaX;
        y += deltaY;
    }

    public void setTitle(Component title) {
        this.title = Objects.requireNonNull(title, "title");
    }

    public void setStatus(Component status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    public void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        int maxX = Math.max(MARGIN, graphics.guiWidth() - WIDTH - MARGIN);
        int maxY = Math.max(MARGIN, graphics.guiHeight() - HEIGHT - MARGIN);
        int drawX = HudRenderUtils.clamp(x, MARGIN, maxX);
        int drawY = HudRenderUtils.clamp(y, MARGIN, maxY);

        HudRenderUtils.card(graphics, drawX, drawY, WIDTH, HEIGHT);
        HudRenderUtils.text(graphics, font, title, drawX + 11, drawY + 9, 0xFFFFFFFF);
        HudRenderUtils.text(graphics, font, status, drawX + 11, drawY + 25, 0xFFB8C6D9);
        graphics.fill(drawX + 11, drawY + HEIGHT - 8, drawX + WIDTH - 11, drawY + HEIGHT - 6, 0xFF233047);
        graphics.fill(drawX + 11, drawY + HEIGHT - 8, drawX + 70, drawY + HEIGHT - 6, HudRenderUtils.ACCENT);
    }
}
