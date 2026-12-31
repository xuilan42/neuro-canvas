package com.example.neurocanvas.mixin;

import com.example.neurocanvas.module.cheat.AntiKnockback;
import com.example.neurocanvas.module.cheat.Velocity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets Velocity and AntiKnockback rescale incoming velocity for the local player. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class CheatVelocityMixin {
    @Redirect(method = "onEntityVelocityUpdate", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setVelocityClient(DDD)V"))
    private void cheat$velocity(Entity entity, double x, double y, double z) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && entity == mc.player) {
            double[] scaled = Velocity.scale(x, y, z);
            if (scaled == null) {
                scaled = AntiKnockback.scale(x, y, z);
            }
            if (scaled != null) {
                entity.setVelocityClient(scaled[0], scaled[1], scaled[2]);
                return;
            }
        }
        entity.setVelocityClient(x, y, z);
    }
}
