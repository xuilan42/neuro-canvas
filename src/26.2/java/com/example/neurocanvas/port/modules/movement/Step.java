package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;

/** Raises the entity step height while enabled. */
public final class Step extends Module {
    private static volatile Step active;

    private final Setting height;

    public Step() {
        super("step", "Step", "Raises the step height so the player walks up full blocks.", Category.MOVEMENT);
        height = add(Setting.number("Height", 1.0, 0.6, 2.0));
    }

    @Override
    protected void onEnable() {
        active = this;
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
    }

    public static float stepHeight(float vanilla) {
        Step module = active;
        return module == null || !module.enabled() ? vanilla : (float) Math.max(vanilla, module.height.number());
    }
}
