package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.RotationController;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.player.LocalPlayer;

/** Learns the player's own attack intervals and camera turn speed and feeds them to KillAura. */
public final class NeuroAura extends Module {
    private static volatile NeuroAura active;

    private final Setting samples;
    private final Setting variation;
    private final Setting confidence;
    private final Setting stressAdapt;

    private int attackSamples;
    private double intervalSum;
    private double intervalSqSum;
    private long lastAttackMs;
    private boolean yawInitialized;
    private float previousYaw;
    private double turnSum;
    private long turnSamples;

    public NeuroAura() {
        super("neuroaura", "NeuroAura", "Learns the player's own attack rhythm and camera turn speed, then feeds it to KillAura.", Category.COMBAT);
        samples = add(Setting.number("Samples", 40.0, 10.0, 200.0));
        variation = add(Setting.number("Variation", 0.3, 0.0, 1.0));
        confidence = add(Setting.number("Confidence", 60.0, 0.0, 100.0));
        stressAdapt = add(Setting.bool("StressAdapt", true));
    }

    @Override
    protected void onEnable() {
        active = this;
        attackSamples = 0;
        intervalSum = 0.0;
        intervalSqSum = 0.0;
        lastAttackMs = 0L;
        yawInitialized = false;
        turnSum = 0.0;
        turnSamples = 0L;
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
    }

    /** Called from the game-mode attack mixin after every attack, manual or automated. */
    public static void recordAttack() {
        NeuroAura module = active;
        if (module == null || !module.enabled()) {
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

    private void tick(ClientTickEvent event) {
        LocalPlayer player = event.client().player;
        if (player == null) {
            return;
        }
        if (!yawInitialized) {
            previousYaw = player.getYRot();
            yawInitialized = true;
            return;
        }
        double delta = Math.abs(RotationController.wrapDegrees(player.getYRot() - previousYaw));
        previousYaw = player.getYRot();
        if (delta > 0.01 && delta < 90.0) {
            turnSum += delta;
            turnSamples++;
        }
    }

    public static boolean ready() {
        NeuroAura module = active;
        if (module == null || !module.enabled()) {
            return false;
        }
        int needed = (int) Math.max(5.0, module.samples.number());
        if (module.attackSamples < needed) {
            return false;
        }
        double confidence = Math.min(100.0, 100.0 * module.attackSamples / needed);
        return confidence >= module.confidence.number();
    }

    public static boolean stressAdaptActive() {
        NeuroAura module = active;
        return module != null && module.enabled() && module.stressAdapt.bool();
    }

    /** Next attack interval sampled from the learned distribution with configured spread. */
    public static long intervalMs() {
        NeuroAura module = active;
        if (module == null || module.attackSamples == 0) {
            return 0L;
        }
        double mean = module.intervalSum / module.attackSamples;
        double variance = Math.max(0.0, module.intervalSqSum / module.attackSamples - mean * mean);
        double std = Math.sqrt(variance);
        double value = mean + ThreadLocalRandom.current().nextGaussian() * std * module.variation.number();
        return Math.max(50L, Math.round(value));
    }

    /** Learned camera turn speed expressed as a per-tick yaw cap for RotationController. */
    public static double turnSpeedCap() {
        NeuroAura module = active;
        if (module == null || module.turnSamples < 20L) {
            return 90.0;
        }
        double averageTurn = module.turnSum / module.turnSamples;
        return Math.max(8.0, Math.min(90.0, averageTurn * 4.0));
    }
}
