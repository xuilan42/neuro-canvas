package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;

/** Cancels or reverses incoming knockback for the local player. */
public final class AntiKnockback extends Module {
    private static volatile AntiKnockback active;

    private final Setting mode = add(Setting.choice("Mode", 0, "Reduce", "Cancel", "Reverse"));
    private final Setting horizontal = add(Setting.number("Horizontal", 0, 100, 70));
    private final Setting vertical = add(Setting.number("Vertical", 0, 100, 100));
    private final Setting probability = add(Setting.number("Probability", 0, 100, 80));

    public AntiKnockback() {
        super("AntiKnockback", Category.COMBAT, "Cancels or reverses incoming knockback for the local player", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        active = enabled ? this : (active == this ? null : active);
    }

    /** Returns scaled [x, y, z] for the local player, or null when the packet should pass through. */
    public static double[] scale(double x, double y, double z) {
        AntiKnockback module = active;
        if (module == null || !module.enabled) {
            return null;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 >= module.probability.value) {
            return null;
        }
        double h;
        double v;
        switch (module.mode.option()) {
            case "Cancel" -> { h = 0.0; v = 0.0; }
            case "Reverse" -> { h = -1.0; v = -1.0; }
            default -> { h = 1.0 - module.horizontal.value / 100.0; v = 1.0 - module.vertical.value / 100.0; }
        }
        return new double[] {x * h, y * v, z * h};
    }
}
