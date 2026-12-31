package com.example.neurocanvas.port.modules.hud;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderHudEvent;
import com.example.neurocanvas.port.hud.HudRenderUtils;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Corner list of enabled modules. */
public final class ArrayListHud extends Module {
    private static final int MARGIN = 6;

    private final Supplier<Collection<Module>> moduleSource;
    private final Setting position;
    private final Setting sort;
    private final Setting showKeybinds;
    private final Setting background;
    private final Setting accent;

    public ArrayListHud(Supplier<Collection<Module>> moduleSource) {
        super("arraylist", "ArrayList", "Shows enabled modules in a corner of the screen.", Category.HUD);
        this.moduleSource = moduleSource;
        position = add(Setting.choice("Position", "TopRight", "TopLeft", "TopRight", "BottomLeft", "BottomRight"));
        sort = add(Setting.choice("Sort", "Alphabetical", "Alphabetical", "Length"));
        showKeybinds = add(Setting.bool("ShowKeybinds", false));
        background = add(Setting.bool("Background", true));
        accent = add(Setting.color("Accent", HudRenderUtils.ACCENT));
    }

    @Override
    protected void onEnable() {
        listen(RenderHudEvent.class, this::render);
    }

    private void render(RenderHudEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        List<Module> active = new ArrayList<>();
        for (Module module : moduleSource.get()) {
            if (module != this && module.enabled()) {
                active.add(module);
            }
        }
        if (active.isEmpty()) {
            return;
        }
        if ("Length".equals(sort.choice())) {
            active.sort(Comparator.comparingInt((Module module) -> module.name().length()).reversed());
        } else {
            active.sort(Comparator.comparing(Module::name, String.CASE_INSENSITIVE_ORDER));
        }

        GuiGraphicsExtractor graphics = event.graphics();
        Font font = minecraft.font;
        int lineHeight = font.lineHeight + 2;
        boolean right = position.choice().endsWith("Right");
        boolean top = position.choice().startsWith("Top");
        int y = top
                ? MARGIN
                : Math.max(MARGIN, graphics.guiHeight() - MARGIN - active.size() * lineHeight);
        int accentColor = accent.color();
        for (Module module : active) {
            String label = module.name() + keybindSuffix(module);
            int width = font.width(label);
            // Background extends 3 px left of the text and 4 px right (2 px accent bar included),
            // so anchor the padded rect at MARGIN instead of the raw text.
            int x = right
                    ? graphics.guiWidth() - MARGIN - width - 4
                    : MARGIN + 3;
            if (background.bool()) {
                graphics.fill(x - 3, y - 1, x + width + 4, y + lineHeight - 1, 0xB010151F);
                if (right) {
                    graphics.fill(x + width + 2, y - 1, x + width + 4, y + lineHeight - 1, accentColor);
                } else {
                    graphics.fill(x - 3, y - 1, x - 1, y + lineHeight - 1, accentColor);
                }
            }
            graphics.text(font, label, x, y, 0xFFFFFFFF, true);
            y += lineHeight;
        }
    }

    private String keybindSuffix(Module module) {
        if (!showKeybinds.bool() || module.keybind() < 0) {
            return "";
        }
        String name = InputConstants.Type.KEYSYM.getOrCreate(module.keybind()).getDisplayName().getString();
        return " [" + name + "]";
    }
}
