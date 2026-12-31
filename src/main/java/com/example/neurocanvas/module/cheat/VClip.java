package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;

/** Performs a one-shot clip along the look direction when enabled. */
public final class VClip extends Module {
    private final Setting distance = add(Setting.number("Distance", 1.0, 5.0, 2.0));

    private boolean wasEnabled;

    public VClip() {
        super("VClip", Category.MISC, "One-shot clip along the look direction when enabled", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (enabled && !wasEnabled) {
            wasEnabled = true;
            ClientPlayerEntity p = mc.player;
            if (p != null && mc.world != null) {
                Vec3d look = Vec3d.fromPolar(p.getPitch(), p.getYaw());
                Vec3d target = p.getPos().add(look.multiply(distance.value));
                p.setPosition(target.x, target.y, target.z);
                p.setVelocity(Vec3d.ZERO);
                p.networkHandler.sendPacket(new PlayerMoveC2SPacket.Full(
                        target.x, target.y, target.z, p.getYaw(), p.getPitch(), p.isOnGround()));
            }
        } else if (!enabled && wasEnabled) {
            wasEnabled = false;
        }
    }
}
