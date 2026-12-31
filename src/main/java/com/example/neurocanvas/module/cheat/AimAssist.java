package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Smoothly pulls the camera towards the closest target inside a cone. */
public final class AimAssist extends Module {
    private final Setting range = add(Setting.number("Range", 3.0, 6.0, 4.0));
    private final Setting fov = add(Setting.number("FOV", 10, 180, 70));
    private final Setting speed = add(Setting.number("Speed", 5, 90, 25));
    private final Setting smoothness = add(Setting.number("Smoothness", 0, 95, 60));
    private final Setting jitter = add(Setting.number("Jitter", 0, 1, 0.05));
    private final Setting players = add(Setting.bool("Players", true));
    private final Setting mobs = add(Setting.bool("Mobs", false));
    private final Setting ignoreInvisible = add(Setting.bool("Ignore invisible", false));
    private final Setting activation = add(Setting.choice("Activation", 0, "OnAttack", "Always"));

    private long acquiredAtMs;

    public AimAssist() {
        super("AimAssist", Category.COMBAT, "Smoothly pulls the camera towards the closest target inside a cone", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || p.isSpectator() || !p.isAlive() || mc.currentScreen != null) {
            return;
        }
        if ("OnAttack".equals(activation.option()) && !mc.options.attackKey.isPressed()) {
            return;
        }
        double maxRange = Math.max(range.value, Reach.reachRange());
        Entity target = CheatUtil.findBest(mc, p, maxRange, players.on(), mobs.on(), ignoreInvisible.on(), "Looking", fov.value);
        if (target == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (acquiredAtMs == 0L) {
            acquiredAtMs = now;
        }
        if (now - acquiredAtMs < 60L) {
            return;
        }
        Vec3d eye = p.getEyePos();
        Vec3d point = CheatUtil.aimPoint(target);
        float dYaw = MathHelper.wrapDegrees(CheatUtil.yawTo(eye, point) - p.getYaw());
        float dPitch = CheatUtil.pitchTo(eye, point) - p.getPitch();
        float alpha = (float) (1.0 - smoothness.value / 100.0);
        float maxStep = speed.f();
        float yawStep = MathHelper.clamp(dYaw * alpha, -maxStep, maxStep);
        float pitchStep = MathHelper.clamp(dPitch * alpha, -maxStep * 0.75f, maxStep * 0.75f);
        if (Math.abs(dYaw) > 0.01f) {
            yawStep += (float) (ThreadLocalRandom.current().nextGaussian() * jitter.value);
        }
        if (Math.abs(dPitch) > 0.01f) {
            pitchStep += (float) (ThreadLocalRandom.current().nextGaussian() * jitter.value * 0.6);
        }
        p.setYaw(p.getYaw() + yawStep);
        p.setPitch(MathHelper.clamp(p.getPitch() + pitchStep, -89f, 89f));
    }
}
