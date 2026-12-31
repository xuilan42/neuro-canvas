package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.RotationController;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Attacks the best target in range with humanised rotation, CPS and optional miss ticks. */
public final class KillAura extends Module {
    private final Setting range;
    private final Setting cpsMin;
    private final Setting cpsMax;
    private final Setting targetMode;
    private final Setting players;
    private final Setting mobs;
    private final Setting ignoreInvisible;
    private final Setting onlyVisible;
    private final Setting swing;
    private final Setting waitCooldown;
    private final Setting rotationMode;
    private final Setting rotSpeed;
    private final Setting rotSpeedSpread;
    private final Setting smoothness;
    private final Setting jitter;
    private final Setting reaction;
    private final Setting fov;
    private final Setting aimPoint;
    private final Setting predict;
    private final Setting predictTicks;
    private final Setting switchCooldown;
    private final Setting keepTarget;
    private final Setting missChance;

    private final RotationController controller = new RotationController();
    private Entity currentTarget;
    private long targetSinceMs;
    private long lastSwitchMs;
    private long nextAttackMs;
    private float silentYaw;
    private float silentPitch;
    private boolean silentRotationActive;
    private boolean engaged;

    public KillAura() {
        super("killaura", "KillAura", "Automatically attacks the best target in range with humanised rotation and CPS.", Category.COMBAT);
        range = add(Setting.number("Range", 3.5, 3.0, 6.0));
        cpsMin = add(Setting.number("CpsMin", 8.0, 2.0, 20.0));
        cpsMax = add(Setting.number("CpsMax", 11.0, 2.0, 20.0));
        targetMode = add(Setting.choice("Target", "Nearest", "Nearest", "LowestHealth", "Looking"));
        players = add(Setting.bool("Players", true));
        mobs = add(Setting.bool("Mobs", false));
        ignoreInvisible = add(Setting.bool("IgnoreInvisible", false));
        onlyVisible = add(Setting.bool("OnlyVisible", false));
        swing = add(Setting.bool("Swing", true));
        waitCooldown = add(Setting.bool("WaitCooldown", true));
        rotationMode = add(Setting.choice("Rotation", "Silent", "Silent", "Off"));
        rotSpeed = add(Setting.number("RotSpeed", 25.0, 5.0, 90.0));
        rotSpeedSpread = add(Setting.number("RotSpeedSpread", 25.0, 0.0, 100.0));
        smoothness = add(Setting.number("Smoothness", 75.0, 0.0, 95.0));
        jitter = add(Setting.number("Jitter", 0.15, 0.0, 1.0));
        reaction = add(Setting.number("Reaction", 120.0, 0.0, 500.0));
        fov = add(Setting.number("Fov", 70.0, 0.0, 180.0));
        aimPoint = add(Setting.choice("AimPoint", "Center", "Center", "Eyes", "Feet"));
        predict = add(Setting.bool("Predict", false));
        predictTicks = add(Setting.number("PredictTicks", 2.0, 0.0, 10.0));
        switchCooldown = add(Setting.number("SwitchCooldown", 250.0, 0.0, 1000.0));
        keepTarget = add(Setting.bool("KeepTarget", true));
        missChance = add(Setting.number("MissChance", 5.0, 0.0, 50.0));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        clearTarget();
        controller.clearTarget();
        nextAttackMs = 0L;
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.gameMode == null) {
            return;
        }
        if (player.isSpectator() || !player.isAlive() || minecraft.gui.screen() != null) {
            clearTarget();
            controller.clearTarget();
            return;
        }

        long now = System.currentTimeMillis();
        double maxRange = Math.max(range.number(), Reach.reachRange());
        Vec3 eye = player.getEyePosition();
        if (currentTarget != null && (!TargetUtil.isAttackable(
                currentTarget, player, players.bool(), mobs.bool(), ignoreInvisible.bool())
                || TargetUtil.distanceToBox(eye, currentTarget) > maxRange)) {
            currentTarget = null;
            controller.clearTarget();
            silentRotationActive = false;
            engaged = false;
        }

        Entity best = TargetUtil.findBest(
                minecraft, player, maxRange, players.bool(), mobs.bool(), ignoreInvisible.bool(),
                targetMode.choice(), 0.0);
        if (best != null && onlyVisible.bool() && !player.hasLineOfSight(best)) {
            best = null;
        }
        if (currentTarget == null) {
            if (best != null && now - lastSwitchMs >= (long) switchCooldown.number()) {
                currentTarget = best;
                targetSinceMs = now;
                lastSwitchMs = now;
                controller.clearTarget();
                silentRotationActive = false;
                engaged = false;
            }
        } else if (!keepTarget.bool() && best != null && best != currentTarget
                && now - lastSwitchMs >= (long) switchCooldown.number()) {
            currentTarget = best;
            targetSinceMs = now;
            lastSwitchMs = now;
            controller.clearTarget();
            silentRotationActive = false;
            engaged = false;
        }
        if (currentTarget == null) {
            controller.clearTarget();
            return;
        }

        RotationController.Settings settings = buildRotation();
        controller.setSettings(settings);
        boolean silent = settings.mode() == RotationController.Mode.SILENT;
        Vec3 point = aimPoint(currentTarget);
        float targetYaw = TargetUtil.yawTo(eye, point);
        float targetPitch = TargetUtil.pitchTo(eye, point);
        double angle = RotationController.angularDistance(player.getYRot(), player.getXRot(), targetYaw, targetPitch);
        if (fov.number() > 0.0 && !engaged && angle > fov.number()) {
            return;
        }
        if (silent && !silentRotationActive) {
            silentYaw = player.getYRot();
            silentPitch = player.getXRot();
            silentRotationActive = true;
        }
        float baseYaw = silent ? silentYaw : player.getYRot();
        float basePitch = silent ? silentPitch : player.getXRot();
        controller.setTarget(targetYaw, targetPitch, now);
        RotationController.Step step = controller.step(baseYaw, basePitch, now);
        if (now - targetSinceMs >= (long) reaction.number()) {
            engaged = true;
        }
        boolean sentRotation = false;
        if (silent) {
            boolean moved = Math.abs(step.yaw() - silentYaw) > 0.001F || Math.abs(step.pitch() - silentPitch) > 0.001F;
            silentYaw = step.yaw();
            silentPitch = step.pitch();
            if (moved) {
                player.connection.send(new ServerboundMovePlayerPacket.Rot(
                        silentYaw, silentPitch, player.onGround(), player.horizontalCollision));
                sentRotation = true;
            }
        }

        if (now < nextAttackMs) {
            return;
        }
        if (now - targetSinceMs < (long) reaction.number()) {
            return;
        }
        if (waitCooldown.bool() && player.getAttackStrengthScale(0.5F) < 0.92F) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 < missChance.number()) {
            nextAttackMs = now + 80L;
            return;
        }

        if (silent && !sentRotation) {
            player.connection.send(new ServerboundMovePlayerPacket.Rot(
                    silentYaw, silentPitch, player.onGround(), player.horizontalCollision));
        }
        // Criticals runs from the MultiPlayerGameMode mixin for both manual and automated attacks.
        if (swing.bool()) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        minecraft.gameMode.attack(player, currentTarget);
        nextAttackMs = now + nextIntervalMs();
    }

    private Vec3 aimPoint(Entity target) {
        Vec3 point = switch (aimPoint.choice()) {
            case "Eyes" -> target.getPosition(1.0F).add(0.0, target.getEyeHeight(), 0.0);
            case "Feet" -> target.getPosition(1.0F);
            default -> TargetUtil.aimPoint(target, 1.0F);
        };
        if (predict.bool() && predictTicks.number() > 0.0) {
            point = point.add(target.getDeltaMovement().scale(predictTicks.number()));
        }
        return point;
    }

    private void clearTarget() {
        currentTarget = null;
        silentRotationActive = false;
        engaged = false;
    }

    private RotationController.Settings buildRotation() {
        RotationController.Mode mode = "Off".equals(rotationMode.choice())
                ? RotationController.Mode.OFF
                : RotationController.Mode.SILENT;
        double maxYaw = rotSpeed.number();
        double spread = rotSpeedSpread.number() / 100.0;
        maxYaw *= 1.0 + (ThreadLocalRandom.current().nextDouble() * 2.0 - 1.0) * spread;
        maxYaw = Math.max(1.0, maxYaw);
        if (NeuroAura.ready()) {
            maxYaw = Math.min(maxYaw, NeuroAura.turnSpeedCap());
        }
        return new RotationController.Settings(
                mode,
                maxYaw, maxYaw * 0.75,
                smoothness.number() / 100.0,
                jitter.number(), jitter.number() * 0.6,
                fov.number(), 89.0,
                (int) reaction.number(), 0L, 4);
    }

    private long nextIntervalMs() {
        if (NeuroAura.ready()) {
            return NeuroAura.intervalMs();
        }
        double minimum = Math.min(cpsMin.number(), cpsMax.number());
        double maximum = Math.max(cpsMin.number(), cpsMax.number());
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double cps = minimum + random.nextDouble() * (maximum - minimum);
        cps += random.nextGaussian() * 0.8;
        cps = Math.max(minimum, Math.min(maximum, cps));
        return Math.max(50L, Math.round(1000.0 / cps));
    }
}
