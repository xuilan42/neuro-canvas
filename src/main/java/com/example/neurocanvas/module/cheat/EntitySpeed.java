package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** Speeds up the vehicle the player is driving, with optional vertical boat-fly control. */
public final class EntitySpeed extends Module {
    private final Setting multiplier = add(Setting.number("Multiplier", 1.0, 3.0, 1.5));
    private final Setting verticalSpeed = add(Setting.number("Vertical speed", 0.0, 1.0, 0.3));
    private final Setting jumpControl = add(Setting.bool("Jump control", false));

    public EntitySpeed() {
        super("EntitySpeed", Category.MISC, "Speeds up the vehicle you drive; Jump control adds BoatFly vertical movement", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            return;
        }
        Entity vehicle = p.getVehicle();
        if (vehicle == null || vehicle.getControllingPassenger() != p) {
            return;
        }
        Vec3d v = vehicle.getVelocity();
        double y = v.y;
        if (jumpControl.on() && verticalSpeed.value > 0.0) {
            if (p.input.jumping) {
                y = verticalSpeed.value;
            } else if (p.input.sneaking) {
                y = -verticalSpeed.value;
            }
        }
        vehicle.setVelocity(v.x * multiplier.value, y, v.z * multiplier.value);
        vehicle.velocityModified = true;
    }
}
