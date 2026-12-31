package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.combat.AntiHunger;
import com.example.neurocanvas.port.modules.misc.PacketLogger;
import com.example.neurocanvas.port.modules.movement.Blink;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Packet hooks for Blink (hold movement), AntiHunger (strip sprint input) and PacketLogger. */
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonPacketListenerImplMixin {
    @Inject(method = "send", at = @At("HEAD"), cancellable = true)
    private void neurocanvas$send(Packet<?> packet, CallbackInfo callbackInfo) {
        PacketLogger.logOutgoing(packet);
        if (Blink.shouldBlock(packet)) {
            callbackInfo.cancel();
            return;
        }
        if (packet instanceof ServerboundPlayerInputPacket inputPacket && AntiHunger.isActive()) {
            ServerboundPlayerInputPacket stripped = AntiHunger.stripSprint(inputPacket);
            if (stripped != inputPacket) {
                callbackInfo.cancel();
                ((ClientCommonPacketListenerImpl) (Object) this).send(stripped);
            }
        }
    }
}
