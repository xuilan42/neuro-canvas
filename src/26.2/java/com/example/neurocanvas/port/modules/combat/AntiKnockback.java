package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;

/** Cancels or reverses incoming knockback for the local player. */
public final class AntiKnockback extends Module {
    private static volatile AntiKnockback active;

    private final Setting mode;
    private final Setting horizontal;
    private final Setting vertical;
    private final Setting probability;

    public AntiKnockback() {
        super("antiknockback", "AntiKnockback", "Cancels or reverses incoming knockback for the local player.", Category.COMBAT);
        mode = add(Setting.choice("Mode", "Reduce", "Reduce", "Cancel", "Reverse"));
        horizontal = add(Setting.number("Horizontal", 70.0, 0.0, 100.0));
        vertical = add(Setting.number("Vertical", 100.0, 0.0, 100.0));
        probability = add(Setting.number("Probability", 80.0, 0.0, 100.0));
    }

    @Override
    protected void onEnable() {
        active = this;
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
    }

    public static void handleSetEntityMotion(ClientboundSetEntityMotionPacket packet) {
        AntiKnockback module = active;
        if (module == null || !module.enabled()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || packet.id() != player.getId()) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 >= module.probability.number()) {
            return;
        }
        Vec3 motion = packet.movement();
        double horizontalScale;
        double verticalScale;
        switch (module.mode.choice()) {
            case "Cancel" -> {
                horizontalScale = 0.0;
                verticalScale = 0.0;
            }
            case "Reverse" -> {
                horizontalScale = -1.0;
                verticalScale = -1.0;
            }
            default -> {
                horizontalScale = 1.0 - module.horizontal.number() / 100.0;
                verticalScale = 1.0 - module.vertical.number() / 100.0;
            }
        }
        player.setDeltaMovement(motion.x * horizontalScale, motion.y * verticalScale, motion.z * horizontalScale);
    }
}
