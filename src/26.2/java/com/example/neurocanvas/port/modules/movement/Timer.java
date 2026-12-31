package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;

/** Scales client game time, changing how many ticks run per real second. */
public final class Timer extends Module {
    private static volatile Timer active;

    private final Setting multiplier;

    public Timer() {
        super("timer", "Timer", "Scales client game time so ticks run faster or slower.", Category.MOVEMENT);
        multiplier = add(Setting.number("Multiplier", 1.2, 0.5, 5.0));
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

    public static double multiplier() {
        Timer module = active;
        return module == null || !module.enabled() ? 1.0 : module.multiplier.number();
    }
}
