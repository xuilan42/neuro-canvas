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
    private final Setting range = add(Setting.number("Радиус", 3.0, 6.0, 4.0));
    private final Setting fov = add(Setting.number("Угол обзора", 10, 180, 70));
    private final Setting speed = add(Setting.number("Скорость", 5, 90, 25));
    private final Setting smoothness = add(Setting.number("Плавность", 0, 95, 60));
    private final Setting jitter = add(Setting.number("Дрожание", 0, 1, 0.05));
    private final Setting players = add(Setting.bool("Игроки", true));
    private final Setting mobs = add(Setting.bool("Мобы", false));
    private final Setting ignoreInvisible = add(Setting.bool("Игнорировать невидимых", false));
    private final Setting activation = add(Setting.choice("Активация", 0, "При атаке", "Всегда"));

    private final Setting turnCamera = add(Setting.bool("Поворачивать камеру", false));
    private long acquiredAtMs;
    private ClientPlayerEntity posePlayer;
    private boolean posing;
    private float poseYaw, posePitch, prevPoseYaw, prevPosePitch;

    public boolean hasRenderRotation(ClientPlayerEntity player) {
        return enabled && !turnCamera.on() && posing && posePlayer == player;
    }

    public float renderYaw(float delta) {
        return MathHelper.lerpAngleDegrees(delta, prevPoseYaw, poseYaw);
    }

    public float renderPitch(float delta) {
        return MathHelper.lerp(delta, prevPosePitch, posePitch);
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (!enabled || mc.player != posePlayer || mc.currentScreen != null) {
            posing = false;
            acquiredAtMs = 0;
            posePlayer = mc.player;
        }
    }

    public AimAssist() {
        super("AimAssist", Category.COMBAT, "Плавно доводит прицел к ближайшей цели в конусе", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || p.isSpectator() || !p.isAlive() || mc.currentScreen != null) {
            posing = false;
            acquiredAtMs = 0;
            return;
        }
        if ("При атаке".equals(activation.option()) && !mc.options.attackKey.isPressed()) {
            posing = false;
            acquiredAtMs = 0;
            return;
        }
        double maxRange = Math.max(range.value, Reach.reachRange());
        Entity target = CheatUtil.findBest(mc, p, maxRange, players.on(), mobs.on(), ignoreInvisible.on(), "По взгляду", fov.value);
        if (target == null) {
            posing = false;
            acquiredAtMs = 0;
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
        boolean camera = turnCamera.on();
        if (!posing || camera) {
            poseYaw = p.getYaw();
            posePitch = p.getPitch();
        }
        float dYaw = MathHelper.wrapDegrees(CheatUtil.yawTo(eye, point) - poseYaw);
        float dPitch = CheatUtil.pitchTo(eye, point) - posePitch;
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
        prevPoseYaw = poseYaw;
        prevPosePitch = posePitch;
        poseYaw += yawStep;
        posePitch = MathHelper.clamp(posePitch + pitchStep, -89f, 89f);
        posing = !camera;
        if (camera) {
            p.setYaw(poseYaw);
            p.setPitch(posePitch);
        }
    }
}
