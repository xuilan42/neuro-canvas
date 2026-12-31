package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;

/** Removes the movement slowdown applied while using food, shields or other items. */
public final class NoSlow extends Module {
    private static volatile NoSlow active;

    private final Setting useItem;

    public NoSlow() {
        super("noslow", "NoSlow", "Removes the movement slowdown applied while using items.", Category.MOVEMENT);
        useItem = add(Setting.bool("UseItem", true));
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

    public static boolean shouldSlowdown() {
        NoSlow module = active;
        return module == null || !module.enabled() || !module.useItem.bool();
    }
}
