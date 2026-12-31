package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Allows one extra jump while airborne on a fresh jump key press. */
public final class AirJump extends Module {
    private final Setting power = add(Setting.number("Сила", 0.1, 1.0, 0.42));

    private boolean jumpWasDown;

    public AirJump() {
        super("AirJump", Category.MOVEMENT, "Allows one extra jump while airborne on a fresh jump key press", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            return;
        }
        boolean down = p.input.jumping;
        if (down && !jumpWasDown && !p.isOnGround() && !p.isTouchingWater() && !p.isFallFlying() && !p.hasVehicle()) {
            Vec3d v = p.getVelocity();
            p.setVelocity(v.x, power.value, v.z);
            p.velocityModified = true;
        }
        jumpWasDown = down;
    }
}
