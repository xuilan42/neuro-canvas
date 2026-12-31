package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/** Emits small random rotations, swings or movement nudges so the player never looks idle. */
public final class AntiAFK extends Module {
    private final Setting interval = add(Setting.number("Интервал", 500, 10000, 1500));
    private final Setting mode = add(Setting.choice("Режим", 0, "Крутить", "Махать", "Ходить"));

    private long nextActionMs;

    public AntiAFK() {
        super("AntiAFK", Category.MISC, "Периодически крутит камеру, машет рукой или двигается, чтобы не выглядеть AFK", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.currentScreen != null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        switch (mode.option()) {
            case "Махать" -> p.swingHand(Hand.MAIN_HAND);
            case "Ходить" -> {
                double yaw = Math.toRadians(p.getYaw() + random.nextDouble(-15.0, 15.0));
                double speed = 0.08 + random.nextDouble() * 0.06;
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x - Math.sin(yaw) * speed, v.y, v.z + Math.cos(yaw) * speed);
                p.velocityModified = true;
            }
            default -> {
                p.setYaw(p.getYaw() + (float) random.nextDouble(-12.0, 12.0));
                p.setPitch(Math.max(-85f, Math.min(85f, p.getPitch() + (float) random.nextDouble(-6.0, 6.0))));
            }
        }
        nextActionMs = now + Math.round(interval.value * (0.75 + random.nextDouble() * 0.5));
    }
}
