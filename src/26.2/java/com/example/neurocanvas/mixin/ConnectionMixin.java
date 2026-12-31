package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.misc.PacketLogger;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feeds incoming packets to PacketLogger before they are dispatched. */
@Mixin(Connection.class)
public abstract class ConnectionMixin {
    @Inject(method = "channelRead0", at = @At("HEAD"))
    private void neurocanvas$logIncoming(ChannelHandlerContext context, Packet<?> packet, CallbackInfo callbackInfo) {
        PacketLogger.logIncoming(packet);
    }
}
