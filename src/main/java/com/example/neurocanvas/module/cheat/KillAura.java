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
    private final Setting range = add(Setting.number("Range", 3.0, 6.0, 3.5));
    private final Setting cpsMin = add(Setting.number("CPS min", 2, 20, 8));
    private final Setting cpsMax = add(Setting.number("CPS max", 2, 20, 11));
    private final Setting target = add(Setting.choice("Target", 0, "Nearest", "LowestHealth", "Looking"));
    private final Setting players = add(Setting.bool("Players", true));
    private final Setting mobs = add(Setting.bool("Mobs", false));
    private final Setting ignoreInvisible = add(Setting.bool("Ignore invisible", false));
    private final Setting swing = add(Setting.bool("Swing", true));
    private final Setting waitCooldown = add(Setting.bool("Wait cooldown", true));
    private final Setting rotation = add(Setting.choice("Rotation", 0, "Silent", "Visible", "Off"));
    private final Setting preset = add(Setting.choice("Preset", 0, "Legit", "Balanced", "Blatant"));
    private final Setting missChance = add(Setting.number("Miss chance", 0, 50, 5));

    private Entity currentTarget;
    private long targetSince;
    private long nextAttackMs;
    private float silentYaw;
    private float silentPitch;
    private boolean silentInit;

    public KillAura() {
        super("KillAura", Category.COMBAT, "Automatically attacks the best target in range with humanised rotation and CPS", false);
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
            case "Balanced" -> { maxYaw = 45.0; smooth = 0.55; reaction = 80; }
            case "Blatant" -> { maxYaw = 180.0; smooth = 0.0; reaction = 0; }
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
        boolean silent = "Silent".equals(rot);
        if (silent && !silentInit) {
            silentYaw = p.getYaw();
            silentPitch = p.getPitch();
            silentInit = true;
        }
        float baseYaw = silent ? silentYaw : p.getYaw();
        float basePitch = silent ? silentPitch : p.getPitch();
        float stepYaw = 0f;
        float stepPitch = 0f;
        if (now - targetSince >= reaction && !"Off".equals(rot)) {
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
        } else if ("Visible".equals(rot)) {
            p.setYaw(newYaw);
            p.setPitch(newPitch);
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
        float savedYaw = p.getYaw();
        float savedPitch = p.getPitch();
        if (silent) {
            p.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(silentYaw, silentPitch, p.isOnGround()));
            p.setYaw(silentYaw);
            p.setPitch(silentPitch);
        }
        Criticals.beforeAttack(mc, p);
        if (swing.on()) {
            p.swingHand(Hand.MAIN_HAND);
        }
        mc.interactionManager.attackEntity(p, currentTarget);
        if (silent) {
            p.setYaw(savedYaw);
            p.setPitch(savedPitch);
        }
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
