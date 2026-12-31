package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Drives delta movement along the look direction while the player is flying with an elytra. */
public final class ElytraFly extends Module {
    private final Setting mode;
    private final Setting speed;
    private final Setting vertical;

    public ElytraFly() {
        super("elytrafly", "ElytraFly", "Drives movement along the look direction while gliding with an elytra.", Category.MOVEMENT);
        mode = add(Setting.choice("Mode", "Glide", "Glide", "Boost"));
        speed = add(Setting.number("Speed", 1.5, 0.5, 4.0));
        vertical = add(Setting.number("Vertical", 0.5, 0.0, 2.0));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || !player.isFallFlying() || player.isSpectator()) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(player.getXRot(), player.getYRot());
        double horizontalSpeed = speed.number();
        Vec3 current = player.getDeltaMovement();
        double vx;
        double vy;
        double vz;
        if ("Boost".equals(mode.choice())) {
            vx = current.x + look.x * 0.05 * speed.number();
            vy = current.y + look.y * 0.05 * speed.number();
            vz = current.z + look.z * 0.05 * speed.number();
        } else {
            vx = look.x * horizontalSpeed;
            vy = look.y * horizontalSpeed * vertical.number();
            vz = look.z * horizontalSpeed;
        }
        if (player.input.keyPresses.jump()) {
            vy += 0.08;
        }
        player.setDeltaMovement(vx, vy, vz);
    }
}
