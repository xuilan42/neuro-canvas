package com.example.neurocanvas.gui;

import com.example.neurocanvas.client.NeuroCanvasClient;
import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Interface;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.ModuleManager;
import com.example.neurocanvas.module.Setting;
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
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Meteor-style click GUI: draggable category columns with compact module rows, inline settings
 * and top section tabs. The classic window menu is still available through the "Окно" button.
 */
public final class PanelGui extends Screen {
    private static final int W = 152;
    private static final int HEAD = 16;
    private static final int ROW = 13;
    private static final int SET_H = 12;
    private static final int NUM_H = 17;
    private static final int CW = 248;
    private static final String[] TOP_TABS = {"Модули", "Косметика", "Друзья", "NeuroConfig", "Конфиги"};
    private static final int BG = 0xE6121318;
    private static final int BG_HOVER = 0xF21D212A;
    private static final int BORDER = 0x33FFFFFF;
    private static final int HEADER = 0xFF1B1E26;
    private static final int HEADER_HOVER = 0xFF262C38;
    private static final int TEXT = 0xFFE6E6E6;
    private static final int DIM = 0xFF7A808C;
    private static final int HOVER = 0x26FFFFFF;
    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFFF4D4D, 0xFFFF9F43, 0xFFFFE14D, 0xFF4DFF88, 0xFF4DD2FF,
            0xFF4D7CFF, 0xFFB07CFF, 0xFFFF7AC6, 0xFF9AA4B2, 0xFF101318, 0xFF000000
    };

    private static final Map<Category, int[]> POSITIONS = new HashMap<>();
    private static boolean positionsLoaded;
    private static final Set<String> EXPANDED = new HashSet<>();
    private static int activeTab;

    private Screen parent;
    private Category draggingPanel;
    private double dragOffsetX;
    private double dragOffsetY;
    private Setting draggingSetting;
    private int dragX0;
    private int dragW;
    private boolean swallowChar;

    private final TextBox presetBox = new TextBox("Название пресета", 24, false);
    private float open;
    private long lastNano = System.nanoTime();
    private String selectedPreset = "";
    private String configStatus = "";
    private final List<String> presets = new ArrayList<>();
    private int presetScroll;

    public PanelGui() {
        super(Text.literal("NeuroCanvas"));
    }

    public PanelGui(Screen parent) {
        this();
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (client != null && parent != null) {
            client.setScreen(parent);
        } else {
            super.close();
        }
    }

    @Override
    public void removed() {
        savePositions();
        saveConfig();
    }

    @Override
    protected void init() {
        loadPositions();
        int x = 8;
        int y = 22;
        int rowHeight = Math.max(120, height / 2 - 8);
        for (Category category : allCategories()) {
            if (!POSITIONS.containsKey(category)) {
                if (x + W > width - 4 && x > 8) {
                    x = 8;
                    y += rowHeight;
                }
                POSITIONS.put(category, new int[] {x, Math.max(22, y)});
                x += W + 6;
            }
        }
        if (activeTab == 4) {
            refreshPresets();
        }
    }

    private List<Category> allCategories() {
        List<Category> out = new ArrayList<>();
        for (Category c : Category.values()) {
            if (c != Category.CONFIG && !modulesIn(c).isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }

    private List<Category> visibleCategories() {
        List<Category> out = new ArrayList<>();
        if (activeTab == 4) {
            return out;
        }
        for (Category c : allCategories()) {
            if (activeTab == 0) {
                if (c != Category.COSMETICS && c != Category.FRIENDS && c != Category.AI) {
                    out.add(c);
                }
            } else {
                Category wanted = switch (activeTab) {
                    case 1 -> Category.COSMETICS;
                    case 2 -> Category.FRIENDS;
                    default -> Category.AI;
                };
                if (c == wanted) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    private List<Module> modulesIn(Category category) {
        List<Module> out = new ArrayList<>();
        for (Module m : NeuroCanvasClient.modules().all()) {
            if (m.category == category) {
                out.add(m);
            }
        }
        return out;
    }

    private static int categoryColor(Category category) {
        return switch (category) {
            case VISUALS -> 0xFFB07CFF;
            case COSMETICS -> 0xFFFF7AC6;
            case COMBAT -> 0xFFFF5C5C;
            case WORLD -> 0xFF66C97A;
            case HUD -> 0xFFFFC857;
            case FRIENDS -> 0xFF57D3C4;
            case MISC -> 0xFF9AA4B2;
            case AI -> 0xFF7FD1FF;
            case CONFIG -> 0xFF9AA4B2;
        };
    }

    private int panelHeight(Category category) {
        int h = HEAD + 3;
        for (Module m : modulesIn(category)) {
            h += ROW;
            if (EXPANDED.contains(m.name)) {
                for (Setting s : m.settings) {
                    h += s.kind == Setting.Kind.NUMBER ? NUM_H : SET_H;
                }
                h += 2;
            }
        }
        return h + 2;
    }

    private String clip(String text, int maxWidth) {
        if (Ui.width(textRenderer, text) <= maxWidth) {
            return text;
        }
        String cut = text;
        while (cut.length() > 1 && Ui.width(textRenderer, cut + "…") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "…";
    }

    private String numberText(Setting s) {
        if (s.value == Math.rint(s.value)) {
            return String.valueOf((long) Math.rint(s.value));
        }
        return String.format(Locale.ROOT, "%.2f", s.value);
    }

    private String keyName(int key) {
        return key < 0 ? "" : InputUtil.fromKeyCode(key, 0).getLocalizedText().getString();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNano) / 1e9f);
        lastNano = now;
        open = Math.min(1f, open + dt * 7f);
        float ease = 1f - (1f - open) * (1f - open) * (1f - open);
        int slide = Math.round((1f - ease) * 22f);
        // Full-screen backdrop: gives a calm dark canvas and repaints the whole area each frame.
        ctx.fill(0, 0, width, height, 0x4010141A);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(slide, 0, 0);
        int acc = Interface.theme().accent();
        renderTopBar(ctx, mouseX - slide, mouseY, acc);

        if (activeTab == 4) {
            renderConfigs(ctx, mouseX - slide, mouseY);
            ctx.getMatrices().pop();
            return;
        }
        mouseX -= slide;

        for (Category category : visibleCategories()) {
            int[] pos = POSITIONS.get(category);
            if (pos == null) {
                continue;
            }
            int px = pos[0];
            int py = pos[1];
            int color = categoryColor(category);
            int ph = panelHeight(category);
            boolean panelHover = inside(mouseX, mouseY, px, py, W, ph);
            int border = panelHover ? (0xCC000000 | (color & 0xFFFFFF)) : BORDER;
            ctx.fill(px, py, px + W, py + ph, panelHover ? BG_HOVER : BG);
            ctx.fill(px, py, px + W, py + 1, border);
            ctx.fill(px, py + ph - 1, px + W, py + ph, border);
            ctx.fill(px, py, px + 1, py + ph, border);
            ctx.fill(px + W - 1, py, px + W, py + ph, border);
            int headerColor = draggingPanel == category ? 0xFF2F3748 : panelHover ? HEADER_HOVER : HEADER;
            ctx.fill(px + 1, py + 1, px + W - 1, py + HEAD, headerColor);
            ctx.fill(px + 1, py + 1, px + 3, py + HEAD, color);
            Ui.text(ctx, textRenderer, category.label, px + 7, py + 4, color);
            String count = String.valueOf(modulesIn(category).size());
            Ui.text(ctx, textRenderer, count, px + W - 6 - Ui.width(textRenderer, count), py + 4, DIM);

            int y = py + HEAD + 2;
            for (Module m : modulesIn(category)) {
                boolean hover = inside(mouseX, mouseY, px, y, W, ROW);
                if (hover) {
                    ctx.fill(px + 1, y, px + W - 1, y + ROW, HOVER);
                }
                boolean on = m.enabled;
                ctx.fill(px + 6, y + 4, px + 10, y + 8, on ? color : DIM);
                boolean expanded = EXPANDED.contains(m.name);
                int textW = W - 32;
                String key = m.key >= 0 ? keyName(m.key) : "";
                if (!key.isEmpty()) {
                    Ui.text(ctx, textRenderer, key, px + W - 14 - Ui.width(textRenderer, key), y + 2, DIM);
                    textW -= Ui.width(textRenderer, key) + 4;
                }
                Ui.text(ctx, textRenderer, clip(m.name, Math.max(10, textW)), px + 14, y + 2, on ? color : TEXT);
                if (!m.settings.isEmpty()) {
                    Ui.text(ctx, textRenderer, expanded ? "-" : "+", px + W - 10, y + 2, DIM);
                }
                y += ROW;
                if (!expanded) {
                    continue;
                }
                int sx = px + 14;
                int sw = W - 22;
                for (Setting s : m.settings) {
                    int sh = s.kind == Setting.Kind.NUMBER ? NUM_H : SET_H;
                    boolean shover = inside(mouseX, mouseY, px + 4, y, W - 8, sh);
                    if (shover) {
                        ctx.fill(px + 2, y, px + W - 2, y + sh, 0x16FFFFFF);
                    }
                    switch (s.kind) {
                        case BOOL -> {
                            boolean b = s.on();
                            ctx.fill(sx, y + 3, sx + 6, y + 9, b ? acc : DIM);
                            Ui.text(ctx, textRenderer, clip(s.name, sw - 10), sx + 10, y + 2, b ? TEXT : DIM);
                        }
                        case CHOICE -> {
                            String val = s.option();
                            int vw = Ui.width(textRenderer, val);
                            Ui.text(ctx, textRenderer, clip(s.name, Math.max(10, sw - vw - 8)), sx, y + 2, TEXT);
                            Ui.text(ctx, textRenderer, val, sx + sw - vw, y + 2, acc);
                        }
                        case NUMBER -> {
                            String val = numberText(s);
                            Ui.text(ctx, textRenderer, clip(s.name, Math.max(10, sw - Ui.width(textRenderer, val) - 6)), sx, y + 2, TEXT);
                            Ui.text(ctx, textRenderer, val, sx + sw - Ui.width(textRenderer, val), y + 2, acc);
                            double t = (s.value - s.min) / Math.max(1.0E-9, s.max - s.min);
                            int barY = y + sh - 4;
                            ctx.fill(sx, barY, sx + sw, barY + 2, 0x33FFFFFF);
                            int fill = (int) Math.round(sw * Math.max(0.0, Math.min(1.0, t)));
                            if (fill > 0) {
                                ctx.fill(sx, barY, sx + fill, barY + 2, acc);
                            }
                        }
                        case COLOR -> {
                            int argb = s.argb();
                            ctx.fill(sx, y + 2, sx + 8, y + 10, argb);
                            String hex = String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
                            Ui.text(ctx, textRenderer, clip(s.name, Math.max(10, sw - 46)), sx + 12, y + 2, TEXT);
                            Ui.text(ctx, textRenderer, hex, sx + sw - Ui.width(textRenderer, hex), y + 2, DIM);
                        }
                        case BUTTON -> Ui.text(ctx, textRenderer, clip(s.name, sw), sx, y + 2, acc);
                    }
                    y += sh;
                }
                y += 2;
            }
        }
        ctx.getMatrices().pop();
    }

    // ---- configs tab -----------------------------------------------------------------------------

    private int configX() { return Math.max(8, (width - CW) / 2); }
    private int configY() { return 22; }
    private int configListY() { return configY() + HEAD + 84 + (configStatus.isEmpty() ? 0 : 14); }
    private int presetRows() {
        return Math.max(0, (height - configListY() - 26) / 13);
    }
    private int configHeight() {
        int rows = Math.min(presets.size() - presetScroll, presetRows());
        return configListY() + Math.max(0, rows) * 13 + 24 - configY();
    }

    private void refreshPresets() {
        presets.clear();
        presets.addAll(NeuroCanvasClient.modules().presets());
        presetScroll = Math.max(0, Math.min(presetScroll, Math.max(0, presets.size() - presetRows())));
    }

    private void renderConfigs(DrawContext ctx, int mouseX, int mouseY) {
        int cx = configX();
        int cy = configY();
        int color = 0xFF9AA4B2;
        boolean hover = inside(mouseX, mouseY, cx, cy, CW, configHeight());
        int border = hover ? (0xCC000000 | (color & 0xFFFFFF)) : BORDER;
        ctx.fill(cx, cy, cx + CW, cy + configHeight(), hover ? BG_HOVER : BG);
        ctx.fill(cx, cy, cx + CW, cy + 1, border);
        ctx.fill(cx, cy + configHeight() - 1, cx + CW, cy + configHeight(), border);
        ctx.fill(cx, cy, cx + 1, cy + configHeight(), border);
        ctx.fill(cx + CW - 1, cy, cx + CW, cy + configHeight(), border);
        ctx.fill(cx + 1, cy + 1, cx + CW - 1, cy + HEAD, hover ? HEADER_HOVER : HEADER);
        ctx.fill(cx + 1, cy + 1, cx + 3, cy + HEAD, color);
        Ui.text(ctx, textRenderer, "Конфиги", cx + 7, cy + 4, color);

        int innerX = cx + 10;
        int innerW = CW - 20;
        int boxY = cy + HEAD + 4;
        presetBox.draw(ctx, textRenderer, Interface.theme(), innerX, boxY, innerW, 18);

        int bx = innerX;
        int bw = (innerW - 8) / 3;
        int by = boxY + 22;
        drawButton(ctx, mouseX, mouseY, bx, by, bw, 14, "Сохранить");
        drawButton(ctx, mouseX, mouseY, bx + bw + 4, by, bw, 14, "Загрузить");
        drawButton(ctx, mouseX, mouseY, bx + 2 * (bw + 4), by, bw, 14, "Удалить");
        drawButton(ctx, mouseX, mouseY, innerX, by + 18, innerW, 14, "Редактор HUD");

        int y = by + 38;
        if (!configStatus.isEmpty()) {
            Ui.text(ctx, textRenderer, clip(configStatus, innerW), innerX, y, 0xFF9AE6A0);
            y += 14;
        }
        Ui.text(ctx, textRenderer, "Пресеты", innerX, y, DIM);
        y += 14;
        int rows = Math.min(presets.size() - presetScroll, presetRows());
        for (int i = 0; i < rows; i++) {
            String name = presets.get(presetScroll + i);
            boolean sel = name.equals(selectedPreset);
            boolean ph = inside(mouseX, mouseY, innerX, y, innerW, 12);
            if (sel || ph) {
                ctx.fill(innerX - 2, y, innerX + innerW + 2, y + 12, sel ? 0x331F8FFF : HOVER);
            }
            Ui.text(ctx, textRenderer, clip(name, innerW - 6), innerX + 4, y + 2, sel ? Interface.theme().accent() : TEXT);
            y += 13;
        }
        if (presets.isEmpty()) {
            Ui.text(ctx, textRenderer, "Пресетов пока нет", innerX, y, DIM);
        }
    }

    private void drawButton(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, int h, String label) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        ctx.fill(x, y, x + w, y + h, hover ? 0xCC2E3442 : 0xCC1A1E27);
        ctx.fill(x, y, x + w, y + 1, hover ? 0x99FFFFFF : BORDER);
        ctx.fill(x, y + h - 1, x + w, y + h, hover ? 0x99FFFFFF : BORDER);
        ctx.fill(x, y, x + 1, y + h, hover ? 0x99FFFFFF : BORDER);
        ctx.fill(x + w - 1, y, x + w, y + h, hover ? 0x99FFFFFF : BORDER);
        Ui.textCentered(ctx, textRenderer, label, x + w / 2, y + (h - 8) / 2, hover ? 0xFFFFFFFF : TEXT);
    }

    private void savePresetFromPanel() {
        String name = ModuleManager.cleanName(presetBox.text().isBlank() ? selectedPreset : presetBox.text());
        if (name.isEmpty()) {
            configStatus = "Введите имя";
            return;
        }
        try {
            NeuroCanvasClient.modules().savePreset(name);
            selectedPreset = name;
            presetBox.set(name);
            refreshPresets();
            configStatus = "Сохранено: " + name;
        } catch (IOException e) {
            configStatus = "Не удалось сохранить";
        }
    }

    private void loadPresetFromPanel() {
        String name = !selectedPreset.isEmpty() ? selectedPreset : ModuleManager.cleanName(presetBox.text());
        if (name.isEmpty()) {
            configStatus = "Выберите пресет";
            return;
        }
        try {
            NeuroCanvasClient.modules().loadPreset(name);
            selectedPreset = name;
            presetBox.set(name);
            configStatus = "Загружено: " + name;
        } catch (IOException e) {
            configStatus = "Не удалось загрузить";
        }
    }

    private void deletePresetFromPanel() {
        String name = !selectedPreset.isEmpty() ? selectedPreset : ModuleManager.cleanName(presetBox.text());
        if (name.isEmpty()) {
            configStatus = "Выберите пресет";
            return;
        }
        try {
            NeuroCanvasClient.modules().deletePreset(name);
            if (name.equals(selectedPreset)) {
                selectedPreset = "";
            }
            refreshPresets();
            configStatus = "Удалено: " + name;
        } catch (IOException e) {
            configStatus = "Не удалось удалить";
        }
    }

    // ---- top bar ---------------------------------------------------------------------------------

    private int topBarWidth() {
        int total = 48;
        for (String tab : TOP_TABS) {
            total += Ui.width(textRenderer, tab) + 14 + 2;
        }
        return total;
    }

    private int topBarStart() {
        return Math.max(8, (width - topBarWidth()) / 2);
    }

    private void renderTopBar(DrawContext ctx, int mouseX, int mouseY, int acc) {
        int x = topBarStart();
        for (int i = 0; i < TOP_TABS.length; i++) {
            String tab = TOP_TABS[i];
            int w = Ui.width(textRenderer, tab) + 14;
            boolean active = i == activeTab;
            boolean hover = inside(mouseX, mouseY, x, 3, w, 14);
            if (active) {
                ctx.fill(x, 3, x + w, 17, 0x55000000 | (acc & 0xFFFFFF));
            } else if (hover) {
                ctx.fill(x, 3, x + w, 17, 0x44FFFFFF);
            }
            Ui.textCentered(ctx, textRenderer, tab, x + w / 2, 6, active ? acc : (hover ? 0xFFFFFFFF : DIM));
            x += w + 2;
        }
        renderTopButton(ctx, mouseX, mouseY, x, 4, 48, "Окно");
    }

    private boolean clickTopBar(double mx, double my) {
        int x = topBarStart();
        for (int i = 0; i < TOP_TABS.length; i++) {
            String tab = TOP_TABS[i];
            int w = Ui.width(textRenderer, tab) + 14;
            if (inside(mx, my, x, 3, w, 14)) {
                if (activeTab != i) {
                    activeTab = i;
                    presetBox.focused = false;
                    if (activeTab == 4) {
                        refreshPresets();
                    }
                }
                return true;
            }
            x += w + 2;
        }
        if (inside(mx, my, x, 4, 48, 14)) {
            client.setScreen(new ClickGui(parent));
            return true;
        }
        return false;
    }

    private void renderTopButton(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, String label) {
        boolean hover = inside(mouseX, mouseY, x, y, w, 14);
        ctx.fill(x, y, x + w, y + 14, hover ? 0xCC2E3442 : 0xCC151820);
        ctx.fill(x, y, x + w, y + 1, hover ? 0x99FFFFFF : BORDER);
        ctx.fill(x, y + 13, x + w, y + 14, hover ? 0x99FFFFFF : BORDER);
        ctx.fill(x, y, x + 1, y + 14, hover ? 0x99FFFFFF : BORDER);
        ctx.fill(x + w - 1, y, x + w, y + 14, hover ? 0x99FFFFFF : BORDER);
        Ui.textCentered(ctx, textRenderer, label, x + w / 2, y + 3, hover ? 0xFFFFFFFF : DIM);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---- input -----------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (my < 20 && clickTopBar(mx, my)) {
            return true;
        }
        if (activeTab == 4) {
            return clickConfigs(mx, my, button);
        }
        presetBox.focused = false;
        for (Category category : visibleCategories()) {
            int[] pos = POSITIONS.get(category);
            if (pos == null) {
                continue;
            }
            int px = pos[0];
            int py = pos[1];
            int ph = panelHeight(category);
            if (!inside(mx, my, px, py, W, ph)) {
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
                if (inside(mx, my, px, y, W, ROW)) {
                    if (button == 1 || mx >= px + W - 14) {
                        if (!m.settings.isEmpty()) {
                            if (!EXPANDED.remove(m.name)) {
                                EXPANDED.add(m.name);
                            }
                        }
                    } else if (button == 0) {
                        m.enabled = !m.enabled;
                        saveConfig();
                    }
                    return true;
                }
                y += ROW;
                if (!EXPANDED.contains(m.name)) {
                    continue;
                }
                int sx = px + 14;
                int sw = W - 22;
                for (Setting s : m.settings) {
                    int sh = s.kind == Setting.Kind.NUMBER ? NUM_H : SET_H;
                    if (inside(mx, my, px + 4, y, W - 8, sh)) {
                        clickSetting(s, mx, button, sx, sw);
                        return true;
                    }
                    y += sh;
                }
                y += 2;
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean clickConfigs(double mx, double my, int button) {
        int cx = configX();
        int innerX = cx + 10;
        int innerW = CW - 20;
        int boxY = configY() + HEAD + 4;
        if (inside(mx, my, innerX, boxY, innerW, 18)) {
            presetBox.focused = true;
            long window = client.getWindow().getHandle();
            boolean shift = InputUtil.isKeyPressed(window, 340) || InputUtil.isKeyPressed(window, 344);
            presetBox.click(textRenderer, mx, shift);
            return true;
        }
        presetBox.focused = false;
        int bw = (innerW - 8) / 3;
        int by = boxY + 22;
        if (inside(mx, my, innerX, by, bw, 14)) {
            savePresetFromPanel();
            return true;
        }
        if (inside(mx, my, innerX + bw + 4, by, bw, 14)) {
            loadPresetFromPanel();
            return true;
        }
        if (inside(mx, my, innerX + 2 * (bw + 4), by, bw, 14)) {
            deletePresetFromPanel();
            return true;
        }
        if (inside(mx, my, innerX, by + 18, innerW, 14)) {
            client.setScreen(new HudEditor(this));
            return true;
        }
        int y = by + 38 + (configStatus.isEmpty() ? 0 : 14) + 14;
        int rows = Math.min(presets.size() - presetScroll, presetRows());
        for (int i = 0; i < rows; i++) {
            if (inside(mx, my, innerX, y, innerW, 12)) {
                selectedPreset = presets.get(presetScroll + i);
                presetBox.set(selectedPreset);
                return true;
            }
            y += 13;
        }
        return true;
    }

    private void clickSetting(Setting s, double mx, int button, int sx, int sw) {
        switch (s.kind) {
            case BOOL -> s.value = s.on() ? 0 : 1;
            case CHOICE -> s.cycle(button == 1 ? -1 : 1);
            case NUMBER -> {
                draggingSetting = s;
                dragX0 = sx;
                dragW = sw;
                dragNumber(s, mx);
            }
            case COLOR -> {
                int argb = s.argb();
                int index = 0;
                for (int i = 0; i < PALETTE.length; i++) {
                    if (PALETTE[i] == argb) {
                        index = i;
                        break;
                    }
                }
                index = Math.floorMod(index + (button == 1 ? -1 : 1), PALETTE.length);
                s.setArgb(PALETTE[index]);
            }
            case BUTTON -> s.value = 1.0;
        }
        saveConfig();
    }

    private void dragNumber(Setting s, double mx) {
        double t = Math.max(0.0, Math.min(1.0, (mx - dragX0) / Math.max(1, dragW)));
        double v = s.min + t * (s.max - s.min);
        if (Math.abs(s.max - s.min) > 4 && s.max <= 1000 && s.min >= 0 && v == Math.rint(v)) {
            v = Math.rint(v);
        }
        s.value = Math.max(s.min, Math.min(s.max, v));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingPanel != null) {
            int[] pos = POSITIONS.get(draggingPanel);
            if (pos != null) {
                pos[0] = (int) Math.max(0, Math.min(width - W, mx - dragOffsetX));
                pos[1] = (int) Math.max(22, Math.min(height - HEAD, my - dragOffsetY));
            }
            return true;
        }
        if (draggingSetting != null) {
            dragNumber(draggingSetting, mx);
            return true;
        }
        if (presetBox.dragging()) {
            presetBox.dragTo(textRenderer, mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingPanel = null;
        draggingSetting = null;
        presetBox.release();
        saveConfig();
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (activeTab == 4) {
            int max = Math.max(0, presets.size() - presetRows());
            presetScroll = Math.max(0, Math.min(max, presetScroll - (int) Math.signum(amount)));
            return true;
        }
        return super.mouseScrolled(mx, my, amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (swallowChar) {
            swallowChar = false;
            return true;
        }
        if (activeTab == 4 && presetBox.focused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                presetBox.focused = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                savePresetFromPanel();
                return true;
            }
            presetBox.key(keyCode, modifiers);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (activeTab == 4 && presetBox.focused && chr >= 32) {
            presetBox.type(chr);
            return true;
        }
        return true;
    }

    private static void saveConfig() {
        try {
            NeuroCanvasClient.modules().save();
        } catch (IOException ignored) {
            // The menu must stay usable even when the config cannot be written.
        }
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
                    POSITIONS.put(category, new int[] {Integer.parseInt(parts[1]), Math.max(22, Integer.parseInt(parts[2]))});
                } catch (IllegalArgumentException ignored) {
                    // Skip malformed lines.
                }
            }
        } catch (IOException ignored) {
            // No saved positions yet.
        }
    }

    private static void savePositions() {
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
        return Path.of(net.minecraft.client.MinecraftClient.getInstance().runDirectory.getAbsolutePath(),
                "neurocanvas", "panel-positions.txt");
    }
}
