package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;

/** Forces critical hits either by a packet crit or by jumping before the attack. */
public final class Criticals extends Module {
    private static volatile Criticals active;

    private final Setting mode;

    public Criticals() {
        super("criticals", "Criticals", "Forces critical hits via packet crit or a jump before attacking.", Category.COMBAT);
        mode = add(Setting.choice("Mode", "Jump", "Jump", "Packet"));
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

    /** Called by KillAura/AutoClicker and the game-mode mixin right before an attack is sent. */
    public static void beforeAttack(LocalPlayer player) {
        Criticals module = active;
        if (module == null || !module.enabled() || player == null) {
            return;
        }
        if (player.isInWater() || player.onClimbable() || player.isPassenger() || player.isSprinting()) {
            return;
        }
        if ("Jump".equals(module.mode.choice())) {
            if (player.onGround()) {
                player.jumpFromGround();
            }
            return;
        }
        if (!player.onGround()) {
            return;
        }
        Vec3 position = player.position();
        player.connection.send(new ServerboundMovePlayerPacket.Pos(position.x, position.y + 0.0625, position.z, false, false));
        player.connection.send(new ServerboundMovePlayerPacket.Pos(position.x, position.y, position.z, false, false));
    }
}
