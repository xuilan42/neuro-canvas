package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.combat.AntiKnockback;
import com.example.neurocanvas.port.modules.combat.Velocity;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets Velocity and AntiKnockback rescale knockback motion right after vanilla applies it. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleSetEntityMotion", at = @At("TAIL"))
    private void neurocanvas$velocity(ClientboundSetEntityMotionPacket packet, CallbackInfo callbackInfo) {
        Velocity.handleSetEntityMotion(packet);
        AntiKnockback.handleSetEntityMotion(packet);
    }
}
