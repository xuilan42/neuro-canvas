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
    private final Setting swing;
    private final Setting waitCooldown;
    private final Setting rotationMode;
    private final Setting rotationPreset;
    private final Setting missChance;

    private final RotationController controller = new RotationController();
    private Entity currentTarget;
    private long targetSinceMs;
    private long nextAttackMs;
    private float silentYaw;
    private float silentPitch;
    private boolean silentRotationActive;

    public KillAura() {
        super("killaura", "KillAura", "Automatically attacks the best target in range with humanised rotation and CPS.", Category.COMBAT);
        range = add(Setting.number("Range", 3.5, 3.0, 6.0));
        cpsMin = add(Setting.number("CpsMin", 8.0, 2.0, 20.0));
        cpsMax = add(Setting.number("CpsMax", 11.0, 2.0, 20.0));
        targetMode = add(Setting.choice("Target", "Nearest", "Nearest", "LowestHealth", "Looking"));
        players = add(Setting.bool("Players", true));
        mobs = add(Setting.bool("Mobs", false));
        ignoreInvisible = add(Setting.bool("IgnoreInvisible", false));
        swing = add(Setting.bool("Swing", true));
        waitCooldown = add(Setting.bool("WaitCooldown", true));
        rotationMode = add(Setting.choice("Rotation", "Silent", "Silent", "Visible", "Off"));
        rotationPreset = add(Setting.choice("RotationPreset", "Legit", "Legit", "Balanced", "Blatant"));
        missChance = add(Setting.number("MissChance", 5.0, 0.0, 50.0));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        currentTarget = null;
        controller.clearTarget();
        nextAttackMs = 0L;
        silentRotationActive = false;
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.gameMode == null) {
            return;
        }
        if (player.isSpectator() || !player.isAlive() || minecraft.gui.screen() != null) {
            clearTargetState();
            return;
        }

        long now = System.currentTimeMillis();
        double maxRange = Math.max(range.number(), Reach.reachRange());
        if (currentTarget != null && (!TargetUtil.isAttackable(
                currentTarget, player, players.bool(), mobs.bool(), ignoreInvisible.bool())
                || TargetUtil.distanceToBox(player.getEyePosition(), currentTarget) > maxRange)) {
            clearTargetState();
        }
        if (currentTarget == null) {
            Entity found = TargetUtil.findBest(
                    minecraft, player, maxRange, players.bool(), mobs.bool(), ignoreInvisible.bool(),
                    targetMode.choice(), 0.0);
            if (found != null) {
                currentTarget = found;
                targetSinceMs = now;
                controller.clearTarget();
                silentRotationActive = false;
            }
        }
        if (currentTarget == null) {
            controller.clearTarget();
            return;
        }

        RotationController.Settings settings = buildRotation();
        controller.setSettings(settings);
        boolean silent = settings.mode() == RotationController.Mode.SILENT;
        if (silent && !silentRotationActive) {
            silentYaw = player.getYRot();
            silentPitch = player.getXRot();
            silentRotationActive = true;
        }
        float baseYaw = silent ? silentYaw : player.getYRot();
        float basePitch = silent ? silentPitch : player.getXRot();
        Vec3 eye = player.getEyePosition();
        Vec3 point = TargetUtil.aimPoint(currentTarget, 1.0F);
        controller.setTarget(TargetUtil.yawTo(eye, point), TargetUtil.pitchTo(eye, point), now);
        RotationController.Step step = controller.step(baseYaw, basePitch, now);
        if (silent) {
            silentYaw = step.yaw();
            silentPitch = step.pitch();
        } else if (step.changed() && settings.mode() == RotationController.Mode.VISIBLE) {
            player.setYRot(step.yaw());
            player.setXRot(step.pitch());
        }

        if (now < nextAttackMs) {
            return;
        }
        if (now - targetSinceMs < settings.reactionDelayMs()) {
            return;
        }
        if (waitCooldown.bool() && player.getAttackStrengthScale(0.5F) < 0.92F) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 < missChance.number()) {
            nextAttackMs = now + 80L;
            return;
        }

        float savedYaw = player.getYRot();
        float savedPitch = player.getXRot();
        if (silent) {
            player.connection.send(new ServerboundMovePlayerPacket.Rot(
                    silentYaw, silentPitch, player.onGround(), player.horizontalCollision));
            player.setYRot(silentYaw);
            player.setXRot(silentPitch);
        }
        // Criticals runs from the MultiPlayerGameMode mixin for both manual and automated attacks.
        if (swing.bool()) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        minecraft.gameMode.attack(player, currentTarget);
        if (silent) {
            player.setYRot(savedYaw);
            player.setXRot(savedPitch);
        }
        nextAttackMs = now + nextIntervalMs();
    }

    private void clearTargetState() {
        currentTarget = null;
        controller.clearTarget();
        silentRotationActive = false;
    }

    private RotationController.Settings buildRotation() {
        RotationController.Preset preset = switch (rotationPreset.choice()) {
            case "Balanced" -> RotationController.Preset.BALANCED;
            case "Blatant" -> RotationController.Preset.BLATANT;
            default -> RotationController.Preset.LEGIT;
        };
        RotationController.Settings base = RotationController.Settings.preset(preset);
        RotationController.Mode mode = switch (rotationMode.choice()) {
            case "Visible" -> RotationController.Mode.VISIBLE;
            case "Off" -> RotationController.Mode.OFF;
            default -> RotationController.Mode.SILENT;
        };
        double yawSpeed = base.maxYawSpeed();
        if (NeuroAura.ready()) {
            yawSpeed = Math.min(yawSpeed, NeuroAura.turnSpeedCap());
        }
        if (mode == base.mode() && yawSpeed == base.maxYawSpeed()) {
            return base;
        }
        return new RotationController.Settings(mode, yawSpeed, base.maxPitchSpeed(), base.smoothness(),
                base.jitterYaw(), base.jitterPitch(), base.fovLimit(), base.maxPitch(), base.reactionDelayMs(),
                base.humanOverrideMs(), base.lossOfTargetDecayTicks());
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
