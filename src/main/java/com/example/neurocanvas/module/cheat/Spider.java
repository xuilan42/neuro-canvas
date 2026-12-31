package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Climbs walls while pushing forward against a block. */
public final class Spider extends Module {
    private final Setting climbSpeed = add(Setting.number("Скорость лазания", 0.1, 0.5, 0.25));

    public Spider() {
        super("Spider", Category.MOVEMENT, "Лазает по стенам при движении вперёд в блок", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || p.isSpectator() || !p.isAlive()) {
            return;
        }
        if (!p.horizontalCollision || !p.input.pressingForward) {
            return;
        }
        Vec3d v = p.getVelocity();
        p.setVelocity(v.x, climbSpeed.value, v.z);
        p.velocityModified = true;
        p.fallDistance = 0f;
    }
}
