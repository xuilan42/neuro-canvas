package com.example.neurocanvas.port.core;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;

/** Polls module keybinds once per client tick and toggles modules on key-down edges. */
public final class KeybindManager {
    private final Map<String, Boolean> pressed = new HashMap<>();

    /** Returns true when at least one module toggled during this poll. */
    public boolean poll(Minecraft minecraft, Iterable<Module> modules) {
        if (minecraft.player == null) {
            pressed.clear();
            return false;
        }
        boolean screenOpen = minecraft.gui.screen() != null;
        Set<String> seen = new HashSet<>();
        boolean changed = false;
        for (Module module : modules) {
            int key = module.keybind();
            if (key < 0) {
                continue;
            }
            // Keyed by module id + key so rebinding starts from a clean edge state.
            String id = module.id() + '#' + key;
            seen.add(id);
            boolean down = InputConstants.isKeyDown(minecraft.getWindow(), key);
            boolean was = pressed.put(id, down) == Boolean.TRUE;
            if (!screenOpen && down && !was) {
                module.toggle();
                changed = true;
            }
        }
        pressed.keySet().retainAll(seen);
        return changed;
    }

    public void reset() {
        pressed.clear();
    }
}
