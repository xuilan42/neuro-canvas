package com.example.neurocanvas.mixin;

import com.example.neurocanvas.module.cheat.AntiHunger;
import com.example.neurocanvas.module.cheat.Blink;
import com.example.neurocanvas.module.cheat.PacketLogger;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Outgoing packet hooks: PacketLogger, Blink hold and AntiHunger sprint stripping. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class CheatNetworkMixin {
    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true, require = 0)
    private void cheat$send(Packet<?> packet, CallbackInfo ci) {
        PacketLogger.logOutgoing(packet);
        if (Blink.shouldBlock(packet)) {
            ci.cancel();
            return;
        }
        if (AntiHunger.isActive() && packet instanceof ClientCommandC2SPacket command
                && command.getMode() == ClientCommandC2SPacket.Mode.START_SPRINTING) {
            ci.cancel();
        }
    }
}
