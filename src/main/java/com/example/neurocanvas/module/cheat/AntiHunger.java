package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import net.minecraft.client.MinecraftClient;

/** Hides the sprint command from the server to reduce food exhaustion. */
public final class AntiHunger extends Module {
    private static volatile AntiHunger active;

    public AntiHunger() {
        super("AntiHunger", Category.COMBAT, "Hides the sprint command from the server to reduce food exhaustion", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        active = enabled ? this : (active == this ? null : active);
    }

    public static boolean isActive() {
        AntiHunger module = active;
        return module != null && module.enabled;
    }
}
