package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;

/** Forces critical hits either by a packet crit or by jumping before the attack. */
public final class Criticals extends Module {
    private static volatile Criticals active;

    private final Setting mode = add(Setting.choice("Mode", 0, "Jump", "Packet"));

    public Criticals() {
        super("Criticals", Category.COMBAT, "Forces critical hits with a packet crit or a jump before attacking", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        active = enabled ? this : (active == this ? null : active);
    }

    public static void beforeAttack(MinecraftClient mc, ClientPlayerEntity player) {
        Criticals module = active;
        if (module == null || !module.enabled || player == null) {
            return;
        }
        if (player.isTouchingWater() || player.isClimbing() || player.hasVehicle() || player.isSprinting()) {
            return;
        }
        if ("Jump".equals(module.mode.option())) {
            if (player.isOnGround()) {
                Vec3d v = player.getVelocity();
                player.setVelocity(v.x, 0.42, v.z);
                player.velocityModified = true;
            }
            return;
        }
        if (!player.isOnGround()) {
            return;
        }
        Vec3d pos = player.getPos();
        player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(pos.x, pos.y + 0.0625, pos.z, false));
        player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(pos.x, pos.y, pos.z, false));
    }
}
