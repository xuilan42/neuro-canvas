package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;

/** Caps attacks per second so combat stays inside a configured click window. */
public final class Pace extends Module {
    private static volatile Pace active;
    private static long nextAllowedMs;

    private final Setting cpsCeiling = add(Setting.number("CPS ceiling", 1, 15, 8));

    public Pace() {
        super("Pace", Category.COMBAT, "Caps attacks per second inside a configured click window", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (enabled) {
            if (active != this) {
                nextAllowedMs = 0L;
            }
            active = this;
        } else if (active == this) {
            active = null;
        }
    }

    public static boolean allowAttack() {
        Pace module = active;
        if (module == null || !module.enabled) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (now < nextAllowedMs) {
            return false;
        }
        double interval = 1000.0 / Math.max(1.0, module.cpsCeiling.value);
        interval *= 0.9 + ThreadLocalRandom.current().nextDouble() * 0.2;
        nextAllowedMs = now + Math.round(interval);
        return true;
    }
}
