package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.RotationController;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Smoothly pulls the camera towards the closest target inside a cone. */
public final class AimAssist extends Module {
    private final Setting range;
    private final Setting fov;
    private final Setting speed;
    private final Setting smoothness;
    private final Setting jitter;
    private final Setting players;
    private final Setting mobs;
    private final Setting ignoreInvisible;
    private final Setting activation;

    private final RotationController controller = new RotationController();

    public AimAssist() {
        super("aimassist", "AimAssist", "Smoothly pulls the camera towards the closest target inside a cone.", Category.COMBAT);
        range = add(Setting.number("Range", 4.0, 3.0, 6.0));
        fov = add(Setting.number("Fov", 70.0, 10.0, 180.0));
        speed = add(Setting.number("Speed", 25.0, 5.0, 90.0));
        smoothness = add(Setting.number("Smoothness", 60.0, 0.0, 95.0));
        jitter = add(Setting.number("Jitter", 0.05, 0.0, 1.0));
        players = add(Setting.bool("Players", true));
        mobs = add(Setting.bool("Mobs", false));
        ignoreInvisible = add(Setting.bool("IgnoreInvisible", false));
        activation = add(Setting.choice("Activation", "OnAttack", "OnAttack", "Always"));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        controller.clearTarget();
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.gameMode == null) {
            return;
        }
        if (player.isSpectator() || !player.isAlive() || minecraft.gui.screen() != null) {
            controller.clearTarget();
            return;
        }
        if ("OnAttack".equals(activation.choice()) && !minecraft.options.keyAttack.isDown()) {
            controller.clearTarget();
            return;
        }
        double maxRange = Math.max(range.number(), Reach.reachRange());
        Entity target = TargetUtil.findBest(
                minecraft, player, maxRange, players.bool(), mobs.bool(), ignoreInvisible.bool(),
                "Looking", fov.number());
        if (target == null) {
            controller.clearTarget();
            return;
        }
        long now = System.currentTimeMillis();
        double maxSpeed = speed.number();
        controller.setSettings(new RotationController.Settings(
                RotationController.Mode.VISIBLE,
                maxSpeed, maxSpeed * 0.75,
                smoothness.number() / 100.0,
                jitter.number(), jitter.number() * 0.6,
                fov.number(), 89.0,
                60, 150L, 4));
        Vec3 eye = player.getEyePosition();
        Vec3 point = TargetUtil.aimPoint(target, 1.0F);
        controller.setTarget(TargetUtil.yawTo(eye, point), TargetUtil.pitchTo(eye, point), now);
        RotationController.Step step = controller.step(player.getYRot(), player.getXRot(), now);
        if (step.changed()) {
            player.setYRot(step.yaw());
            player.setXRot(step.pitch());
        }
    }
}
