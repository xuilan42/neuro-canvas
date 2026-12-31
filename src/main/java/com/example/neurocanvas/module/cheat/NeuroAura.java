package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/** Learns the player's own attack intervals and camera turn speed and feeds them to KillAura. */
public final class NeuroAura extends Module {
    private static volatile NeuroAura active;

    private final Setting samples = add(Setting.number("Сэмплы", 10, 200, 40));
    private final Setting variation = add(Setting.number("Разброс", 0, 1, 0.3));
    private final Setting confidence = add(Setting.number("Уверенность", 0, 100, 60));
    private final Setting stressAdapt = add(Setting.bool("Адаптация к стрессу", true));

    private int attackSamples;
    private double intervalSum;
    private double intervalSqSum;
    private long lastAttackMs;
    private boolean yawInit;
    private float previousYaw;
    private double turnSum;
    private long turnSamples;
    private boolean wasEnabled;

    public NeuroAura() {
        super("NeuroAura", Category.COMBAT, "Изучает твой ритм атак и скорость поворота камеры для KillAura", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (enabled && !wasEnabled) {
            wasEnabled = true;
            active = this;
            attackSamples = 0;
            intervalSum = 0.0;
            intervalSqSum = 0.0;
            lastAttackMs = 0L;
            yawInit = false;
            turnSum = 0.0;
            turnSamples = 0L;
        } else if (!enabled && wasEnabled) {
            wasEnabled = false;
            if (active == this) {
                active = null;
            }
            return;
        }
        if (!enabled || mc.player == null) {
            return;
        }
        ClientPlayerEntity player = mc.player;
        if (!yawInit) {
            previousYaw = player.getYaw();
            yawInit = true;
            return;
        }
        double delta = Math.abs(MathHelper.wrapDegrees(player.getYaw() - previousYaw));
        previousYaw = player.getYaw();
        if (delta > 0.01 && delta < 90.0) {
            turnSum += delta;
            turnSamples++;
        }
    }

    public static void recordAttack() {
        NeuroAura module = active;
        if (module == null || !module.enabled) {
            return;
        }
        long now = System.currentTimeMillis();
        if (module.lastAttackMs > 0L) {
            long interval = now - module.lastAttackMs;
            if (interval >= 30L && interval <= 1200L) {
                module.attackSamples++;
                module.intervalSum += interval;
                module.intervalSqSum += (double) interval * interval;
            }
        }
        module.lastAttackMs = now;
    }

    public static boolean ready() {
        NeuroAura module = active;
        if (module == null || !module.enabled) {
            return false;
        }
        int needed = (int) Math.max(5.0, module.samples.value);
        if (module.attackSamples < needed) {
            return false;
        }
        double conf = Math.min(100.0, 100.0 * module.attackSamples / needed);
        return conf >= module.confidence.value;
    }

    public static long intervalMs() {
        NeuroAura module = active;
        if (module == null || module.attackSamples == 0) {
            return 0L;
        }
        double mean = module.intervalSum / module.attackSamples;
        double variance = Math.max(0.0, module.intervalSqSum / module.attackSamples - mean * mean);
        double value = mean + ThreadLocalRandom.current().nextGaussian() * Math.sqrt(variance) * module.variation.value;
        return Math.max(50L, Math.round(value));
    }

    public static double turnSpeedCap() {
        NeuroAura module = active;
        if (module == null || module.turnSamples < 20L) {
            return 90.0;
        }
        return Math.max(8.0, Math.min(90.0, module.turnSum / module.turnSamples * 4.0));
    }
}
