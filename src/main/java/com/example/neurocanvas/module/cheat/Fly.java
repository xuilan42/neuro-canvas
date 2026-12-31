package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Client-side glide flight: cancels gravity and drives velocity from movement input. */
public final class Fly extends Module {
    private final Setting speed = add(Setting.number("Speed", 0.2, 3.0, 0.5));
    private final Setting vertical = add(Setting.number("Vertical speed", 0.05, 1.0, 0.4));

    private ClientPlayerEntity appliedTo;
    private boolean previousNoGravity;
    private boolean wasEnabled;

    public Fly() {
        super("Fly", Category.MISC, "Client-side glide flight controlled by the normal movement keys", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (!enabled && wasEnabled) {
            wasEnabled = false;
            restore();
        }
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || p.isSpectator() || !p.isAlive()) {
            restore();
            return;
        }
        wasEnabled = true;
        if (appliedTo != p) {
            restore();
            appliedTo = p;
            previousNoGravity = p.hasNoGravity();
        }
        p.setNoGravity(true);
        p.fallDistance = 0f;
        double forward = p.input.movementForward;
        double strafe = p.input.movementSideways;
        double length = Math.sqrt(strafe * strafe + forward * forward);
        double vx = 0.0, vz = 0.0;
        if (length > 1.0E-4) {
            strafe /= Math.max(1.0, length);
            forward /= Math.max(1.0, length);
            double yaw = Math.toRadians(p.getYaw());
            double sin = Math.sin(yaw), cos = Math.cos(yaw);
            vx = (strafe * cos - forward * sin) * speed.value;
            vz = (forward * cos + strafe * sin) * speed.value;
        }
        double vy = 0.0;
        if (p.input.jumping) {
            vy = vertical.value;
        } else if (p.input.sneaking) {
            vy = -vertical.value;
        }
        p.setVelocity(vx, vy, vz);
        p.velocityModified = true;
    }

    private void restore() {
        if (appliedTo != null) {
            appliedTo.setNoGravity(previousNoGravity);
            appliedTo = null;
        }
    }
}
