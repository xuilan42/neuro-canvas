package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Climbs walls while pushing forward against a block. */
public final class Spider extends Module {
    private final Setting climbSpeed;

    public Spider() {
        super("spider", "Spider", "Climbs walls while pushing forward against a block.", Category.MOVEMENT);
        climbSpeed = add(Setting.number("ClimbSpeed", 0.25, 0.1, 0.5));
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
        if (player.isSpectator() || !player.isAlive() || !player.horizontalCollision
                || !player.input.keyPresses.forward()) {
            return;
        }
        player.setDeltaMovement(player.getDeltaMovement().x, climbSpeed.number(), player.getDeltaMovement().z);
        player.fallDistance = 0.0D;
    }
}
