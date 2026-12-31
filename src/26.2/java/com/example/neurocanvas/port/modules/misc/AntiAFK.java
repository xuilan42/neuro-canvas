package com.example.neurocanvas.port.modules.misc;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** Emits small random rotations, swings or movement nudges so the player never looks idle. */
public final class AntiAFK extends Module {
    private final Setting intervalMs;
    private final Setting mode;

    private long nextActionMs;

    public AntiAFK() {
        super("antiafk", "AntiAFK", "Emits small random rotations, swings or movement nudges so the player never looks idle.", Category.MISC);
        intervalMs = add(Setting.number("Interval", 1500.0, 500.0, 10000.0));
        mode = add(Setting.choice("Mode", "Rotate", "Rotate", "Swing", "Walk"));
    }

    @Override
    protected void onEnable() {
        nextActionMs = 0L;
        listen(ClientTickEvent.class, this::tick);
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.gui.screen() != null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        switch (mode.choice()) {
            case "Swing" -> player.swing(InteractionHand.MAIN_HAND);
            case "Walk" -> {
                double yaw = Math.toRadians(player.getYRot() + random.nextDouble(-15.0, 15.0));
                double speed = 0.08 + random.nextDouble() * 0.06;
                Vec3 delta = player.getDeltaMovement();
                player.setDeltaMovement(delta.x - Math.sin(yaw) * speed, delta.y, delta.z + Math.cos(yaw) * speed);
            }
            default -> {
                player.setYRot(player.getYRot() + (float) random.nextDouble(-12.0, 12.0));
                float pitch = player.getXRot() + (float) random.nextDouble(-6.0, 6.0);
                player.setXRot(Math.max(-85.0F, Math.min(85.0F, pitch)));
            }
        }
        double scale = 0.75 + random.nextDouble() * 0.5;
        nextActionMs = now + Math.round(intervalMs.number() * scale);
    }
}
