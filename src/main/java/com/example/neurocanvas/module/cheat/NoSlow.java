package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;

/** Removes the movement slowdown applied while using items. */
public final class NoSlow extends Module {
    private static volatile NoSlow active;

    private final Setting useItem = add(Setting.bool("Использование предметов", true));

    public NoSlow() {
        super("NoSlow", Category.MOVEMENT, "Убирает замедление при использовании предметов", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        active = enabled ? this : (active == this ? null : active);
    }

    /** True when vanilla slowdown should be suppressed. */
    public static boolean blockSlowdown() {
        NoSlow module = active;
        return module != null && module.enabled && module.useItem.on();
    }
}
