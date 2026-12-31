package com.example.neurocanvas.port.gui;

import com.example.neurocanvas.port.core.HudLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag HUD elements to where you want them. Esc returns to the menu and saves. */
public final class HudEditor extends Screen {
    private final Screen parent;
    private HudLayout.Element dragging;
    private int grabX;
    private int grabY;

    public HudEditor(Screen parent) {
        super(Component.literal("HUD editor"));
        this.parent = parent;
    }

    private HudLayout layout() {
        return GuiHost.modules().hudLayout();
    }

    private static int sw(HudLayout.Element e) {
        return Math.round(e.width() * e.scale());
    }

    private static int sh(HudLayout.Element e) {
        return Math.round(e.height() * e.scale());
    }

    private int realX(HudLayout.Element e) {
        return (int) Math.round(e.x(width, sw(e)));
    }

    private int realY(HudLayout.Element e) {
        return (int) Math.round(e.y(height, sh(e)));
    }

    private int resetX() { return width / 2 - 60; }
    private int resetY() { return height - 40; }

    private List<HudLayout.Element> topFirst() {
        List<HudLayout.Element> list = new ArrayList<>(layout().elements());
        Collections.reverse(list);
        return list;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Theme th = Theme.current();
        g.fill(0, 0, width, height, Ui.alpha(0x000000, 0.55f));
        Ui.textCentered(g, font, "Drag the elements. They stick to the left, centre or right and the top, middle or bottom. Wheel over an element changes its size. Esc to finish.", width / 2, 14, th.text());

        int guide = Ui.alpha(0xFFFFFF, 0.18f);
        g.fill(width / 2, 0, width / 2 + 1, height, guide);
        g.fill(0, height / 2, width, height / 2 + 1, guide);
        g.fill(width / 3, 0, width / 3 + 1, height, guide);
        g.fill(width * 2 / 3, 0, width * 2 / 3 + 1, height, guide);
        for (HudLayout.Element e : layout().elements()) {
            int x = realX(e);
            int y = realY(e);
            int ew = sw(e);
            int eh = sh(e);
            boolean hover = Ui.inside(mouseX, mouseY, x, y, ew, eh) || e == dragging;
            Ui.roundRect(g, x - 2, y - 2, ew + 4, eh + 4, 5, hover ? th.accent() : Ui.alpha(0xFFFFFF, 0.35f));
            Ui.roundRect(g, x - 1, y - 1, ew + 2, eh + 2, 4, 0xFF000000 | (th.panel() & 0xFFFFFF));
            Ui.textCentered(g, font, Ui.fit(font, e.id(), ew), x + ew / 2, y + Math.max(0, (Math.min(eh, 14) - 8) / 2 + 1), th.text());
            if (hover) {
                Ui.textCentered(g, font, "size x" + String.format(java.util.Locale.ROOT, "%.2f", e.scale()) + "  (wheel)", x + ew / 2, y + eh + 6, th.dim());
            }
            if (e == dragging) {
                String[] h = {"left", "centre", "right"};
                String[] v = {"top", "middle", "bottom"};
                int i = e.anchor().ordinal();
                Ui.textCentered(g, font, v[i / 3] + " " + h[i % 3], width / 2, 30, th.accent());
            }
        }

        boolean hoverReset = Ui.inside(mouseX, mouseY, resetX(), resetY(), 120, 22);
        Ui.roundRect(g, resetX(), resetY(), 120, 22, 6, hoverReset ? th.hover() : th.panel2());
        Ui.textCentered(g, font, "Reset positions", resetX() + 60, resetY() + 7, th.text());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (Ui.inside(mx, my, resetX(), resetY(), 120, 22)) {
            layout().resetAll();
            return true;
        }
        for (HudLayout.Element e : topFirst()) {
            int x = realX(e);
            int y = realY(e);
            if (Ui.inside(mx, my, x, y, sw(e), sh(e))) {
                dragging = e;
                grabX = (int) mx - x;
                grabY = (int) my - y;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) {
            return super.mouseDragged(event, dx, dy);
        }
        int w = sw(dragging);
        int h = sh(dragging);
        int left = (int) event.x() - grabX;
        int top = (int) event.y() - grabY;
        left = Math.max(0, Math.min(width - w, left));
        top = Math.max(0, Math.min(height - h, top));
        // Stick to whichever third of the screen the element's centre is in.
        int col = Math.min(2, Math.max(0, (left + w / 2) * 3 / Math.max(1, width)));
        int row = Math.min(2, Math.max(0, (top + h / 2) * 3 / Math.max(1, height)));
        HudLayout.Anchor anchor = HudLayout.Anchor.values()[row * 3 + col];
        dragging.setAnchor(anchor);
        dragging.setOffset(left - col / 2.0 * (width - w), top - row / 2.0 * (height - h));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        for (HudLayout.Element e : topFirst()) {
            if (Ui.inside(mx, my, realX(e), realY(e), sw(e), sh(e))) {
                // Keep the anchor corner fixed: only the offset-relative top-left moves with the new size.
                e.setScale(e.scale() + (float) scrollY * 0.05f);
                return true;
            }
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        minecraft.setScreenAndShow(parent);
    }

    @Override
    public void removed() {
        GuiHost.saveModules();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
