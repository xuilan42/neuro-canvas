package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** Holds outgoing movement packets while active and flushes the final position on disable. */
public final class Blink extends Module {
    private static volatile Blink active;

    private final Setting timeoutSeconds;
    private final Setting cancelOnDamage;

    private long enabledAtMs;
    private float lastHealth;

    public Blink() {
        super("blink", "Blink", "Withholds movement packets while enabled and syncs the final position on disable.", Category.MOVEMENT);
        timeoutSeconds = add(Setting.number("Timeout", 4.0, 1.0, 15.0));
        cancelOnDamage = add(Setting.bool("CancelOnDamage", true));
    }

    @Override
    protected void onEnable() {
        active = this;
        enabledAtMs = System.currentTimeMillis();
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player != null) {
            player.connection.send(new ServerboundMovePlayerPacket.PosRot(
                    player.position(), player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision));
        }
    }

    private void tick(ClientTickEvent event) {
        LocalPlayer player = event.client().player;
        if (player == null) {
            setEnabled(false);
            return;
        }
        if (cancelOnDamage.bool() && lastHealth > 0.0F && player.getHealth() < lastHealth - 0.5F) {
            setEnabled(false);
            return;
        }
        lastHealth = player.getHealth();
        if (System.currentTimeMillis() - enabledAtMs >= (long) (timeoutSeconds.number() * 1000.0)) {
            setEnabled(false);
        }
    }

    public static boolean shouldBlock(Packet<?> packet) {
        Blink module = active;
        return module != null && module.enabled() && packet instanceof ServerboundMovePlayerPacket;
    }
}
