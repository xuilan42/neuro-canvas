package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Drives delta movement along the look direction while gliding with an elytra. */
public final class ElytraFly extends Module {
    private final Setting mode = add(Setting.choice("Режим", 0, "Планирование", "Ускорение"));
    private final Setting speed = add(Setting.number("Скорость", 0.5, 4.0, 1.5));
    private final Setting vertical = add(Setting.number("Вертикально", 0.0, 2.0, 0.5));

    public ElytraFly() {
        super("ElytraFly", Category.MOVEMENT, "Разгоняет в направлении взгляда при полёте на элитре", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || !p.isFallFlying() || p.isSpectator()) {
            return;
        }
        Vec3d look = Vec3d.fromPolar(p.getPitch(), p.getYaw());
        double vx, vy, vz;
        if ("Ускорение".equals(mode.option())) {
            Vec3d cur = p.getVelocity();
            vx = cur.x + look.x * 0.05 * speed.value;
            vy = cur.y + look.y * 0.05 * speed.value;
            vz = cur.z + look.z * 0.05 * speed.value;
        } else {
            vx = look.x * speed.value;
            vy = look.y * speed.value * vertical.value;
            vz = look.z * speed.value;
        }
        if (p.input.jumping) {
            vy += 0.08;
        }
        p.setVelocity(vx, vy, vz);
        p.velocityModified = true;
    }
}
