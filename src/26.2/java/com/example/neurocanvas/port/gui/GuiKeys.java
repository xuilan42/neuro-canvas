package com.example.neurocanvas.port.gui;

import com.example.neurocanvas.port.core.Module;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Registers the menu key (Right Shift by default, as before) and fires module keybinds while no screen is open. */
public final class GuiKeys {
    private static KeyMapping openGui;
    private static final Set<String> HELD = new HashSet<>();

    private GuiKeys() { }

    public static void register() {
        openGui = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.neurocanvas.gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(GuiKeys::tick);
    }

    /** Opens the menu in the view chosen in Interface -> Вид меню. */
    private static net.minecraft.client.gui.screens.Screen menuScreen() {
        Module iface = GuiHost.modules().get("interface");
        boolean window = iface instanceof com.example.neurocanvas.port.modules.misc.InterfaceModule im && im.windowView();
        return window ? new ClickGui(null) : new PanelGui(null);
    }

    /** Key code currently bound to the menu. */
    public static int openKey() {
        return openGui == null ? GLFW.GLFW_KEY_RIGHT_SHIFT : KeyMappingHelper.getBoundKeyOf(openGui).getValue();
    }

    private static void tick(Minecraft mc) {
        while (openGui.consumeClick()) {
            mc.setScreenAndShow(menuScreen());
        }
        if (mc.gui.screen() != null || mc.getWindow() == null) {
            HELD.clear();
            return;
        }
        for (Module m : GuiHost.modules().modules()) {
            if (m.keybind() < 0) {
                continue;
            }
            boolean down = InputConstants.isKeyDown(mc.getWindow(), m.keybind());
            if (m.hold()) {
                m.setEnabled(down);
                continue;
            }
            if (down && HELD.add(m.id())) {
                m.toggle();
            } else if (!down) {
                HELD.remove(m.id());
            }
        }
    }
}
