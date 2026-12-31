package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;

/** Scales client game time, changing how many ticks run per real second. */
public final class Timer extends Module {
    private static volatile Timer active;

    private final Setting multiplier = add(Setting.number("Множитель", 0.5, 5.0, 1.2));

    public Timer() {
        super("Timer", Category.MOVEMENT, "Масштабирует время клиента: тики быстрее или медленнее", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        active = enabled ? this : (active == this ? null : active);
    }

    public static double multiplier() {
        Timer module = active;
        return module == null || !module.enabled ? 1.0 : module.multiplier.value;
    }
}
