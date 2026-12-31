package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Speeds up the vehicle the player is driving, with optional vertical boat-fly control. */
public final class EntitySpeed extends Module {
    private final Setting multiplier;
    private final Setting verticalSpeed;
    private final Setting jumpControl;

    public EntitySpeed() {
        super("entityspeed", "EntitySpeed", "Speeds up the vehicle the player is driving; jump control adds BoatFly vertical movement.", Category.MOVEMENT);
        multiplier = add(Setting.number("Multiplier", 1.5, 1.0, 3.0));
        verticalSpeed = add(Setting.number("VerticalSpeed", 0.3, 0.0, 1.0));
        jumpControl = add(Setting.bool("JumpControl", false));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        Entity vehicle = player.getVehicle();
        if (vehicle == null || vehicle.getControllingPassenger() != player) {
            return;
        }
        Vec3 motion = vehicle.getDeltaMovement();
        double vertical = motion.y;
        if (jumpControl.bool() && verticalSpeed.number() > 0.0) {
            if (player.input.keyPresses.jump()) {
                vertical = verticalSpeed.number();
            } else if (player.input.keyPresses.shift()) {
                vertical = -verticalSpeed.number();
            }
        }
        vehicle.setDeltaMovement(motion.x * multiplier.number(), vertical, motion.z * multiplier.number());
    }
}
