package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;

/** Performs a one-shot vertical/forward clip when enabled, then switches itself off. */
public final class VClip extends Module {
    private final Setting distance;

    public VClip() {
        super("vclip", "VClip", "One-shot clip along the look direction when enabled, then disables itself.", Category.MOVEMENT);
        distance = add(Setting.number("Distance", 2.0, 1.0, 5.0));
    }

    @Override
    protected void onEnable() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            setEnabled(false);
            return;
        }
        Vec3 look = Vec3.directionFromRotation(player.getXRot(), player.getYRot());
        Vec3 target = player.position().add(look.scale(distance.number()));
        player.setPos(target);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.send(new ServerboundMovePlayerPacket.PosRot(
                target, player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision));
        setEnabled(false);
    }
}
