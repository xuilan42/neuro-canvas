package com.example.neurocanvas.port.gui;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import java.awt.Rectangle;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Meteor-style click GUI: draggable category columns with compact module rows and inline settings. */
public final class PanelGui extends Screen {
    private static final int W = PanelLayout.WIDTH;
    private static final int HEAD = PanelLayout.HEADER;
    private static final int ROW = 13;
    private static final int SET_H = 12;
    private static final int NUM_H = 17;
    private static final int BG = 0xE6121318;
    private static final int BORDER = 0x33FFFFFF;
    private static final int HEADER = 0xFF1B1E26;
    private static final int TEXT = 0xFFE6E6E6;
    private static final int DIM = 0xFF7A808C;
    private static final int HOVER = 0x22FFFFFF;
    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFFF4D4D, 0xFFFF9F43, 0xFFFFE14D, 0xFF4DFF88, 0xFF4DD2FF,
            0xFF4D7CFF, 0xFFB07CFF, 0xFFFF7AC6, 0xFF9AA4B2, 0xFF101318, 0xFF000000
    };

    private static final Map<Category, int[]> POSITIONS = new HashMap<>();
    private static boolean positionsLoaded;
    private static final Set<String> EXPANDED = new HashSet<>();

    private final Screen parent;
    private Category draggingPanel;
    private double dragOffsetX;
    private double dragOffsetY;
    private Setting draggingSetting;
    private int dragX0;
    private int dragW;
    private boolean swallowChar;
    private float open;
    private long lastNano = System.nanoTime();

    public PanelGui(Screen parent) {
        super(Component.literal("NeuroCanvas"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        if (parent != null) {
            minecraft.setScreenAndShow(parent);
        } else {
            super.onClose();
        }
    }

    @Override
    public void removed() {
        savePositions();
        GuiHost.saveModules();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        loadPositions();
        List<Category> categories = categories();
        List<Rectangle> occupied = new ArrayList<>();
        List<Category> missing = new ArrayList<>();
        for (Category category : categories) {
            int[] pos = POSITIONS.get(category);
            if (pos != null) {
                occupied.add(PanelLayout.bounds(pos[0], pos[1], panelHeight(category), width, height));
            } else {
                missing.add(category);
            }
        }
        List<Rectangle> placed = PanelLayout.placeMissing(missing.stream().map(this::panelHeight).toList(), width, height, occupied);
        for (int i = 0; i < missing.size(); i++) {
            Rectangle free = placed.get(i);
            POSITIONS.put(missing.get(i), new int[] {free.x, free.y});
        }
    }

    private List<Category> categories() {
        List<Category> out = new ArrayList<>();
        for (Category c : Category.values()) {
            if (!modulesIn(c).isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }

    private List<Module> modulesIn(Category category) {
        List<Module> out = new ArrayList<>();
        for (Module m : GuiHost.modules().modules()) {
            if (m.category() == category) {
                out.add(m);
            }
        }
        return out;
    }

    private static int categoryColor(Category category) {
        return switch (category) {
            case VISUALS -> 0xFFB07CFF;
            case HUD -> 0xFFFFC857;
            case WORLD -> 0xFF66C97A;
            case COMBAT -> 0xFFFF5C5C;
            case MOVEMENT -> 0xFF4DC4FF;
            case PLAYER -> 0xFFFF9F43;
            case MISC -> 0xFF9AA4B2;
        };
    }

    private void clampPanel(Category category) {
        int[] pos = POSITIONS.get(category);
        if (pos == null) {
            return;
        }
        int ph = panelHeight(category);
        pos[0] = Math.max(0, Math.min(Math.max(0, width - W), pos[0]));
        int maxY = Math.max(22, height - ph);
        pos[1] = Math.max(22, Math.min(maxY, pos[1]));
    }

    private int panelHeight(Category category) {
        int h = HEAD + 3;
        for (Module m : modulesIn(category)) {
            h += ROW;
            if (EXPANDED.contains(m.id())) {
                for (Setting s : m.settings()) {
                    h += s.type() == Setting.Type.NUMBER ? NUM_H : SET_H;
                }
                h += 2;
            }
        }
        return h + 2;
    }

    private String numberText(Setting s) {
        double value = s.number();
        if (value == Math.rint(value)) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private String keyName(int key) {
        return key < 0 ? "" : com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Font f = font;
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNano) / 1e9f);
        lastNano = now;
        open = Math.min(1f, open + dt * 7f);
        float ease = 1f - (1f - open) * (1f - open) * (1f - open);
        int slide = Math.round((1f - ease) * 22f);
        g.fill(0, 0, width, height, 0x4010141A);
        g.pose().pushMatrix();
        g.pose().translate((float) slide, 0f);
        mouseX -= slide;
        renderTopBar(g, mouseX, mouseY, f);

        for (Category category : categories()) {
            int[] pos = POSITIONS.get(category);
            if (pos == null) {
                continue;
            }
            clampPanel(category);
            int px = pos[0];
            int py = pos[1];
            int color = categoryColor(category);
            int ph = panelHeight(category);
            boolean panelHover = Ui.inside(mouseX, mouseY, px, py, W, ph);
            int border = panelHover ? (0xCC000000 | (color & 0xFFFFFF)) : BORDER;
            g.fill(px, py, px + W, py + ph, panelHover ? 0xF21D212A : BG);
            g.fill(px, py, px + W, py + 1, border);
            g.fill(px, py + ph - 1, px + W, py + ph, border);
            g.fill(px, py, px + 1, py + ph, border);
            g.fill(px + W - 1, py, px + W, py + ph, border);
            g.fill(px + 1, py + 1, px + W - 1, py + HEAD,
                    draggingPanel == category ? 0xFF2F3748 : panelHover ? 0xFF262C38 : HEADER);
            g.fill(px + 1, py + 1, px + 3, py + HEAD, color);
            Ui.text(g, f, category.displayName(), px + 7, py + 4, color);
            String count = String.valueOf(modulesIn(category).size());
            Ui.text(g, f, count, px + W - 6 - f.width(count), py + 4, DIM);

            int y = py + HEAD + 2;
            for (Module m : modulesIn(category)) {
                boolean hover = Ui.inside(mouseX, mouseY, px, y, W, ROW);
                if (hover) {
                    g.fill(px + 1, y, px + W - 1, y + ROW, HOVER);
                }
                boolean on = m.enabled();
                g.fill(px + 6, y + 4, px + 10, y + 8, on ? color : DIM);
                boolean expanded = EXPANDED.contains(m.id());
                int textW = W - 32;
                String key = m.keybind() >= 0 ? keyName(m.keybind()) : "";
                if (!key.isEmpty()) {
                    Ui.text(g, f, key, px + W - 14 - f.width(key), y + 2, DIM);
                    textW -= f.width(key) + 4;
                }
                Ui.text(g, f, Ui.fit(f, Lang.tr(m.name()), Math.max(10, textW)), px + 14, y + 2, on ? color : TEXT);
                if (!m.settings().isEmpty()) {
                    Ui.text(g, f, expanded ? "-" : "+", px + W - 10, y + 2, DIM);
                }
                y += ROW;
                if (!expanded) {
                    continue;
                }
                int sx = px + 14;
                int sw = W - 22;
                for (Setting s : m.settings()) {
                    int sh = s.type() == Setting.Type.NUMBER ? NUM_H : SET_H;
                    boolean shover = Ui.inside(mouseX, mouseY, px + 4, y, W - 8, sh);
                    if (shover) {
                        g.fill(px + 2, y, px + W - 2, y + sh, 0x16FFFFFF);
                    }
                    String sname = Lang.tr(s.name());
                    int accent = 0xFF4DD2FF;
                    switch (s.type()) {
                        case BOOLEAN -> {
                            boolean b = s.bool();
                            g.fill(sx, y + 3, sx + 6, y + 9, b ? accent : DIM);
                            Ui.text(g, f, Ui.fit(f, sname, sw - 10), sx + 10, y + 2, b ? TEXT : DIM);
                        }
                        case CHOICE -> {
                            String val = Lang.tr(s.choice());
                            int vw = f.width(val);
                            Ui.text(g, f, Ui.fit(f, sname, Math.max(10, sw - vw - 8)), sx, y + 2, TEXT);
                            Ui.text(g, f, val, sx + sw - vw, y + 2, accent);
                        }
                        case NUMBER -> {
                            String val = numberText(s);
                            Ui.text(g, f, Ui.fit(f, sname, Math.max(10, sw - f.width(val) - 6)), sx, y + 2, TEXT);
                            Ui.text(g, f, val, sx + sw - f.width(val), y + 2, accent);
                            double t = (s.number() - s.minimum()) / Math.max(1.0E-9, s.maximum() - s.minimum());
                            int barY = y + sh - 4;
                            g.fill(sx, barY, sx + sw, barY + 2, 0x33FFFFFF);
                            int fill = (int) Math.round(sw * Math.max(0.0, Math.min(1.0, t)));
                            if (fill > 0) {
                                g.fill(sx, barY, sx + fill, barY + 2, accent);
                            }
                        }
                        case COLOR -> {
                            int argb = s.color();
                            g.fill(sx, y + 2, sx + 8, y + 10, argb);
                            String hex = String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
                            Ui.text(g, f, Ui.fit(f, sname, Math.max(10, sw - 46)), sx + 12, y + 2, TEXT);
                            Ui.text(g, f, hex, sx + sw - f.width(hex), y + 2, DIM);
                        }
                    }
                    y += sh;
                }
                y += 2;
            }
        }
        g.pose().popMatrix();
    }

    private int topBarStart() {
        int total = font.width("Модули") + 14;
        return Math.max(8, (width - total) / 2);
    }

    private void renderTopBar(GuiGraphicsExtractor g, int mouseX, int mouseY, Font f) {
        int x = topBarStart();
        int tabW = f.width("Модули") + 14;
        g.fill(x, 3, x + tabW, 17, 0x55000000 | (0xFF4DD2FF & 0xFFFFFF));
        Ui.textCentered(g, f, "Модули", x + tabW / 2, 6, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        // Hit-test in reverse draw order when the panels overlap.
        for (Category category : categories().reversed()) {
            int[] pos = POSITIONS.get(category);
            if (pos == null) {
                continue;
            }
            clampPanel(category);
            int px = pos[0];
            int py = pos[1];
            int ph = panelHeight(category);
            if (!Ui.inside(mx, my, px, py, W, ph)) {
                continue;
            }
            if (my < py + HEAD) {
                draggingPanel = category;
                dragOffsetX = mx - px;
                dragOffsetY = my - py;
                return true;
            }
            int y = py + HEAD + 2;
            for (Module m : modulesIn(category)) {
                if (Ui.inside(mx, my, px, y, W, ROW)) {
                    if (button == 1 || mx >= px + W - 14) {
                        if (!m.settings().isEmpty()) {
                            if (!EXPANDED.remove(m.id())) {
                                EXPANDED.add(m.id());
                            }
                        }
                    } else if (button == 0) {
                        m.toggle();
                        GuiHost.saveModules();
                    }
                    return true;
                }
                y += ROW;
                if (!EXPANDED.contains(m.id())) {
                    continue;
                }
                int sx = px + 14;
                int sw = W - 22;
                for (Setting s : m.settings()) {
                    int sh = s.type() == Setting.Type.NUMBER ? NUM_H : SET_H;
                    if (Ui.inside(mx, my, px + 4, y, W - 8, sh)) {
                        clickSetting(s, mx, button, sx, sw);
                        return true;
                    }
                    y += sh;
                }
                y += 2;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void clickSetting(Setting s, double mx, int button, int sx, int sw) {
        switch (s.type()) {
            case BOOLEAN -> s.bool(!s.bool());
            case CHOICE -> {
                List<String> choices = s.choices();
                int i = choices.indexOf(s.choice());
                int step = button == 1 ? -1 : 1;
                s.choice(choices.get(Math.floorMod(i + step, choices.size())));
            }
            case NUMBER -> {
                draggingSetting = s;
                dragX0 = sx;
                dragW = sw;
                dragNumber(s, mx);
            }
            case COLOR -> {
                int argb = s.color();
                int index = 0;
                for (int i = 0; i < PALETTE.length; i++) {
                    if (PALETTE[i] == argb) {
                        index = i;
                        break;
                    }
                }
                index = Math.floorMod(index + (button == 1 ? -1 : 1), PALETTE.length);
                s.color(PALETTE[index]);
            }
        }
        GuiHost.saveModules();
    }

    private void dragNumber(Setting s, double mx) {
        double t = Math.max(0.0, Math.min(1.0, (mx - dragX0) / Math.max(1, dragW)));
        double v = s.minimum() + t * (s.maximum() - s.minimum());
        if (s.maximum() - s.minimum() > 4 && Math.rint(v) == v) {
            v = Math.rint(v);
        }
        s.number(v);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingPanel != null) {
            int[] pos = POSITIONS.get(draggingPanel);
            if (pos != null) {
                int ph = panelHeight(draggingPanel);
                int maxY = Math.max(22, height - ph);
                pos[0] = (int) Math.max(0, Math.min(Math.max(0, width - W), event.x() - dragOffsetX));
                pos[1] = (int) Math.max(22, Math.min(maxY, event.y() - dragOffsetY));
            }
            return true;
        }
        if (draggingSetting != null) {
            dragNumber(draggingSetting, event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingPanel = null;
        draggingSetting = null;
        GuiHost.saveModules();
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (swallowChar) {
            swallowChar = false;
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GuiKeys.openKey()) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return true;
    }

    private void loadPositions() {
        if (positionsLoaded) {
            return;
        }
        positionsLoaded = true;
        Path file = positionsFile();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length != 3) {
                    continue;
                }
                try {
                    Category category = Category.valueOf(parts[0]);
                    POSITIONS.put(category, new int[] {Integer.parseInt(parts[1]), Integer.parseInt(parts[2])});
                } catch (IllegalArgumentException ignored) {
                    // Skip malformed lines.
                }
            }
        } catch (IOException ignored) {
            // No saved positions yet.
        }
    }

    private void savePositions() {
        try {
            Path file = positionsFile();
            Files.createDirectories(file.getParent());
            StringBuilder out = new StringBuilder();
            for (Map.Entry<Category, int[]> entry : POSITIONS.entrySet()) {
                out.append(entry.getKey().name()).append(' ')
                        .append(entry.getValue()[0]).append(' ').append(entry.getValue()[1]).append('\n');
            }
            Files.writeString(file, out.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Positions are a convenience, not critical state.
        }
    }

    private static Path positionsFile() {
        return GuiHost.modules().configFile().resolveSibling("panel-positions.txt");
    }
}
