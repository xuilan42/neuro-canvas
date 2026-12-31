package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Attacks the best target in range with humanised rotation, CPS and optional miss ticks. */
public final class KillAura extends Module {
    private final Setting range = add(Setting.number("Радиус", 3.0, 6.0, 3.5));
    private final Setting cpsMin = add(Setting.number("Мин. CPS", 2, 20, 8));
    private final Setting cpsMax = add(Setting.number("Макс. CPS", 2, 20, 11));
    private final Setting target = add(Setting.choice("Цель", 0, "Ближайшая", "Меньше HP", "По взгляду"));
    private final Setting players = add(Setting.bool("Игроки", true));
    private final Setting mobs = add(Setting.bool("Мобы", false));
    private final Setting ignoreInvisible = add(Setting.bool("Игнорировать невидимых", false));
    private final Setting onlyVisible = add(Setting.bool("Только видимые", false));
    private final Setting swing = add(Setting.bool("Взмах", true));
    private final Setting waitCooldown = add(Setting.bool("Ждать кулдаун", true));
    private final Setting rotation = add(Setting.choice("Ротация", 0, "Только модель", "Выкл"));
    private final Setting rotSpeed = add(Setting.number("Скорость поворота", 5, 90, 25));
    private final Setting rotSpeedSpread = add(Setting.number("Разброс скорости", 0, 100, 25));
    private final Setting smoothness = add(Setting.number("Плавность", 0, 95, 75));
    private final Setting jitter = add(Setting.number("Дрожание", 0, 1, 0.15));
    private final Setting reaction = add(Setting.number("Задержка реакции", 0, 500, 120));
    private final Setting fov = add(Setting.number("Угол обзора", 0, 180, 70));
    private final Setting aimPoint = add(Setting.choice("Точка прицела", 0, "Центр", "Глаза", "Ноги"));
    private final Setting predict = add(Setting.bool("Упреждение", false));
    private final Setting predictTicks = add(Setting.number("Тиков упреждения", 0, 10, 2));
    private final Setting switchCooldown = add(Setting.number("Кулдаун смены цели", 0, 1000, 250));
    private final Setting keepTarget = add(Setting.bool("Держать цель", true));
    private final Setting missChance = add(Setting.number("Шанс промаха", 0, 50, 5));

    private Entity currentTarget;
    private long targetSince;
    private long lastSwitchMs;
    private long nextAttackMs;
    private float silentYaw;
    private float silentPitch;
    private float previousSilentYaw;
    private float previousSilentPitch;
    private ClientPlayerEntity rotationPlayer;
    private boolean silentInit;
    private boolean engaged;

    public KillAura() {
        super("KillAura", Category.COMBAT, "Автоматически атакует лучшую цель в радиусе с человеческой ротацией и CPS", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (!enabled || mc.player != rotationPlayer || mc.world == null) {
            clearTarget();
            rotationPlayer = mc.player;
        }
        if (!enabled) {
            nextAttackMs = 0;
            lastSwitchMs = 0;
        }
    }

    /** Local model pose only; never writes the player's camera or position. */
    public boolean hasRenderRotation(ClientPlayerEntity player) {
        return enabled && silentInit && engaged && currentTarget != null && rotationPlayer == player
                && player.isAlive() && !player.hasVehicle() && rotation.index() == 0;
    }

    public float renderYaw(float tickDelta) {
        return MathHelper.lerpAngleDegrees(tickDelta, previousSilentYaw, silentYaw);
    }

    public float renderPitch(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousSilentPitch, silentPitch);
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) {
            return;
        }
        if (p.isSpectator() || !p.isAlive() || mc.currentScreen != null) {
            clearTarget();
            return;
        }
        long now = System.currentTimeMillis();
        double maxRange = Math.max(range.value, Reach.reachRange());
        Vec3d eye = p.getEyePos();
        if (currentTarget != null && (!CheatUtil.attackable(currentTarget, p, players.on(), mobs.on(), ignoreInvisible.on())
                || CheatUtil.distanceToBox(eye, currentTarget) > maxRange)) {
            clearTarget();
        }
        Entity best = CheatUtil.findBest(mc, p, maxRange, players.on(), mobs.on(), ignoreInvisible.on(), target.option(), 0.0);
        if (best != null && onlyVisible.on()) {
            Vec3d point = predictedPoint(best);
            if (!CheatUtil.visible(mc, p, best, eye, point)) {
                best = null;
            }
        }
        if (currentTarget == null) {
            if (best != null && now - lastSwitchMs >= (long) switchCooldown.value) {
                currentTarget = best;
                targetSince = now;
                lastSwitchMs = now;
                silentInit = false;
                engaged = false;
            }
        } else if (!keepTarget.on() && best != null && best != currentTarget
                && now - lastSwitchMs >= (long) switchCooldown.value) {
            currentTarget = best;
            targetSince = now;
            lastSwitchMs = now;
            silentInit = false;
            engaged = false;
        }
        if (currentTarget == null) {
            return;
        }

        Vec3d point = predictedPoint(currentTarget);
        float targetYaw = CheatUtil.yawTo(eye, point);
        float targetPitch = CheatUtil.pitchTo(eye, point);
        String rot = rotation.option();
        boolean silent = rotation.index() == 0;
        double angle = CheatUtil.angle(p.getYaw(), p.getPitch(), targetYaw, targetPitch);
        if (fov.value > 0.0 && !engaged && angle > fov.value) {
            return;
        }
        if (silent && !silentInit) {
            silentYaw = p.getYaw();
            silentPitch = p.getPitch();
            previousSilentYaw = silentYaw;
            previousSilentPitch = silentPitch;
            silentInit = true;
        }
        float baseYaw = silent ? silentYaw : p.getYaw();
        float basePitch = silent ? silentPitch : p.getPitch();
        float stepYaw = 0f;
        float stepPitch = 0f;
        if (now - targetSince >= (long) reaction.value && !"Выкл".equals(rot)) {
            engaged = true;
            float dYaw = MathHelper.wrapDegrees(targetYaw - baseYaw);
            float dPitch = targetPitch - basePitch;
            float alpha = (float) (1.0 - smoothness.value / 100.0);
            double spread = rotSpeedSpread.value / 100.0;
            double factor = 1.0 + (ThreadLocalRandom.current().nextDouble() * 2.0 - 1.0) * spread;
            float maxStep = (float) Math.max(1.0, rotSpeed.f() * factor);
            stepYaw = MathHelper.clamp(dYaw * alpha, -maxStep, maxStep);
            stepPitch = MathHelper.clamp(dPitch * alpha * 0.75f, -maxStep * 0.75f, maxStep * 0.75f);
            if (Math.abs(dYaw) > 0.01f) {
                stepYaw += (float) (ThreadLocalRandom.current().nextGaussian() * jitter.value);
            }
            if (Math.abs(dPitch) > 0.01f) {
                stepPitch += (float) (ThreadLocalRandom.current().nextGaussian() * jitter.value * 0.6);
            }
        }
        if (silent) {
            previousSilentYaw = silentYaw;
            previousSilentPitch = silentPitch;
            float nextYaw = baseYaw + stepYaw;
            float nextPitch = MathHelper.clamp(basePitch + stepPitch, -89f, 89f);
            silentYaw = nextYaw;
            silentPitch = nextPitch;
        }

        if (now < nextAttackMs || now - targetSince < (long) reaction.value) {
            return;
        }
        if (waitCooldown.on() && p.getAttackCooldownProgress(0.5f) < 0.92f) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 < missChance.value) {
            nextAttackMs = now + 80L;
            return;
        }
        mc.interactionManager.attackEntity(p, currentTarget);
        // Let the current visual swing finish instead of restarting it halfway through.
        if (swing.on() && !p.handSwinging) {
            p.swingHand(Hand.MAIN_HAND);
        }
        nextAttackMs = now + nextIntervalMs();
    }

    private Vec3d predictedPoint(Entity target) {
        Vec3d point = CheatUtil.aimPoint(target, aimPoint.option());
        if (predict.on() && predictTicks.value > 0.0) {
            point = point.add(target.getVelocity().multiply(predictTicks.value));
        }
        return point;
    }

    private void clearTarget() {
        currentTarget = null;
        silentInit = false;
        engaged = false;
    }

    private long nextIntervalMs() {
        if (NeuroAura.ready()) {
            return NeuroAura.intervalMs();
        }
        double minimum = Math.min(cpsMin.value, cpsMax.value);
        double maximum = Math.max(cpsMin.value, cpsMax.value);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double cps = minimum + random.nextDouble() * (maximum - minimum);
        cps += random.nextGaussian() * 0.8;
        cps = Math.max(minimum, Math.min(maximum, cps));
        return Math.max(50L, Math.round(1000.0 / cps));
    }
}
