package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Detaches the render camera from the player and moves it with WASD, jump and sneak. */
public final class FreeCam extends Module {
    private static volatile FreeCam active;

    private final Setting speed;
    private Vec3 freePosition;

    public FreeCam() {
        super("freecam", "FreeCam", "Detaches the render camera from the player and moves it with WASD.", Category.VISUALS);
        speed = add(Setting.number("Speed", 0.8, 0.2, 3.0));
    }

    @Override
    protected void onEnable() {
        active = this;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.gameRenderer != null) {
            freePosition = minecraft.gameRenderer.mainCamera().position();
        } else {
            freePosition = null;
        }
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
        freePosition = null;
    }

    public static boolean isActive() {
        FreeCam module = active;
        return module != null && module.enabled();
    }

    public static Vec3 cameraPosition() {
        FreeCam module = active;
        return module == null || !module.enabled() ? null : module.freePosition;
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || freePosition == null || minecraft.gui.screen() != null) {
            return;
        }
        double forward = (minecraft.options.keyUp.isDown() ? 1.0 : 0.0) - (minecraft.options.keyDown.isDown() ? 1.0 : 0.0);
        double strafe = (minecraft.options.keyLeft.isDown() ? 1.0 : 0.0) - (minecraft.options.keyRight.isDown() ? 1.0 : 0.0);
        double vertical = (minecraft.options.keyJump.isDown() ? 1.0 : 0.0) - (minecraft.options.keyShift.isDown() ? 1.0 : 0.0);
        Vec3 look = Vec3.directionFromRotation(player.getXRot(), player.getYRot());
        double yaw = Math.toRadians(player.getYRot());
        Vec3 left = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
        Vec3 delta = look.scale(forward).add(left.scale(strafe)).add(0.0, vertical, 0.0);
        if (delta.lengthSqr() > 1.0E-6) {
            freePosition = freePosition.add(delta.normalize().scale(speed.number()));
        }
    }
}
