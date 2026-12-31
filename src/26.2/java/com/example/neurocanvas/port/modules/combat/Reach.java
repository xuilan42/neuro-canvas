package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;

/** Extends the effective entity interaction range for combat modules and vanilla picking. */
public final class Reach extends Module {
    private static volatile Reach active;

    private final Setting range;

    public Reach() {
        super("reach", "Reach", "Extends entity reach up to the configured distance.", Category.COMBAT);
        range = add(Setting.number("Range", 3.5, 3.0, 6.0));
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

    /** Configured reach while enabled, or 0 when disabled. */
    public static double reachRange() {
        Reach module = active;
        return module == null || !module.enabled() ? 0.0 : module.range.number();
    }

    public static double overrideRange(double vanilla) {
        return Math.max(vanilla, reachRange());
    }
}
