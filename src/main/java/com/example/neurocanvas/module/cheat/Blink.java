package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/** Holds outgoing movement packets while active and flushes the final position on disable. */
public final class Blink extends Module {
    private static volatile Blink active;

    private final Setting timeoutSeconds = add(Setting.number("Timeout", 1.0, 15.0, 4.0));
    private final Setting cancelOnDamage = add(Setting.bool("Cancel on damage", true));

    private boolean wasEnabled;
    private long enabledAtMs;
    private float lastHealth;

    public Blink() {
        super("Blink", Category.MISC, "Withholds movement packets while enabled and syncs the final position on disable", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (enabled && !wasEnabled) {
            wasEnabled = true;
            active = this;
            enabledAtMs = System.currentTimeMillis();
            lastHealth = mc.player == null ? 0f : mc.player.getHealth();
        } else if (!enabled && wasEnabled) {
            wasEnabled = false;
            if (active == this) {
                active = null;
            }
            ClientPlayerEntity p = mc.player;
            if (p != null) {
                p.networkHandler.sendPacket(new PlayerMoveC2SPacket.Full(
                        p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch(), p.isOnGround()));
            }
        }
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            enabled = false;
            return;
        }
        if (cancelOnDamage.on() && lastHealth > 0f && p.getHealth() < lastHealth - 0.5f) {
            enabled = false;
            return;
        }
        lastHealth = p.getHealth();
        if (System.currentTimeMillis() - enabledAtMs >= (long) (timeoutSeconds.value * 1000.0)) {
            enabled = false;
        }
    }

    public static boolean shouldBlock(Packet<?> packet) {
        Blink module = active;
        return module != null && module.enabled && packet instanceof PlayerMoveC2SPacket;
    }
}
