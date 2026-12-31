package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;

/** Extends the interaction reach used by combat modules and vanilla picking. */
public final class Reach extends Module {
    private static volatile Reach active;

    private final Setting range = add(Setting.number("Range", 3.0, 6.0, 3.5));

    public Reach() {
        super("Reach", Category.COMBAT, "Extends entity reach up to the configured distance", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        active = enabled ? this : (active == this ? null : active);
    }

    public static double reachRange() {
        Reach module = active;
        return module == null || !module.enabled ? 0.0 : module.range.value;
    }

    public static double overrideRange(double vanilla) {
        return Math.max(vanilla, reachRange());
    }
}
