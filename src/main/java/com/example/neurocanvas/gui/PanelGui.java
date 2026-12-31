package com.example.neurocanvas.gui;

import com.example.neurocanvas.client.NeuroCanvasClient;
import com.example.neurocanvas.client.ModuleKeys;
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
    private static final int DEFAULT_W = 152;
    private static final int PANEL_TOP = 34;
    private static final int PANEL_GAP = 8;
    private static final int RADIUS = 7;
    private int W = DEFAULT_W;
    private static final int HEAD = 24;
    private static final int ROW = 15;
    private static final int SET_H = 14;
    private static final int NUM_H = 20;
    private static final int CW = 248;
    private static final String[] TOP_TABS = {"Модули", "Косметика", "Друзья", "NeuroConfig", "Конфиги"};
    private static final int BG = 0xD91B202B;
    private static final int BORDER = 0x30CDD9F2;
    private static final int TEXT = 0xFFEAF0FA;
    private static final int DIM = 0xFFA0AABD;
    private static final int HOVER = 0x22DCE8FF;
    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFFF4D4D, 0xFFFF9F43, 0xFFFFE14D, 0xFF4DFF88, 0xFF4DD2FF,
            0xFF4D7CFF, 0xFFB07CFF, 0xFFFF7AC6, 0xFF9AA4B2, 0xFF101318, 0xFF000000
    };

    private static final Map<Category, int[]> POSITIONS = new HashMap<>();
    private static boolean positionsLoaded;
    private static final Set<String> EXPANDED = new HashSet<>();
    private static final Map<Category, Integer> SCROLL = new HashMap<>();
    private static int activeTab;
    private static int lastPanelWidth;
    private static int lastRowHeight;
    private int columns;
    private int rows;
    private final Map<String, Float> expansion = new HashMap<>();
    private final Map<String, Float> toggles = new HashMap<>();
    private final Map<String, Float> hovers = new HashMap<>();
    private final Map<Category, Float> panelHovers = new HashMap<>();
    private final Map<Setting, Float> switches = new HashMap<>();
    private final List<Category> raised = new ArrayList<>();
    private final Map<Category, Float> scrollMotion = new HashMap<>();
    private float tabIn = 1f;
    private float tabX = Float.NaN;
    private float tabW;
    private boolean blur;
    private float frameDt;

    private Screen parent;
    private Category draggingPanel;
    private double dragOffsetX;
    private double dragOffsetY;
    private Setting draggingSetting;
    private int dragX0;
    private int dragW;
    private Module bindingFor;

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
        List<Category> common = new ArrayList<>();
        for (Category category : allCategories()) {
            if (isCommon(category)) {
                common.add(category);
            } else {
                POSITIONS.putIfAbsent(category, new int[] {8, PANEL_TOP});
            }
        }
        // Fit the seven module columns in a grid; compact screens use narrower panels and more rows.
        columns = Math.max(1, Math.min(common.size(), (width - 16 + PANEL_GAP) / (112 + PANEL_GAP)));
        W = Math.max(1, Math.min(DEFAULT_W, (width - 16 - (columns - 1) * PANEL_GAP) / columns));
        rows = Math.max(1, (common.size() + columns - 1) / columns);
        placeMissingPanels(common);
        lastPanelWidth = W;
        lastRowHeight = rowHeight();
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

    private static boolean isCommon(Category category) {
        return category != Category.COSMETICS && category != Category.FRIENDS
                && category != Category.AI && category != Category.CONFIG;
    }

    private int rowHeight() {
        return Math.max(HEAD + ROW + 4, (height - PANEL_TOP - PANEL_GAP * rows) / rows);
    }

    private int[] gridPosition(int index) {
        return new int[] {8 + (index % columns) * (W + PANEL_GAP),
                PANEL_TOP + (index / columns) * (rowHeight() + PANEL_GAP)};
    }

    private void placeMissingPanels(List<Category> categories) {
        // Try the existing arrangement first, so upgrades don't unnecessarily discard dragged positions.
        boolean clamped = false;
        for (Category category : categories) {
            int[] pos = POSITIONS.get(category);
            if (pos != null) {
                int x = pos[0];
                int y = pos[1];
                clampPanel(category);
                clamped |= pos[0] != x || pos[1] != y;
            }
        }
        if ((clamped || lastPanelWidth == 0 || (lastPanelWidth > 0 && W > lastPanelWidth)
                || (lastRowHeight > 0 && rowHeight() > lastRowHeight)) && panelsOverlap(categories)) {
            // A smaller viewport can stack saved columns on the same screen edge.
            resetCommonPositions(categories);
            return;
        }
        for (Category category : categories) {
            if (POSITIONS.containsKey(category)) {
                continue;
            }
            for (int i = 0; i < columns * rows; i++) {
                int[] candidate = gridPosition(i);
                boolean free = true;
                for (Category other : categories) {
                    int[] pos = POSITIONS.get(other);
                    if (pos != null && candidate[0] < pos[0] + W && candidate[0] + W > pos[0]
                            && candidate[1] < pos[1] + rowHeight() && candidate[1] + rowHeight() > pos[1]) {
                        free = false;
                        break;
                    }
                }
                if (free) {
                    POSITIONS.put(category, candidate);
                    break;
                }
            }
            if (!POSITIONS.containsKey(category)) {
                // The old layout has no free cell for the new categories: reflow the common panels only.
                resetCommonPositions(categories);
                return;
            }
        }
    }

    private boolean panelsOverlap(List<Category> categories) {
        for (int i = 0; i < categories.size(); i++) {
            Category first = categories.get(i);
            int[] a = POSITIONS.get(first);
            if (a == null) {
                continue;
            }
            for (int j = i + 1; j < categories.size(); j++) {
                Category second = categories.get(j);
                int[] b = POSITIONS.get(second);
                if (b != null && a[0] < b[0] + W && a[0] + W > b[0]
                        && a[1] < b[1] + Math.max(panelHeight(second), rowHeight())
                        && a[1] + Math.max(panelHeight(first), rowHeight()) > b[1]) {
                    return true;
                }
            }
        }
        return false;
    }

    private void resetCommonPositions(List<Category> categories) {
        for (int i = 0; i < categories.size(); i++) {
            POSITIONS.put(categories.get(i), gridPosition(i));
        }
    }

    private List<Category> visibleCategories() {
        List<Category> out = new ArrayList<>();
        if (activeTab == 4) {
            return out;
        }
        for (Category c : allCategories()) {
            if (activeTab == 0) {
                if (isCommon(c)) {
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
        // The last interacted window is drawn on top and receives input first.
        for (Category category : raised) {
            if (out.remove(category)) {
                out.add(category);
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
            case MOVEMENT -> 0xFF4DC4FF;
            case PLAYER -> 0xFFFF9F43;
            case MISC -> 0xFF9AA4B2;
            case AI -> 0xFF7FD1FF;
            case CONFIG -> 0xFF9AA4B2;
        };
    }

    private static float smooth(float value, float target, float dt, float speed) {
        if (Math.abs(value - target) < 0.003f || !Interface.animations()) {
            return target;
        }
        return target + (value - target) * (float) Math.exp(-dt * speed);
    }

    private float animate(Map<String, Float> values, String name, float target, float speed) {
        float value = smooth(values.getOrDefault(name, target), target, frameDt, speed);
        values.put(name, value);
        return value;
    }

    private int bindRows(Module m) {
        return m.alwaysOn ? 0 : m.customKey ? 1 : 2;
    }

    private boolean expandable(Module m) {
        return !m.settings.isEmpty() || bindRows(m) > 0;
    }

    private int settingsHeight(Module m) {
        int h = 2 + bindRows(m) * SET_H;
        for (Setting s : m.settings) {
            h += s.kind == Setting.Kind.NUMBER ? NUM_H : SET_H;
        }
        return h;
    }

    private float expandedAmount(Module m) {
        return expansion.getOrDefault(m.name, EXPANDED.contains(m.name) ? 1f : 0f);
    }

    private int expandedHeight(Module m) {
        return Math.round(settingsHeight(m) * expandedAmount(m));
    }

    private int contentHeight(Category category) {
        int h = HEAD + 5;
        for (Module m : modulesIn(category)) {
            h += ROW + expandedHeight(m);
        }
        return h;
    }

    private int panelHeight(Category category) {
        int[] pos = POSITIONS.get(category);
        int available = height - (pos == null ? PANEL_TOP : pos[1]);
        int limit = isCommon(category) ? Math.min(available, rowHeight()) : available;
        return Math.min(contentHeight(category), Math.max(HEAD + 4, limit));
    }

    private int maxScroll(Category category) {
        return Math.max(0, contentHeight(category) - panelHeight(category));
    }

    private int scroll(Category category) {
        int offset = Math.max(0, Math.min(maxScroll(category), SCROLL.getOrDefault(category, 0)));
        SCROLL.put(category, offset);
        return Math.round(Math.max(0, Math.min(maxScroll(category), scrollMotion.getOrDefault(category, (float) offset))));
    }

    /** Keep the header and at least one row reachable without shifting the panel when settings unfold. */
    private void clampPanel(Category category) {
        int[] pos = POSITIONS.get(category);
        if (pos == null) {
            return;
        }
        pos[0] = Math.max(0, Math.min(Math.max(0, width - W), pos[0]));
        int maxY = Math.max(PANEL_TOP, height - HEAD - ROW - 4);
        pos[1] = Math.max(PANEL_TOP, Math.min(maxY, pos[1]));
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
        return ModuleKeys.name(key);
    }

    private void glass(DrawContext ctx, int x, int y, int w, int h, int color, float focus) {
        Ui.glow(ctx, x, y, w, h, RADIUS, color, 0.12f + focus * 0.28f, 9f);
        Ui.roundRect(ctx, x, y + 3, w, h, RADIUS, 0x32000000);
        if (blur) {
            GuiFx.drawBlurred(ctx, x, y, w, h, RADIUS, 1f);
        }
        Ui.roundRect(ctx, x, y, w, h, RADIUS, blur
                ? Ui.alpha(BG, 0.58f + 0.36f * Interface.glassOpacity()) : 0xF41B202B);
        Ui.outline(ctx, x, y, w, h, RADIUS, -0.75f, 0f,
                Ui.mix(BORDER, Ui.alpha(color, 0.72f), focus), Ui.mix(BORDER, Ui.alpha(color, 0.72f), focus));
    }

    private void panelHeader(DrawContext ctx, int x, int y, int w, String title, String count, int color, float focus) {
        Ui.roundRect(ctx, x + 3, y + 3, w - 6, HEAD - 5, 5,
                Ui.alpha(color, 0.10f + focus * 0.08f));
        ctx.fill(x + 7, y + 7, x + 9, y + HEAD - 7, color);
        int badgeW = count.isEmpty() ? 0 : Ui.width(textRenderer, count) + 10;
        Ui.textMid(ctx, textRenderer, clip(title, Math.max(10, w - badgeW - 25)), x + 15, y, HEAD, TEXT);
        if (badgeW > 0) {
            Ui.roundRect(ctx, x + w - badgeW - 7, y + 5, badgeW, HEAD - 10, 4, Ui.alpha(color, 0.18f));
            Ui.textCentered(ctx, textRenderer, count, x + w - 7 - badgeW / 2, y + (HEAD - 8) / 2, color);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        frameDt = Math.max(0f, Math.min(0.1f, (now - lastNano) / 1e9f));
        lastNano = now;
        boolean anim = Interface.animations();
        open = anim ? Math.min(1f, open + frameDt * 3.8f) : 1f;
        tabIn = anim ? Math.min(1f, tabIn + frameDt * 5f) : 1f;
        float ease = 1f - (float) Math.pow(1f - open, 3);
        float blurStrength = Interface.guiBlur();
        blur = Interface.shaderEffects() && blurStrength > 0.01f;
        if (blur) {
            GuiFx.captureBlur(client, ctx, blurStrength);
            blur = GuiFx.blurAvailable();
        }
        if (blur) {
            GuiFx.drawBlurred(ctx, 0, 0, width, height, 0, ease * 0.8f);
        }
        ctx.fill(0, 0, width, height, Ui.alpha(0x101521, 0.53f * ease));
        int acc = Interface.theme().accent();
        renderTopBar(ctx, mouseX, mouseY, acc);
        if (activeTab == 4) {
            renderConfigs(ctx, mouseX, mouseY);
            return;
        }

        List<Category> visible = visibleCategories();
        for (Category category : visible) {
            for (Module m : modulesIn(category)) {
                animate(expansion, m.name, EXPANDED.contains(m.name) ? 1f : 0f, 19f);
            }
            int target = Math.max(0, Math.min(maxScroll(category), SCROLL.getOrDefault(category, 0)));
            SCROLL.put(category, target);
            float current = Math.min(maxScroll(category), scrollMotion.getOrDefault(category, (float) target));
            scrollMotion.put(category, smooth(current, target, frameDt, 22f));
        }
        for (int i = 0; i < visible.size(); i++) {
            Category category = visible.get(i);
            int[] pos = POSITIONS.get(category);
            if (pos == null) {
                continue;
            }
            clampPanel(category);
            float entrance = Math.max(0f, Math.min(1f, open * 1.4f - i * 0.055f));
            int slide = Math.round((float) Math.pow(1f - entrance, 3) * 20f
                    + (float) Math.pow(1f - tabIn, 3) * 12f);
            int px = pos[0];
            int py = pos[1] + slide;
            int color = categoryColor(category);
            int ph = panelHeight(category);
            boolean panelHover = inside(mouseX, mouseY, px, py, W, ph);
            for (int j = i + 1; panelHover && j < visible.size(); j++) {
                Category above = visible.get(j);
                int[] other = POSITIONS.get(above);
                if (other != null && inside(mouseX, mouseY, other[0], other[1], W, panelHeight(above))) {
                    panelHover = false;
                }
            }
            float focus = smooth(panelHovers.getOrDefault(category, 0f), panelHover || draggingPanel == category ? 1f : 0f, frameDt, 14f);
            panelHovers.put(category, focus);
            glass(ctx, px, py, W, ph, color, focus);
            List<Module> modules = modulesIn(category);
            panelHeader(ctx, px, py, W, category.label, String.valueOf(modules.size()), color, focus);

            int viewTop = py + HEAD + 2;
            int viewBottom = py + ph - 3;
            boolean contentHover = panelHover && inside(mouseX, mouseY, px, viewTop, W, viewBottom - viewTop);
            ctx.enableScissor(px + 2, viewTop, px + W - 2, viewBottom);
            int y = viewTop - scroll(category);
            for (Module m : modules) {
                boolean hover = contentHover && inside(mouseX, mouseY, px, y, W, ROW);
                float hoverAmount = animate(hovers, m.name, hover ? 1f : 0f, 18f);
                float on = animate(toggles, m.name, m.enabled ? 1f : 0f, 16f);
                int extra = expandedHeight(m);
                if (y + ROW > viewTop && y < viewBottom) {
                    if (on > 0.01f || hoverAmount > 0.01f) {
                        Ui.roundRect(ctx, px + 4, y + 1, W - 8, ROW - 2, 4,
                                Ui.mix(Ui.alpha(color, on * 0.17f), HOVER, hoverAmount * 0.75f));
                    }
                    int dot = Ui.mix(DIM, color, on);
                    if (on > 0.02f) {
                        Ui.glow(ctx, px + 8, y + 5, 5, 5, 2, color, on * 0.65f, 4f);
                    }
                    Ui.roundRect(ctx, px + 8, y + 5, 5, 5, 2, dot);
                    int textW = W - 38;
                    String key = m.key >= 0 ? clip(keyName(m.key), Math.max(12, W / 4)) : "";
                    if (!key.isEmpty()) {
                        int keyW = Ui.width(textRenderer, key);
                        Ui.textMid(ctx, textRenderer, key, px + W - 17 - keyW, y, ROW, DIM);
                        textW -= keyW + 4;
                    }
                    Ui.textMid(ctx, textRenderer, clip(m.name, Math.max(10, textW)), px + 18, y, ROW, Ui.mix(TEXT, color, on));
                    if (expandable(m)) {
                        int cx = px + W - 10;
                        int cy = y + ROW / 2;
                        ctx.fill(cx - 2, cy, cx + 3, cy + 1, DIM);
                        int arm = Math.round(2f * (1f - expandedAmount(m)));
                        ctx.fill(cx, cy - arm, cx + 1, cy + arm + 1, DIM);
                    }
                }
                y += ROW;
                if (extra <= 0) {
                    continue;
                }
                int end = y + extra;
                if (end > viewTop && y < viewBottom) {
                    ctx.enableScissor(px + 3, Math.max(viewTop, y), px + W - 3, Math.min(viewBottom, end));
                    ctx.fill(px + 6, y, px + W - 6, end, 0x31101620);
                    ctx.fill(px + 8, y + 1, px + 9, end, Ui.alpha(color, 0.45f));
                    int sx = px + 15;
                    int sw = W - 25;
                    int sy = y;
                    for (int row = 0; row < bindRows(m); row++, sy += SET_H) {
                        if (sy + SET_H > viewTop && sy < Math.min(viewBottom, end)) {
                            renderBind(ctx, m, row, sx, sy, sw, color);
                        }
                    }
                    for (Setting s : m.settings) {
                        int sh = s.kind == Setting.Kind.NUMBER ? NUM_H : SET_H;
                        if (sy + sh > viewTop && sy < Math.min(viewBottom, end)) {
                            renderSetting(ctx, s, sx, sy, sw, sh, color,
                                    contentHover && myIn(mouseY, sy, sh, end) && mouseX >= px + 4 && mouseX < px + W - 4);
                        }
                        sy += sh;
                    }
                    ctx.disableScissor();
                }
                y = end;
            }
            ctx.disableScissor();
            int maxScroll = maxScroll(category);
            if (maxScroll > 0) {
                int viewH = viewBottom - viewTop;
                int thumbH = Math.min(viewH, Math.max(8, viewH * viewH / (viewH + maxScroll)));
                int thumbY = viewTop + scroll(category) * (viewH - thumbH) / maxScroll;
                Ui.roundRect(ctx, px + W - 4, thumbY, 2, thumbH, 1, Ui.alpha(color, 0.72f));
            }
        }
    }

    private static boolean myIn(int mouseY, int y, int h, int end) {
        return mouseY >= y && mouseY < Math.min(y + h, end);
    }

    private void renderBind(DrawContext ctx, Module m, int row, int x, int y, int w, int accent) {
        boolean listening = row == 0 && bindingFor == m;
        String label = row == 0 ? "Клавиша" : "Режим";
        String value = row == 0 ? (listening ? "Ввод..." : keyName(m.key)) : (m.hold ? "Удержание" : "Перекл.");
        int vw = Math.min(w - 26, Ui.width(textRenderer, value) + 10);
        Ui.textMid(ctx, textRenderer, clip(label, Math.max(10, w - vw - 4)), x, y, SET_H, DIM);
        Ui.roundRect(ctx, x + w - vw, y + 1, vw, SET_H - 2, 4, Ui.alpha(accent, listening ? 0.35f : 0.14f));
        Ui.textCentered(ctx, textRenderer, clip(value, vw - 4), x + w - vw / 2, y + (SET_H - 8) / 2, listening ? accent : TEXT);
    }

    private void finishBind(int code) {
        if (bindingFor != null) {
            bindingFor.key = code;
            bindingFor.keyDown = code >= 0 && ModuleKeys.down(client.getWindow().getHandle(), code);
            bindingFor = null;
            saveConfig();
        }
    }

    private void renderSetting(DrawContext ctx, Setting s, int sx, int y, int sw, int sh, int acc, boolean hover) {
        if (hover) {
            ctx.fill(sx - 3, y, sx + sw + 3, y + sh, 0x16FFFFFF);
        }
        switch (s.kind) {
            case BOOL -> {
                float target = s.on() ? 1f : 0f;
                float amount = smooth(switches.getOrDefault(s, target), target, frameDt, 20f);
                switches.put(s, amount);
                Ui.textMid(ctx, textRenderer, clip(s.name, sw - 23), sx, y, sh, Ui.mix(DIM, TEXT, amount));
                Ui.roundRect(ctx, sx + sw - 17, y + 3, 17, 8, 4, Ui.mix(0xFF414B5C, Ui.alpha(acc, 0.65f), amount));
                Ui.roundRect(ctx, sx + sw - 15 + Math.round(8 * amount), y + 4, 6, 6, 3, TEXT);
            }
            case CHOICE -> {
                String val = clip(s.option(), Math.max(12, sw / 2));
                int vw = Ui.width(textRenderer, val);
                Ui.textMid(ctx, textRenderer, clip(s.name, Math.max(10, sw - vw - 8)), sx, y, sh, TEXT);
                Ui.textMid(ctx, textRenderer, val, sx + sw - vw, y, sh, acc);
            }
            case NUMBER -> {
                String val = numberText(s);
                Ui.text(ctx, textRenderer, clip(s.name, Math.max(10, sw - Ui.width(textRenderer, val) - 6)), sx, y + 2, TEXT);
                Ui.text(ctx, textRenderer, val, sx + sw - Ui.width(textRenderer, val), y + 2, acc);
                float t = (float) Math.max(0, Math.min(1, (s.value - s.min) / Math.max(1.0E-9, s.max - s.min)));
                int barY = y + sh - 6;
                Ui.roundRect(ctx, sx, barY, sw, 3, 1, 0x504F617A);
                Ui.roundRect(ctx, sx, barY, Math.round(sw * t), 3, 1, acc);
                Ui.roundRect(ctx, sx + Math.round((sw - 5) * t), barY - 1, 5, 5, 2, TEXT);
            }
            case COLOR -> {
                int argb = s.argb();
                Ui.roundRect(ctx, sx, y + 3, 9, 8, 2, argb);
                String hex = String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
                Ui.textMid(ctx, textRenderer, clip(s.name, Math.max(10, sw - 48)), sx + 13, y, sh, TEXT);
                Ui.textMid(ctx, textRenderer, hex, sx + sw - Ui.width(textRenderer, hex), y, sh, DIM);
            }
            case BUTTON -> Ui.textMid(ctx, textRenderer, clip(s.name, sw), sx, y, sh, acc);
        }
    }

    // ---- configs tab -----------------------------------------------------------------------------

    private int configX() { return Math.max(8, (width - CW) / 2); }
    private int configY() { return PANEL_TOP; }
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
        glass(ctx, cx, cy, CW, configHeight(), color, hover ? 0.75f : 0f);
        panelHeader(ctx, cx, cy, CW, "Конфиги", String.valueOf(presets.size()), color, 0f);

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
        Ui.roundRect(ctx, x, y, w, h, 4, hover ? 0xCC36435A : 0xAA283244);
        Ui.outline(ctx, x, y, w, h, 4, -0.65f, 0f, BORDER, BORDER);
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
        int total = 0;
        for (String tab : TOP_TABS) {
            total += Ui.width(textRenderer, tab) + 14 + 2;
        }
        return Math.max(0, total - 2);
    }

    private int topBarStart() {
        return Math.max(8, (width - topBarWidth()) / 2);
    }

    private void renderTopBar(DrawContext ctx, int mouseX, int mouseY, int acc) {
        int x = topBarStart();
        int targetX = x;
        for (int i = 0; i < activeTab; i++) {
            targetX += Ui.width(textRenderer, TOP_TABS[i]) + 16;
        }
        int targetW = Ui.width(textRenderer, TOP_TABS[activeTab]) + 14;
        tabX = smooth(Float.isNaN(tabX) ? targetX : tabX, targetX, frameDt, 20f);
        tabW = smooth(tabW == 0 ? targetW : tabW, targetW, frameDt, 20f);
        glass(ctx, x - 5, 4, topBarWidth() + 10, 24, acc, 0f);
        Ui.roundRect(ctx, Math.round(tabX), 7, Math.round(tabW), 18, 5, Ui.alpha(acc, 0.30f));
        Ui.roundRect(ctx, Math.round(tabX) + 6, 23, Math.max(1, Math.round(tabW) - 12), 1, 1, acc);
        for (int i = 0; i < TOP_TABS.length; i++) {
            String tab = TOP_TABS[i];
            int w = Ui.width(textRenderer, tab) + 14;
            boolean active = i == activeTab;
            boolean hover = inside(mouseX, mouseY, x, 7, w, 18);
            if (!active && hover) {
                Ui.roundRect(ctx, x, 7, w, 18, 5, HOVER);
            }
            Ui.textCentered(ctx, textRenderer, tab, x + w / 2, 12, active || hover ? TEXT : DIM);
            x += w + 2;
        }
    }

    private boolean clickTopBar(double mx, double my) {
        int x = topBarStart();
        for (int i = 0; i < TOP_TABS.length; i++) {
            String tab = TOP_TABS[i];
            int w = Ui.width(textRenderer, tab) + 14;
            if (inside(mx, my, x, 7, w, 18)) {
                if (activeTab != i) {
                    activeTab = i;
                    tabIn = 0f;
                    presetBox.focused = false;
                    if (activeTab == 4) {
                        refreshPresets();
                    }
                }
                return true;
            }
            x += w + 2;
        }
        return false;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---- input -----------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (bindingFor != null) {
            finishBind(ModuleKeys.mouse(button));
            return true;
        }
        if (my < PANEL_TOP && clickTopBar(mx, my)) {
            return true;
        }
        if (activeTab == 4) {
            return clickConfigs(mx, my, button);
        }
        if (open < 1f || tabIn < 1f) {
            return true;
        }
        presetBox.focused = false;
        List<Category> visible = visibleCategories();
        for (int i = visible.size() - 1; i >= 0; i--) {
            Category category = visible.get(i);
            int[] pos = POSITIONS.get(category);
            if (pos == null) {
                continue;
            }
            clampPanel(category);
            int px = pos[0];
            int py = pos[1];
            int ph = panelHeight(category);
            if (!inside(mx, my, px, py, W, ph)) {
                continue;
            }
            raised.remove(category);
            raised.add(category);
            if (my < py + HEAD) {
                if (button != 0) {
                    return true;
                }
                draggingPanel = category;
                dragOffsetX = mx - px;
                dragOffsetY = my - py;
                return true;
            }
            int viewTop = py + HEAD + 2;
            if (my < viewTop || my >= py + ph - 3) {
                return true;
            }
            int y = viewTop - scroll(category);
            for (Module m : modulesIn(category)) {
                if (inside(mx, my, px, y, W, ROW)) {
                    if (button == 1 || mx >= px + W - 14) {
                        if (expandable(m)) {
                            expansion.putIfAbsent(m.name, EXPANDED.contains(m.name) ? 1f : 0f);
                            if (!EXPANDED.remove(m.name)) {
                                EXPANDED.add(m.name);
                            }
                        }
                    } else if (button == 0 && !m.alwaysOn) {
                        m.enabled = !m.enabled;
                        saveConfig();
                    }
                    return true;
                }
                y += ROW;
                int extra = expandedHeight(m);
                int end = y + extra;
                if (my >= y && my < end) {
                    if (EXPANDED.contains(m.name)) {
                        int sx = px + 15;
                        int sw = W - 25;
                        for (int row = 0; row < bindRows(m); row++, y += SET_H) {
                            if (my >= y && my < y + SET_H) {
                                if (row == 0) {
                                    bindingFor = m;
                                } else {
                                    m.hold = !m.hold;
                                    saveConfig();
                                }
                                return true;
                            }
                        }
                        for (Setting s : m.settings) {
                            int sh = s.kind == Setting.Kind.NUMBER ? NUM_H : SET_H;
                            if (inside(mx, my, px + 4, y, W - 8, sh)) {
                                clickSetting(s, mx, button, sx, sw);
                                break;
                            }
                            y += sh;
                        }
                    }
                    return true;
                }
                y = end;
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
                pos[0] = (int) (mx - dragOffsetX);
                pos[1] = (int) (my - dragOffsetY);
                clampPanel(draggingPanel);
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
        if (open < 1f || tabIn < 1f) {
            return true;
        }
        List<Category> visible = visibleCategories();
        for (int i = visible.size() - 1; i >= 0; i--) {
            Category category = visible.get(i);
            int[] pos = POSITIONS.get(category);
            if (pos != null && inside(mx, my, pos[0], pos[1], W, panelHeight(category))) {
                SCROLL.put(category, Math.max(0, Math.min(maxScroll(category), (int) (SCROLL.getOrDefault(category, 0) - amount * ROW * 3))));
                return true;
            }
        }
        return super.mouseScrolled(mx, my, amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindingFor != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                bindingFor = null;
            } else if (keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE) {
                finishBind(-1);
            } else if (keyCode >= GLFW.GLFW_KEY_SPACE && keyCode <= GLFW.GLFW_KEY_LAST) {
                finishBind(keyCode);
            }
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
                    if (parts[0].equals("geometry")) {
                        lastPanelWidth = Integer.parseInt(parts[1]);
                        lastRowHeight = Integer.parseInt(parts[2]);
                        continue;
                    }
                    Category category = Category.valueOf(parts[0]);
                    POSITIONS.put(category, new int[] {Integer.parseInt(parts[1]), Math.max(PANEL_TOP, Integer.parseInt(parts[2]))});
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
            out.append("geometry ").append(lastPanelWidth).append(' ').append(lastRowHeight).append('\n');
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
