package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/** Sends on-ground packets while falling so the server keeps resetting fall distance. */
public final class NoFall extends Module {
    private final Setting minFall = add(Setting.number("Min fall distance", 0.5, 10.0, 1.5));

    public NoFall() {
        super("NoFall", Category.MISC, "Sends ground-flagged packets while falling to negate fall damage", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.currentScreen != null) {
            return;
        }
        if (p.isOnGround() || p.isFallFlying() || p.isTouchingWater() || p.fallDistance < minFall.value) {
            return;
        }
        p.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true));
        p.fallDistance = 0f;
    }
}
