package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;

/** Raises the entity step height while enabled. */
public final class Step extends Module {
    private static volatile Step active;

    private final Setting height = add(Setting.number("Height", 0.6, 2.0, 1.0));

    public Step() {
        super("Step", Category.MISC, "Raises the step height so the player walks up full blocks", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        active = enabled ? this : (active == this ? null : active);
    }

    public static float stepHeight(float vanilla) {
        Step module = active;
        return module == null || !module.enabled ? vanilla : (float) Math.max(vanilla, module.height.value);
    }
}
