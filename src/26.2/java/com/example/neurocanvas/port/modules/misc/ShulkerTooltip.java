package com.example.neurocanvas.port.modules.misc;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderHudEvent;
import com.example.neurocanvas.port.hud.HudRenderUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Shows the contents of a held shulker box in the HUD. */
public final class ShulkerTooltip extends Module {
    private final Setting maxLines;
    private final Setting showTitle;

    public ShulkerTooltip() {
        super("shulkertooltip", "ShulkerTooltip", "Shows the contents of a held shulker box in the HUD.", Category.HUD);
        maxLines = add(Setting.number("MaxLines", 9.0, 1.0, 27.0));
        showTitle = add(Setting.bool("ShowTitle", true));
    }

    @Override
    protected void onEnable() {
        listen(RenderHudEvent.class, this::render);
    }

    private void render(RenderHudEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        ItemContainerContents contents = held.get(DataComponents.CONTAINER);
        if (contents == null || contents == ItemContainerContents.EMPTY) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        int limit = (int) maxLines.number();
        contents.nonEmptyItemCopyStream().limit(limit).forEach(stack ->
                lines.add(Component.literal(stack.getHoverName().getString() + " x" + stack.getCount())));
        if (lines.isEmpty()) {
            return;
        }
        GuiGraphicsExtractor graphics = event.graphics();
        Font font = minecraft.font;
        int lineHeight = font.lineHeight + 2;
        int width = 0;
        if (showTitle.bool()) {
            width = font.width(held.getHoverName());
        }
        for (Component line : lines) {
            width = Math.max(width, font.width(line));
        }
        int boxWidth = width + 18;
        int rows = lines.size() + (showTitle.bool() ? 1 : 0);
        int boxHeight = rows * lineHeight + 12;
        int x = Math.max(8, graphics.guiWidth() - boxWidth - 8);
        int y = Math.max(8, graphics.guiHeight() - boxHeight - 8);
        HudRenderUtils.card(graphics, x, y, boxWidth, boxHeight);
        int textY = y + 6;
        if (showTitle.bool()) {
            HudRenderUtils.text(graphics, font, held.getHoverName(), x + 9, textY, HudRenderUtils.ACCENT);
            textY += lineHeight;
        }
        for (Component line : lines) {
            HudRenderUtils.text(graphics, font, line, x + 9, textY, 0xFFFFFFFF);
            textY += lineHeight;
        }
    }
}
