package com.example.neurocanvas.port.modules.hud;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderHudEvent;
import com.example.neurocanvas.port.hud.HudRenderUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Compact info card with coordinates, facing, FPS, speed, biome and health. */
public final class HudInfo extends Module {
    private static final int MARGIN = 8;

    private final Setting position;
    private final Setting showCoords;
    private final Setting showDirection;
    private final Setting showFps;
    private final Setting showSpeed;
    private final Setting showBiome;
    private final Setting showHealth;
    private final Setting background;
    private final Setting accent;

    public HudInfo() {
        super("hudinfo", "HUD Info", "Compact client info card: coordinates, FPS, speed, biome and health.", Category.HUD);
        position = add(Setting.choice("Position", "BottomLeft", "TopLeft", "TopRight", "BottomLeft", "BottomRight"));
        showCoords = add(Setting.bool("Coords", true));
        showDirection = add(Setting.bool("Direction", true));
        showFps = add(Setting.bool("Fps", true));
        showSpeed = add(Setting.bool("Speed", true));
        showBiome = add(Setting.bool("Biome", false));
        showHealth = add(Setting.bool("Health", false));
        background = add(Setting.bool("Background", true));
        accent = add(Setting.color("Accent", HudRenderUtils.ACCENT));
    }

    @Override
    protected void onEnable() {
        listen(RenderHudEvent.class, this::render);
    }

    private void render(RenderHudEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        if (showCoords.bool()) {
            lines.add(Component.literal(String.format(Locale.ROOT, "XYZ %.1f / %.1f / %.1f",
                    player.getX(), player.getY(), player.getZ())));
        }
        if (showDirection.bool()) {
            lines.add(Component.literal("Facing " + facing(player.getYRot())));
        }
        if (showFps.bool()) {
            lines.add(Component.literal("FPS " + minecraft.getFps()));
        }
        if (showSpeed.bool()) {
            Vec3 movement = player.getDeltaMovement();
            double speed = Math.sqrt(movement.x * movement.x + movement.z * movement.z) * 20.0;
            lines.add(Component.literal(String.format(Locale.ROOT, "Speed %.2f b/s", speed)));
        }
        if (showBiome.bool()) {
            String biome = minecraft.level.getBiome(player.blockPosition()).getRegisteredName();
            lines.add(Component.literal("Biome " + biome.replace("minecraft:", "")));
        }
        if (showHealth.bool()) {
            lines.add(Component.literal(String.format(Locale.ROOT, "HP %.1f / %.1f", player.getHealth(), player.getMaxHealth())));
        }
        if (lines.isEmpty()) {
            return;
        }

        GuiGraphicsExtractor graphics = event.graphics();
        Font font = minecraft.font;
        int lineHeight = font.lineHeight + 2;
        int textWidth = 0;
        for (Component line : lines) {
            textWidth = Math.max(textWidth, font.width(line));
        }
        int boxWidth = textWidth + 16;
        int boxHeight = lines.size() * lineHeight + 10;
        int[] origin = anchor(position.choice(), graphics.guiWidth(), graphics.guiHeight(), boxWidth, boxHeight);
        int x = origin[0];
        int y = origin[1];
        if (background.bool()) {
            graphics.fill(x, y, x + boxWidth, y + boxHeight, HudRenderUtils.CARD_BACKGROUND);
            graphics.outline(x, y, boxWidth, boxHeight, HudRenderUtils.CARD_BORDER);
            graphics.fill(x, y, x + 3, y + boxHeight, accent.color());
        }
        int textX = x + 9;
        int textY = y + 5;
        for (Component line : lines) {
            HudRenderUtils.text(graphics, font, line, textX, textY, 0xFFFFFFFF);
            textY += lineHeight;
        }
    }

    private static int[] anchor(String position, int screenWidth, int screenHeight, int width, int height) {
        int x = switch (position) {
            case "TopRight", "BottomRight" -> screenWidth - MARGIN - width;
            default -> MARGIN;
        };
        int y = switch (position) {
            case "BottomLeft", "BottomRight" -> screenHeight - MARGIN - height;
            default -> MARGIN;
        };
        return new int[] {Math.max(0, x), Math.max(0, y)};
    }

    private static String facing(float yaw) {
        float normalized = ((yaw % 360.0F) + 360.0F) % 360.0F;
        if (normalized >= 315.0F || normalized < 45.0F) {
            return "South (+Z)";
        }
        if (normalized < 135.0F) {
            return "West (-X)";
        }
        if (normalized < 225.0F) {
            return "North (-Z)";
        }
        return "East (+X)";
    }
}
