package com.example.neurocanvas.mixin;

import com.example.neurocanvas.module.cheat.PacketLogger;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feeds incoming packets to PacketLogger before they are dispatched. */
@Mixin(ClientConnection.class)
public abstract class CheatConnectionMixin {
    @Inject(method = "channelRead0", at = @At("HEAD"), require = 0)
    private void cheat$logIncoming(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        PacketLogger.logIncoming(packet);
    }
}
