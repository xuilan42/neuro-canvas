package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;

/** Scales incoming knockback for the local player. */
public final class Velocity extends Module {
    private static volatile Velocity active;

    private final Setting horizontal;
    private final Setting vertical;
    private final Setting probability;

    public Velocity() {
        super("velocity", "Velocity", "Reduces incoming knockback for the local player.", Category.COMBAT);
        horizontal = add(Setting.number("Horizontal", 50.0, 0.0, 100.0));
        vertical = add(Setting.number("Vertical", 0.0, 0.0, 100.0));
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

    /** Called from the ClientPacketListener mixin after vanilla applied the motion packet. */
    public static void handleSetEntityMotion(ClientboundSetEntityMotionPacket packet) {
        Velocity module = active;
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
        double horizontalScale = 1.0 - module.horizontal.number() / 100.0;
        double verticalScale = 1.0 - module.vertical.number() / 100.0;
        player.setDeltaMovement(
                motion.x * horizontalScale,
                motion.y * verticalScale,
                motion.z * horizontalScale);
    }
}
