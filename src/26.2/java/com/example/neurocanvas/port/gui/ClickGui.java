package com.example.neurocanvas.port.gui;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.mojang.blaze3d.platform.InputConstants;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * The menu window: a header with the title, the search and the close button, a vertical list of sections on the left, and
 * on the right the modules of the section as cards. A card shows the module's name, description and switch; a click on
 * it unfolds the settings in place. The layout is computed from the screen size on every frame and click.
 */
public final class ClickGui extends Screen {
    private static final int HEADER = 56;
    private static final int PAD = 14;
    private static final int SIDE_W = 144;
    private static final int HEAD_H = 46;
    private static final int SEC_H = 46;
    private static final int CARD_GAP = 8;
    private static final int KEY_H = 28;
    private static final int WIN_R = 12;
    private static final int SB_H = 24;

    // Remembered between openings, so the menu comes back to the section you were on.
    private static Category tab;
    private static double listScroll;

    private final Screen parent;
    private int W = 720;
    private int H = 420;
    private final TextField searchBox = new TextField("Поиск модулей...", 40);
    private final Map<Setting, TextField> hexFields = new HashMap<>();
    private TextField activeField;
    private Setting dragging;
    private int dragChannel;
    private Module bindingFor;
    private boolean swallowChar;
    private long lastNano = System.nanoTime();
    private float open;
    private final Map<String, Float> switchAnim = new HashMap<>();
    private final Map<String, Float> openAnim = new HashMap<>();
    private int cardsContent;

    public ClickGui(Screen parent) {
        super(Component.literal("NeuroCanvas"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        minecraft.setScreenAndShow(parent);
    }

    @Override
    public void removed() {
        GuiHost.saveModules();
        GuiHost.saveExpanded();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        W = Math.max(480, Math.min(720, width - 24));
        H = Math.max(300, Math.min(420, height - 24));
        List<Category> cats = categories();
        if ((tab == null || !cats.contains(tab)) && !cats.isEmpty()) {
            tab = cats.get(0);
        }
    }

    // ---- data ------------------------------------------------------------------------------------

    private List<Module> all() {
        return new ArrayList<>(GuiHost.modules().modules());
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

    private List<Module> modulesIn(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : all()) {
            if (m.category() == c) {
                out.add(m);
            }
        }
        return out;
    }

    private List<Module> visible() {
        if (searchBox.isEmpty()) {
            return tab == null ? List.of() : modulesIn(tab);
        }
        String needle = searchBox.text().toLowerCase(Locale.ROOT);
        List<Module> out = new ArrayList<>();
        for (Module m : all()) {
            if (m.name().toLowerCase(Locale.ROOT).contains(needle)
                    || Lang.tr(m.name()).toLowerCase(Locale.ROOT).contains(needle)
                    || Lang.tr(m.description()).toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(m);
            }
        }
        return out;
    }

    private static String keyName(int key) {
        return key < 0 ? "Нет" : InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
    }

    private static String subtitle(Category c) {
        return switch (c) {
            case VISUALS -> "Сделайте картинку красивее";
            case HUD -> "Информация на экране";
            case WORLD -> "Мир вокруг вас";
            case COMBAT -> "Побеждайте в каждом бою";
            case MOVEMENT -> "Двигайтесь быстрее и дальше";
            case PLAYER -> "Настройка поведения игрока";
            case MISC -> "Меню и прочее";
        };
    }

    private static String version() {
        return FabricLoader.getInstance().getModContainer("neurocanvas")
                .map(c -> "v" + c.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    // ---- geometry ------------------------------------------------------------------------------

    private int wx() { return (width - W) / 2; }
    private int wy() { return (height - H) / 2; }
    private int bodyTop() { return wy() + HEADER; }
    private int bodyH() { return H - HEADER - PAD; }
    private int mainX() { return wx() + SIDE_W + 4; }
    private int mainW() { return W - SIDE_W - 4 - PAD; }
    private int sbX() { return wx() + SIDE_W + 20; }
    private int sbY() { return wy() + 16; }
    private int sbW() { return Math.max(120, Math.min(250, W - SIDE_W - 130)); }
    private int closeX() { return wx() + W - PAD - 22; }
    private int closeY() { return wy() + 16; }
    private int sideX() { return wx() + 10; }
    private int sideW() { return SIDE_W - 14; }
    private int hudBtnY() { return wy() + H - PAD - 24; }
    private int sideItemH(int n) {
        int room = hudBtnY() - 8 - bodyTop();
        return Math.max(20, Math.min(30, room / Math.max(1, n) - 2));
    }
    private int sideItemY(int i, int ih) { return bodyTop() + 2 + i * (ih + 2); }
    private int vy0() { return bodyTop() + SEC_H; }
    private int vy1() { return bodyTop() + bodyH() - 6; }
    private int cx0() { return mainX() + 10; }
    private int cx1() { return mainX() + mainW() - 14; }
    private int toggleX() { return cx1() - 12 - 32; }

    // ---- card layout -----------------------------------------------------------------------------

    private enum Kind { HEAD, KEY, MODE, ROW }

    private record Item(Kind kind, Module m, Setting s, int y, int h) { }

    private static int rowH(Setting s) {
        return switch (s.type()) {
            case NUMBER -> 36;
            case COLOR -> 62;
            default -> 28;
        };
    }

    private int expandedExtra(Module m) {
        int h = 6 + 8 + 2 * KEY_H;
        for (Setting s : m.settings()) {
            h += rowH(s);
        }
        return h;
    }

    private float openOf(Module m) {
        return openAnim.getOrDefault(m.id(), GuiHost.expanded().contains(m.id()) ? 1f : 0f);
    }

    private int contentHeight(List<Module> mods) {
        int y = 2;
        for (Module m : mods) {
            y += HEAD_H + Math.round(expandedExtra(m) * Ui.ease(openOf(m))) + CARD_GAP;
        }
        return y;
    }

    private void clampScroll(List<Module> mods) {
        double max = Math.max(0, contentHeight(mods) - (vy1() - vy0()));
        listScroll = Math.max(0, Math.min(max, listScroll));
    }

    private List<Item> layout(List<Module> mods) {
        clampScroll(mods);
        List<Item> out = new ArrayList<>();
        int top = vy0() - (int) listScroll;
        int y = top + 2;
        for (Module m : mods) {
            float a = openOf(m);
            int extra = Math.round(expandedExtra(m) * Ui.ease(a));
            out.add(new Item(Kind.HEAD, m, null, y, HEAD_H + extra));
            if (a > 0.001f) {
                int ry = y + HEAD_H + 6;
                out.add(new Item(Kind.KEY, m, null, ry, KEY_H));
                ry += KEY_H;
                out.add(new Item(Kind.MODE, m, null, ry, KEY_H));
                ry += KEY_H;
                for (Setting s : m.settings()) {
                    out.add(new Item(Kind.ROW, m, s, ry, rowH(s)));
                    ry += rowH(s);
                }
            }
            y += HEAD_H + extra + CARD_GAP;
        }
        cardsContent = y - top;
        return out;
    }

    // ---- setting control geometry (shared by drawing and hit testing) --------------------------------

    private int rowX() { return cx0() + 10; }
    private int rowW() { return cx1() - cx0() - 20; }
    private int sliderY(Item it) { return it.y + 22; }
    private int stripX() { return rowX(); }
    private int stripW() { return rowW(); }
    private int stripY(Item it, int channel) { return it.y + 24 + channel * 12; }
    private static final int CHOICE_W = 150;
    private int choiceX() { return rowX() + rowW() - CHOICE_W; }
    private int hexX() { return rowX() + rowW() - 56 - 8 - 24; }

    private static String numberText(Setting s) {
        double v = s.number();
        return isInteger(s) ? Long.toString(Math.round(v)) : String.format(Locale.ROOT, "%.2f", v);
    }

    private static boolean isInteger(Setting s) {
        return s.minimum() == Math.rint(s.minimum()) && s.maximum() == Math.rint(s.maximum()) && s.maximum() - s.minimum() >= 2;
    }

    private TextField hexField(Setting s) {
        return hexFields.computeIfAbsent(s, k -> new TextField("RRGGBB", 8)
                .allow(c -> c < 128 && Character.digit(c, 16) >= 0));
    }

    private static String hexOf(int argb) {
        return String.format("%06X", argb & 0xFFFFFF);
    }

    private static boolean applyHex(Setting s, String text) {
        if (text.length() != 6 && text.length() != 8) {
            return false;
        }
        try {
            long v = Long.parseLong(text, 16);
            s.color(text.length() == 6 ? (int) (0xFF000000L | v) : (int) v);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // ---- rendering -------------------------------------------------------------------------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNano) / 1e9f);
        lastNano = now;
        open = Math.min(1f, open + dt * 7f);
        stepAnimations(dt);
        Theme th = Theme.current();

        g.fill(0, 0, width, height, Ui.alpha(0x000000, 0.45f * open));
        int slide = Math.round((1f - Ui.ease(open)) * 12f);
        g.pose().pushMatrix();
        g.pose().translate(0, slide);
        int my = mouseY - slide;

        Ui.roundRect(g, wx(), wy(), W, H, WIN_R, th.bg());
        renderHeader(g, th, mouseX, my);
        renderSide(g, th, mouseX, my);
        renderCards(g, th, mouseX, my);
        g.pose().popMatrix();
    }

    private void stepAnimations(float dt) {
        for (Module m : all()) {
            float target = m.enabled() ? 1f : 0f;
            float cur = switchAnim.getOrDefault(m.id(), target);
            switchAnim.put(m.id(), cur + Math.max(-1f, Math.min(1f, (target - cur) * Math.min(1f, dt * 14f))));
            float openTarget = GuiHost.expanded().contains(m.id()) ? 1f : 0f;
            float o = openAnim.getOrDefault(m.id(), openTarget);
            float next = o + Math.max(-1f, Math.min(1f, (openTarget - o) * Math.min(1f, dt * 14f)));
            openAnim.put(m.id(), Math.abs(next - openTarget) < 0.004f ? openTarget : next);
        }
    }

    private void renderHeader(GuiGraphicsExtractor g, Theme th, int mx, int my) {
        Ui.roundRect(g, wx() + 12, wy() + 14, 28, 28, 8, th.accent());
        Ui.textCentered(g, font, "N", wx() + 26, wy() + 24, th.bg() | 0xFF000000);
        Ui.text(g, font, "NeuroCanvas", wx() + 48, wy() + 18, th.text());
        Ui.text(g, font, version(), wx() + 48, wy() + 30, th.dim());

        searchBox.render(g, font, sbX(), sbY(), sbW(), SB_H, th, false);

        boolean hover = Ui.inside(mx, my, closeX(), closeY(), 22, 22);
        Ui.roundRect(g, closeX(), closeY(), 22, 22, 6, hover ? th.hover() : th.panel2());
        Ui.textCentered(g, font, "x", closeX() + 11, closeY() + 7, th.text());
    }

    private void renderSide(GuiGraphicsExtractor g, Theme th, int mx, int my) {
        List<Category> cats = categories();
        int ih = sideItemH(cats.size());
        for (int i = 0; i < cats.size(); i++) {
            Category c = cats.get(i);
            int y = sideItemY(i, ih);
            boolean sel = c == tab && searchBox.isEmpty();
            boolean hover = Ui.inside(mx, my, sideX(), y, sideW(), ih);
            if (sel) {
                Ui.roundRect(g, sideX(), y, sideW(), ih, 7, th.panel2());
                g.fill(sideX(), y + 5, sideX() + 3, y + ih - 5, th.accent());
            } else if (hover) {
                Ui.roundRect(g, sideX(), y, sideW(), ih, 7, th.panel());
            }
            Ui.textMid(g, font, c.displayName(), sideX() + 12, y, ih, sel ? th.text() : th.dim());
        }
        boolean hover = Ui.inside(mx, my, sideX(), hudBtnY(), sideW(), 24);
        Ui.roundRect(g, sideX(), hudBtnY(), sideW(), 24, 7, hover ? th.hover() : th.panel2());
        Ui.textCentered(g, font, "Редактор HUD", sideX() + sideW() / 2, hudBtnY() + 8, th.text());
    }

    private void renderCards(GuiGraphicsExtractor g, Theme th, int mx, int my) {
        List<Module> mods = visible();
        String title = searchBox.isEmpty() ? (tab == null ? "NeuroCanvas" : tab.displayName()) : "Поиск";
        String sub = searchBox.isEmpty() ? (tab == null ? "" : subtitle(tab)) : mods.size() + " найдено";
        Ui.text(g, font, title, cx0(), bodyTop() + 8, th.text());
        Ui.text(g, font, sub, cx0(), bodyTop() + 22, th.dim());

        if (mods.isEmpty()) {
            Ui.textCentered(g, font, all().isEmpty() ? "Модулей пока нет." : "Ничего не найдено.",
                    mainX() + mainW() / 2, vy0() + 30, th.dim());
            return;
        }
        List<Item> items = layout(mods);
        g.enableScissor(cx0() - 2, vy0(), cx1() + 2, vy1());
        for (Item it : items) {
            if (it.kind == Kind.HEAD) {
                renderHead(g, th, it, mx, my);
            }
        }
        for (Item it : items) {
            if (it.kind == Kind.KEY) {
                renderKey(g, th, it, mx, my);
            } else if (it.kind == Kind.MODE) {
                renderMode(g, th, it, mx, my);
            } else if (it.kind == Kind.ROW) {
                renderRow(g, th, it, mx, my);
            }
        }
        g.disableScissor();

        int viewport = vy1() - vy0();
        if (cardsContent > viewport) {
            int trackX = cx1() + 6;
            int thumbH = Math.max(16, viewport * viewport / cardsContent);
            int thumbY = vy0() + (int) ((viewport - thumbH) * (listScroll / (cardsContent - viewport)));
            Ui.roundRect(g, trackX, thumbY, 3, thumbH, 2, Ui.alpha(th.text(), 0.3f));
        }
    }

    private void renderHead(GuiGraphicsExtractor g, Theme th, Item it, int mx, int my) {
        Module m = it.m;
        boolean hover = Ui.inside(mx, my, cx0(), it.y, cx1() - cx0(), HEAD_H) && my >= vy0() && my < vy1();
        float on = switchAnim.getOrDefault(m.id(), m.enabled() ? 1f : 0f);
        Ui.roundRect(g, cx0(), it.y, cx1() - cx0(), it.h, 9, hover ? th.hover() : th.panel());
        Ui.text(g, font, Lang.tr(m.name()), cx0() + 12, it.y + 10, th.text());
        Ui.text(g, font, Ui.fit(font, Lang.tr(m.description()), toggleX() - cx0() - 24), cx0() + 12, it.y + 24, th.dim());
        Ui.roundRect(g, toggleX(), it.y + 13, 32, 18, 9, Ui.mix(th.hover(), th.accent(), on));
        int knob = toggleX() + 2 + Math.round(14 * on);
        Ui.roundRect(g, knob, it.y + 15, 14, 14, 7, 0xFFFFFFFF);
    }

    private void renderKey(GuiGraphicsExtractor g, Theme th, Item it, int mx, int my) {
        Module m = it.m;
        Ui.text(g, font, "Клавиша", rowX(), it.y + 10, th.dim());
        boolean binding = bindingFor == m;
        String label = binding ? "Нажмите клавишу..." : keyName(m.keybind());
        int bw = 110;
        int bx = rowX() + rowW() - bw;
        boolean hover = Ui.inside(mx, my, bx, it.y + 3, bw, KEY_H - 6);
        Ui.roundRect(g, bx, it.y + 3, bw, KEY_H - 6, 6, binding ? th.accent() : hover ? th.hover() : th.panel2());
        Ui.textCentered(g, font, label, bx + bw / 2, it.y + 3 + (KEY_H - 6 - 8) / 2, binding ? th.bg() | 0xFF000000 : th.text());
    }

    private void renderMode(GuiGraphicsExtractor g, Theme th, Item it, int mx, int my) {
        Ui.text(g, font, "Режим клавиши", rowX(), it.y + 10, th.dim());
        int bw = 110;
        int bx = rowX() + rowW() - bw;
        boolean hover = Ui.inside(mx, my, bx, it.y + 3, bw, KEY_H - 6);
        Ui.roundRect(g, bx, it.y + 3, bw, KEY_H - 6, 6, hover ? th.hover() : th.panel2());
        Ui.textCentered(g, font, it.m.hold() ? "Удержание" : "Переключение", bx + bw / 2, it.y + 3 + (KEY_H - 6 - 8) / 2, th.text());
    }

    private void renderRow(GuiGraphicsExtractor g, Theme th, Item it, int mx, int my) {
        Setting s = it.s;
        int x = rowX();
        int w = rowW();
        switch (s.type()) {
            case BOOLEAN -> {
                Ui.textMid(g, font, Lang.tr(s.name()), x, it.y, it.h, th.text());
                boolean on = s.bool();
                int tx = x + w - 32;
                Ui.roundRect(g, tx, it.y + 5, 32, 18, 9, on ? th.accent() : th.hover());
                Ui.roundRect(g, tx + (on ? 16 : 2), it.y + 7, 14, 14, 7, 0xFFFFFFFF);
            }
            case NUMBER -> {
                Ui.text(g, font, Lang.tr(s.name()), x, it.y + 4, th.text());
                String v = numberText(s);
                Ui.text(g, font, v, x + w - font.width(v), it.y + 4, th.dim());
                int sy = sliderY(it);
                double t = (s.number() - s.minimum()) / Math.max(1e-9, s.maximum() - s.minimum());
                Ui.roundRect(g, x, sy, w, 6, 3, th.hover());
                int fill = (int) Math.round(w * t);
                if (fill > 0) {
                    Ui.roundRect(g, x, sy, Math.max(6, fill), 6, 3, th.accent());
                }
                Ui.roundRect(g, x + fill - 5, sy - 2, 10, 10, 5, 0xFFFFFFFF);
            }
            case CHOICE -> {
                Ui.textMid(g, font, Lang.tr(s.name()), x, it.y, it.h, th.text());
                boolean hover = Ui.inside(mx, my, choiceX(), it.y + 3, CHOICE_W, it.h - 6);
                Ui.roundRect(g, choiceX(), it.y + 3, CHOICE_W, it.h - 6, 6, hover ? th.hover() : th.panel2());
                Ui.text(g, font, "<", choiceX() + 8, it.y + 10, th.dim());
                Ui.text(g, font, ">", choiceX() + CHOICE_W - 8 - font.width(">"), it.y + 10, th.dim());
                Ui.textCentered(g, font, Ui.fit(font, Lang.tr(s.choice()), CHOICE_W - 36), choiceX() + CHOICE_W / 2, it.y + 10, th.text());
            }
            case COLOR -> {
                Ui.text(g, font, Lang.tr(s.name()), x, it.y + 8, th.text());
                int sx = x + w - 24;
                Ui.roundRect(g, sx, it.y + 4, 24, 16, 5, 0xFF000000 | s.color());
                TextField hex = hexField(s);
                if (!hex.focused()) {
                    hex.setText(hexOf(s.color()));
                }
                hex.render(g, font, hexX() - 28, it.y + 3, 76, 18, th, false);
                float[] hsb = hsb(s.color());
                for (int ch = 0; ch < 3; ch++) {
                    int y = stripY(it, ch);
                    int segs = stripW() / 3;
                    for (int i = 0; i < segs; i++) {
                        float p = i / (float) (segs - 1);
                        int rgb = switch (ch) {
                            case 0 -> Color.HSBtoRGB(p, 1f, 1f);
                            case 1 -> Color.HSBtoRGB(hsb[0], p, hsb[2]);
                            default -> Color.HSBtoRGB(hsb[0], hsb[1], p);
                        };
                        g.fill(x + i * 3, y, x + i * 3 + 3, y + 8, 0xFF000000 | rgb);
                    }
                    int hx = x + Math.round(stripW() * hsb[ch]);
                    g.outline(hx - 2, y - 1, 4, 10, 0xFFFFFFFF);
                }
            }
        }
    }

    private static float[] hsb(int argb) {
        return Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, null);
    }

    // ---- input ---------------------------------------------------------------------------------------

    private void focus(TextField field) {
        if (activeField != null && activeField != field) {
            activeField.setFocused(false);
        }
        activeField = field;
        if (field != null) {
            field.setFocused(true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y() - Math.round((1f - Ui.ease(open)) * 12f);
        int button = event.button();
        bindingFor = null;

        if (Ui.inside(mx, my, closeX(), closeY(), 22, 22)) {
            onClose();
            return true;
        }
        if (Ui.inside(mx, my, sbX(), sbY(), sbW(), SB_H)) {
            focus(searchBox);
            return true;
        }
        focus(null);
        if (Ui.inside(mx, my, sideX(), hudBtnY(), sideW(), 24)) {
            minecraft.setScreenAndShow(new HudEditor(this));
            return true;
        }
        List<Category> cats = categories();
        int ih = sideItemH(cats.size());
        for (int i = 0; i < cats.size(); i++) {
            if (Ui.inside(mx, my, sideX(), sideItemY(i, ih), sideW(), ih)) {
                if (tab != cats.get(i)) {
                    tab = cats.get(i);
                    listScroll = 0;
                }
                searchBox.setText("");
                return true;
            }
        }
        if (my < vy0() || my >= vy1() || mx < cx0() || mx >= cx1()) {
            return super.mouseClicked(event, doubleClick);
        }
        for (Item it : layout(visible())) {
            if (my < it.y || my >= it.y + it.h) {
                continue;
            }
            if (it.kind == Kind.HEAD) {
                if (my >= it.y + HEAD_H) {
                    continue;
                }
                if (Ui.inside(mx, my, toggleX() - 6, it.y + 8, 44, 28)) {
                    it.m.toggle();
                } else {
                    Set<String> expanded = GuiHost.expanded();
                    if (!expanded.remove(it.m.id())) {
                        expanded.add(it.m.id());
                    }
                }
                return true;
            }
            if (it.kind == Kind.KEY) {
                bindingFor = it.m;
                return true;
            }
            if (it.kind == Kind.MODE) {
                it.m.setHold(!it.m.hold());
                return true;
            }
            if (it.kind == Kind.ROW && clickRow(it, mx, my)) {
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean clickRow(Item it, double mx, double my) {
        Setting s = it.s;
        switch (s.type()) {
            case BOOLEAN -> s.bool(!s.bool());
            case NUMBER -> {
                dragging = s;
                dragTo(it, mx, my);
            }
            case CHOICE -> {
                if (!Ui.inside(mx, my, choiceX(), it.y + 3, CHOICE_W, it.h - 6)) {
                    return false;
                }
                List<String> choices = s.choices();
                int i = choices.indexOf(s.choice());
                int step = mx < choiceX() + CHOICE_W / 2.0 ? -1 : 1;
                s.choice(choices.get(Math.floorMod(i + step, choices.size())));
            }
            case COLOR -> {
                if (Ui.inside(mx, my, hexX() - 28, it.y + 3, 76, 18)) {
                    TextField hex = hexField(s);
                    focus(hex);
                    return true;
                }
                for (int ch = 0; ch < 3; ch++) {
                    if (my >= stripY(it, ch) - 2 && my < stripY(it, ch) + 10) {
                        dragging = s;
                        dragChannel = ch;
                        dragTo(it, mx, my);
                        return true;
                    }
                }
                return false;
            }
        }
        return true;
    }

    private Item itemFor(Setting s) {
        for (Item it : layout(visible())) {
            if (it.s == s) {
                return it;
            }
        }
        return null;
    }

    private void dragTo(Item it, double mx, double my) {
        Setting s = it.s;
        float t = (float) Math.max(0, Math.min(1, (mx - rowX()) / rowW()));
        if (s.type() == Setting.Type.NUMBER) {
            double v = s.minimum() + t * (s.maximum() - s.minimum());
            if (isInteger(s)) {
                v = Math.round(v);
            } else {
                v = Math.round(v * 100.0) / 100.0;
            }
            s.number(v);
        } else if (s.type() == Setting.Type.COLOR) {
            float[] hsb = hsb(s.color());
            hsb[dragChannel] = t;
            int rgb = Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
            s.color((s.color() & 0xFF000000) | rgb);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            Item it = itemFor(dragging);
            if (it != null) {
                dragTo(it, event.x(), event.y());
            }
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        listScroll -= scrollY * 28;
        clampScroll(visible());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (bindingFor != null) {
            int key = event.key();
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                // cancel
            } else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
                bindingFor.setKeybind(-1);
            } else {
                bindingFor.setKeybind(key);
            }
            bindingFor = null;
            swallowChar = true;
            return true;
        }
        if (activeField != null) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                focus(null);
                return true;
            }
            if (activeField.keyPressed(event)) {
                syncColor();
                return true;
            }
            return true;
        }
        if (event.key() == GuiKeys.openKey()) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (swallowChar) {
            swallowChar = false;
            return true;
        }
        if (activeField != null && activeField.charTyped(event)) {
            if (activeField == searchBox) {
                listScroll = 0;
            }
            syncColor();
            return true;
        }
        return super.charTyped(event);
    }

    /** Applies the hex box that is being typed in, as soon as it holds a full colour. */
    private void syncColor() {
        for (Map.Entry<Setting, TextField> e : hexFields.entrySet()) {
            if (e.getValue() == activeField) {
                applyHex(e.getKey(), e.getValue().text());
            }
        }
    }
}
