package com.example.neurocanvas.client;

import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Keyboard codes stay unchanged in presets; mouse buttons occupy a separate range. */
public final class ModuleKeys {
    private static final int MOUSE_BASE = 1000;

    private ModuleKeys() { }

    public static int mouse(int button) {
        return button >= 0 && button <= GLFW.GLFW_MOUSE_BUTTON_LAST ? MOUSE_BASE + button : -1;
    }

    public static boolean isMouse(int code) {
        return code >= MOUSE_BASE && code <= MOUSE_BASE + GLFW.GLFW_MOUSE_BUTTON_LAST;
    }

    public static boolean down(long window, int code) {
        if (isMouse(code)) {
            return GLFW.glfwGetMouseButton(window, code - MOUSE_BASE) == GLFW.GLFW_PRESS;
        }
        return code >= GLFW.GLFW_KEY_SPACE && code <= GLFW.GLFW_KEY_LAST && InputUtil.isKeyPressed(window, code);
    }

    public static String name(int code) {
        if (isMouse(code)) {
            return "Mouse " + (code - MOUSE_BASE + 1);
        }
        return code < GLFW.GLFW_KEY_SPACE || code > GLFW.GLFW_KEY_LAST ? "Нет"
                : InputUtil.fromKeyCode(code, 0).getLocalizedText().getString();
    }
}
