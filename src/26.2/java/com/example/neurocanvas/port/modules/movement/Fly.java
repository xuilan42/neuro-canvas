package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/** Client-side glide flight: cancels gravity and drives velocity from movement input. */
public final class Fly extends Module {
    private final Setting speed;
    private final Setting verticalSpeed;

    private LocalPlayer appliedTo;
    private boolean previousNoGravity;

    public Fly() {
        super("fly", "Fly", "Client-side glide flight controlled by the normal movement keys.", Category.MOVEMENT);
        speed = add(Setting.number("Speed", 0.5, 0.2, 3.0));
        verticalSpeed = add(Setting.number("VerticalSpeed", 0.4, 0.05, 1.0));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        restore();
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        if (player.isSpectator() || !player.isAlive()) {
            restore();
            return;
        }
        if (appliedTo != player) {
            restore();
            appliedTo = player;
            previousNoGravity = player.isNoGravity();
        }
        player.setNoGravity(true);
        player.fallDistance = 0.0D;

        Input keys = player.input.keyPresses;
        Vec2 move = player.input.getMoveVector();
        double vx = 0.0;
        double vz = 0.0;
        double length = Math.sqrt(move.x * move.x + move.y * move.y);
        if (length > 1.0E-4) {
            double strafe = move.x / Math.max(1.0, length);
            double forward = move.y / Math.max(1.0, length);
            double yaw = Math.toRadians(player.getYRot());
            double sin = Math.sin(yaw);
            double cos = Math.cos(yaw);
            vx = (strafe * cos - forward * sin) * speed.number();
            vz = (forward * cos + strafe * sin) * speed.number();
        }
        double vy = 0.0;
        if (keys.jump()) {
            vy = verticalSpeed.number();
        } else if (keys.shift()) {
            vy = -verticalSpeed.number();
        }
        player.setDeltaMovement(vx, vy, vz);
    }

    private void restore() {
        if (appliedTo != null) {
            appliedTo.setNoGravity(previousNoGravity);
            appliedTo = null;
        }
    }
}
