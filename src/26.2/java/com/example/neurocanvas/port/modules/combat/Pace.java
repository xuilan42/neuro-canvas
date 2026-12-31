package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import java.util.concurrent.ThreadLocalRandom;

/** Caps attacks per second so combat stays inside a configured click window. */
public final class Pace extends Module {
    private static volatile Pace active;

    private final Setting cpsCeiling;

    private static long nextAllowedMs;

    public Pace() {
        super("pace", "Pace", "Caps attacks per second so combat stays inside a configured click window.", Category.COMBAT);
        cpsCeiling = add(Setting.number("CpsCeiling", 8.0, 1.0, 15.0));
    }

    @Override
    protected void onEnable() {
        active = this;
        nextAllowedMs = 0L;
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
    }

    /** Called from the game-mode attack mixin; returns false to cancel the attack. */
    public static boolean allowAttack() {
        Pace module = active;
        if (module == null || !module.enabled()) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (now < nextAllowedMs) {
            return false;
        }
        double interval = 1000.0 / Math.max(1.0, module.cpsCeiling.number());
        interval *= 0.9 + ThreadLocalRandom.current().nextDouble() * 0.2;
        nextAllowedMs = now + Math.round(interval);
        return true;
    }
}
