package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** Sends an on-ground position packet while falling so the server keeps resetting fall distance. */
public final class NoFall extends Module {
    private final Setting minFallDistance;

    public NoFall() {
        super("nofall", "NoFall", "Sends a ground-flagged position packet while falling to negate fall damage.", Category.MOVEMENT);
        minFallDistance = add(Setting.number("MinFallDistance", 1.5, 0.5, 10.0));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.gui.screen() != null) {
            return;
        }
        if (player.onGround() || player.isFallFlying() || player.isInWater() || player.fallDistance < minFallDistance.number()) {
            return;
        }
        player.connection.send(new ServerboundMovePlayerPacket.Pos(player.position(), true, false));
        player.fallDistance = 0.0D;
    }
}
