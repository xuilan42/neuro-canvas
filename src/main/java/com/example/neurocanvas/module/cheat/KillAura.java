package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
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
    private final Setting swing = add(Setting.bool("Махать", true));
    private final Setting waitCooldown = add(Setting.bool("Ждать кулдаун", true));
    private final Setting rotation = add(Setting.choice("Ротация", 0, "Тихая", "Выкл"));
    private final Setting preset = add(Setting.choice("Пресет", 0, "Легит", "Баланс", "Наглый"));
    private final Setting missChance = add(Setting.number("Шанс промаха", 0, 50, 5));

    private Entity currentTarget;
    private long targetSince;
    private long nextAttackMs;
    private float silentYaw;
    private float silentPitch;
    private boolean silentInit;

    public KillAura() {
        super("KillAura", Category.COMBAT, "Автоматически атакует лучшую цель в радиусе с человеческой ротацией и CPS", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) {
            return;
        }
        if (p.isSpectator() || !p.isAlive() || mc.currentScreen != null) {
            currentTarget = null;
            silentInit = false;
            return;
        }
        long now = System.currentTimeMillis();
        double maxRange = Math.max(range.value, Reach.reachRange());
        if (currentTarget != null && (!CheatUtil.attackable(currentTarget, p, players.on(), mobs.on(), ignoreInvisible.on())
                || CheatUtil.distanceToBox(p.getEyePos(), currentTarget) > maxRange)) {
            currentTarget = null;
            silentInit = false;
        }
        if (currentTarget == null) {
            currentTarget = CheatUtil.findBest(mc, p, maxRange, players.on(), mobs.on(), ignoreInvisible.on(), target.option(), 0.0);
            if (currentTarget != null) {
                targetSince = now;
                silentInit = false;
            }
        }
        if (currentTarget == null) {
            return;
        }

        double maxYaw;
        double smooth;
        int reaction;
        switch (preset.option()) {
            case "Баланс" -> { maxYaw = 45.0; smooth = 0.55; reaction = 80; }
            case "Наглый" -> { maxYaw = 180.0; smooth = 0.0; reaction = 0; }
            default -> { maxYaw = 25.0; smooth = 0.75; reaction = 120; }
        }
        if (NeuroAura.ready()) {
            maxYaw = Math.min(maxYaw, NeuroAura.turnSpeedCap());
        }
        Vec3d eye = p.getEyePos();
        Vec3d point = CheatUtil.aimPoint(currentTarget);
        float targetYaw = CheatUtil.yawTo(eye, point);
        float targetPitch = CheatUtil.pitchTo(eye, point);
        String rot = rotation.option();
        boolean silent = "Тихая".equals(rot);
        if (silent && !silentInit) {
            silentYaw = p.getYaw();
            silentPitch = p.getPitch();
            silentInit = true;
        }
        float baseYaw = silent ? silentYaw : p.getYaw();
        float basePitch = silent ? silentPitch : p.getPitch();
        float stepYaw = 0f;
        float stepPitch = 0f;
        if (now - targetSince >= reaction && !"Выкл".equals(rot)) {
            float dYaw = MathHelper.wrapDegrees(targetYaw - baseYaw);
            float dPitch = targetPitch - basePitch;
            float alpha = (float) (1.0 - smooth);
            stepYaw = MathHelper.clamp(dYaw * alpha, (float) -maxYaw, (float) maxYaw);
            stepPitch = MathHelper.clamp(dPitch * alpha * 0.75f, (float) -maxYaw * 0.75f, (float) maxYaw * 0.75f);
            if (Math.abs(dYaw) > 0.01f) {
                stepYaw += (float) (ThreadLocalRandom.current().nextGaussian() * 0.15);
            }
            if (Math.abs(dPitch) > 0.01f) {
                stepPitch += (float) (ThreadLocalRandom.current().nextGaussian() * 0.08);
            }
        }
        float newYaw = baseYaw + stepYaw;
        float newPitch = MathHelper.clamp(basePitch + stepPitch, -89f, 89f);
        if (silent) {
            silentYaw = newYaw;
            silentPitch = newPitch;
        }

        if (now < nextAttackMs || now - targetSince < reaction) {
            return;
        }
        if (waitCooldown.on() && p.getAttackCooldownProgress(0.5f) < 0.92f) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 < missChance.value) {
            nextAttackMs = now + 80L;
            return;
        }
        if (silent) {
            p.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(silentYaw, silentPitch, p.isOnGround()));
        }
        Criticals.beforeAttack(mc, p);
        if (swing.on()) {
            p.swingHand(Hand.MAIN_HAND);
        }
        mc.interactionManager.attackEntity(p, currentTarget);
        nextAttackMs = now + nextIntervalMs();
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
