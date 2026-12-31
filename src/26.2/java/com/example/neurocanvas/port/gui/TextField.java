package com.example.neurocanvas.port.gui;

import java.util.function.IntPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** A minimal single-line text input that draws in the menu theme and is driven by the owning screen. */
public final class TextField {
    private final String placeholder;
    private final int maxLength;
    private IntPredicate allowed = c -> c >= 32 && c != 127;
    private StringBuilder text = new StringBuilder();
    private int cursor;
    private boolean focused;

    public TextField(String placeholder, int maxLength) {
        this.placeholder = placeholder;
        this.maxLength = maxLength;
    }

    public TextField allow(IntPredicate allowed) {
        this.allowed = allowed;
        return this;
    }

    public String text() {
        return text.toString();
    }

    public boolean isEmpty() {
        return text.length() == 0;
    }

    public void setText(String value) {
        text = new StringBuilder(value == null ? "" : value);
        if (text.length() > maxLength) {
            text.setLength(maxLength);
        }
        cursor = text.length();
    }

    public boolean focused() {
        return focused;
    }

    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    public boolean charTyped(CharacterEvent event) {
        if (!focused || !allowed.test(event.codepoint())) {
            return false;
        }
        insert(event.codepointAsString());
        return true;
    }

    private void insert(String s) {
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if (text.length() >= maxLength || !allowed.test(cp)) {
                continue;
            }
            text.insert(cursor, new String(Character.toChars(cp)));
            cursor += Character.charCount(cp);
        }
    }

    public boolean keyPressed(KeyEvent event) {
        if (!focused) {
            return false;
        }
        if (event.isPaste()) {
            insert(Minecraft.getInstance().keyboardHandler.getClipboard());
            return true;
        }
        if (event.isCopy()) {
            Minecraft.getInstance().keyboardHandler.setClipboard(text.toString());
            return true;
        }
        if (event.isSelectAll()) {
            cursor = text.length();
            return true;
        }
        switch (event.key()) {
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (cursor > 0) {
                    text.deleteCharAt(--cursor);
                }
            }
            case GLFW.GLFW_KEY_DELETE -> {
                if (cursor < text.length()) {
                    text.deleteCharAt(cursor);
                }
            }
            case GLFW.GLFW_KEY_LEFT -> cursor = Math.max(0, cursor - 1);
            case GLFW.GLFW_KEY_RIGHT -> cursor = Math.min(text.length(), cursor + 1);
            case GLFW.GLFW_KEY_HOME -> cursor = 0;
            case GLFW.GLFW_KEY_END -> cursor = text.length();
            default -> {
                return false;
            }
        }
        return true;
    }

    public void render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, Theme th, boolean error) {
        Ui.roundRect(g, x, y, w, h, 5, focused ? th.accent() : th.hover());
        Ui.roundRect(g, x + 1, y + 1, w - 2, h - 2, 4, th.panel2());
        int inner = w - 12;
        if (text.length() == 0 && !focused) {
            Ui.textMid(g, font, Ui.fit(font, placeholder, inner), x + 6, y, h, th.dim());
            return;
        }
        String shown = text.toString();
        int start = 0;
        while (start < cursor && font.width(shown.substring(start, cursor)) > inner) {
            start++;
        }
        String visible = font.plainSubstrByWidth(shown.substring(start), inner);
        Ui.textMid(g, font, visible, x + 6, y, h, error ? 0xFFFF6B6B : th.text());
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = x + 6 + font.width(shown.substring(start, cursor));
            g.fill(cx, y + 5, cx + 1, y + h - 5, th.text());
        }
    }
}
