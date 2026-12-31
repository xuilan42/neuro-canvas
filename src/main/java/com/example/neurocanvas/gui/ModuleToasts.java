package com.example.neurocanvas.gui;

import com.example.neurocanvas.module.Interface;
import com.example.neurocanvas.module.Module;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Short, animated notifications for actual module state changes, including keybinds and presets. */
public final class ModuleToasts {
    private static final long DURATION = 2600;
    private static final int LIMIT = 4;
    private static final Map<Module, Boolean> STATES = new IdentityHashMap<>();
    private static final List<Entry> ENTRIES = new ArrayList<>();

    private ModuleToasts() { }

    private static final class Entry {
        final Module module;
        final boolean enabled;
        final long start;
        float y = Float.NaN;
        long last;

        Entry(Module module, long now) {
            this.module = module;
            enabled = module.enabled;
            start = last = now;
        }
    }

    public static void reset(List<Module> modules) {
        STATES.clear();
        ENTRIES.clear();
        for (Module module : modules) {
            STATES.put(module, module.enabled);
        }
    }

    public static void observe(List<Module> modules) {
        long now = System.nanoTime() / 1_000_000L;
        boolean show = Interface.moduleNotifications();
        if (!show) {
            ENTRIES.clear();
        }
        for (Module module : modules) {
            Boolean before = STATES.put(module, module.enabled);
            if (!show || module.alwaysOn || before == null || before == module.enabled) {
                continue;
            }
            ENTRIES.removeIf(entry -> entry.module == module);
            ENTRIES.add(0, new Entry(module, now));
            if (ENTRIES.size() > LIMIT) {
                ENTRIES.remove(ENTRIES.size() - 1);
            }
        }
    }

    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (!Interface.moduleNotifications()) {
            ENTRIES.clear();
            return;
        }
        long now = System.nanoTime() / 1_000_000L;
        boolean anim = Interface.animations();
        int width = ctx.getScaledWindowWidth();
        int height = ctx.getScaledWindowHeight();
        int y = height - 14;
        for (Iterator<Entry> it = ENTRIES.iterator(); it.hasNext();) {
            Entry entry = it.next();
            long age = now - entry.start;
            if (age >= DURATION) {
                it.remove();
                continue;
            }
            String status = entry.enabled ? "Включён" : "Выключен";
            int color = entry.enabled ? 0xFF72E0AD : 0xFFFF858D;
            int w = Math.min(width - 20, Math.max(108, Math.max(Ui.width(mc.textRenderer, entry.module.name),
                    Ui.width(mc.textRenderer, status)) + 42));
            if (w < 48 || y < 36) {
                continue;
            }
            float in = Math.min(1f, age / 220f);
            float out = Math.min(1f, (DURATION - age) / 260f);
            float visible = anim ? Math.min(1f - (1f - in) * (1f - in) * (1f - in), out * out * (3f - 2f * out)) : 1f;
            int targetY = y - 34;
            float dt = Math.min(0.1f, Math.max(0f, (now - entry.last) / 1000f));
            entry.last = now;
            entry.y = Float.isNaN(entry.y) || !anim ? targetY : targetY + (entry.y - targetY) * (float) Math.exp(-18f * dt);
            int top = Math.round(entry.y);
            int x = width - w - 10 + Math.round((1f - visible) * (w + 14));
            // Avoid drawing vanishing text with alpha below the vanilla text renderer's minimum.
            if (visible > 0.04f) {
                Ui.roundRect(ctx, x, top + 2, w, 34, 7, Ui.alpha(0x000000, 0.25f * visible));
                Ui.roundRect(ctx, x, top, w, 34, 7, Ui.alpha(0x1B202B, 0.96f * visible));
                Ui.outline(ctx, x, top, w, 34, 7, -0.75f, 0f, Ui.alpha(color, 0.42f * visible), Ui.alpha(color, 0.42f * visible));
                Ui.roundRect(ctx, x + 7, top + 8, 18, 18, 5, Ui.alpha(color, 0.18f * visible));
                Ui.textCentered(ctx, mc.textRenderer, entry.enabled ? "+" : "−", x + 16, top + 13, Ui.alpha(color, visible));
                Ui.text(ctx, mc.textRenderer, Ui.fit(mc.textRenderer, entry.module.name, w - 37), x + 32, top + 7, Ui.alpha(0xEAF0FA, visible));
                Ui.text(ctx, mc.textRenderer, status, x + 32, top + 18, Ui.alpha(color, visible));
                int progress = Math.round((w - 14) * (1f - age / (float) DURATION));
                Ui.roundRect(ctx, x + 7, top + 31, progress, 1, 0, Ui.alpha(color, 0.75f * visible));
            }
            y -= 40;
        }
    }
}
