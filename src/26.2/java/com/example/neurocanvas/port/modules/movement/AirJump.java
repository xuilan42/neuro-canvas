package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Allows one extra jump while airborne after a fresh press of the jump key. */
public final class AirJump extends Module {
    private final Setting power;

    private boolean jumpWasDown;

    public AirJump() {
        super("airjump", "AirJump", "Allows one extra jump while airborne on a fresh jump key press.", Category.MOVEMENT);
        power = add(Setting.number("Power", 0.42, 0.1, 1.0));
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
        boolean jumpDown = player.input.keyPresses.jump();
        if (jumpDown && !jumpWasDown && !player.onGround() && !player.isInWater() && !player.isFallFlying()
                && !player.isPassenger()) {
            player.setDeltaMovement(player.getDeltaMovement().x, power.number(), player.getDeltaMovement().z);
        }
        jumpWasDown = jumpDown;
    }
}
