package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;

/** Strips the sprint flag from outgoing player-input packets so the server does not add sprint exhaustion. */
public final class AntiHunger extends Module {
    private static volatile AntiHunger active;

    public AntiHunger() {
        super("antihunger", "AntiHunger", "Hides the sprint input flag from the server to reduce food exhaustion.", Category.COMBAT);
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

    public static boolean isActive() {
        AntiHunger module = active;
        return module != null && module.enabled();
    }

    /** Rebuilds the packet with sprint=false; returns the original when it is already clean. */
    public static ServerboundPlayerInputPacket stripSprint(ServerboundPlayerInputPacket packet) {
        Input input = packet.input();
        if (!input.sprint()) {
            return packet;
        }
        return new ServerboundPlayerInputPacket(new Input(
                input.forward(), input.backward(), input.left(), input.right(),
                input.jump(), input.shift(), false));
    }
}
