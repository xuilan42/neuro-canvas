package com.example.neurocanvas.mixin;

import com.example.neurocanvas.module.cheat.Criticals;
import com.example.neurocanvas.module.cheat.NeuroAura;
import com.example.neurocanvas.module.cheat.Pace;
import com.example.neurocanvas.module.cheat.Reach;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Attack hooks: Pace rate limit, Criticals prep, NeuroAura samples and Reach. */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class CheatInteractionMixin {
    @Inject(method = "attackEntity(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cheat$preAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (!Pace.allowAttack()) {
            ci.cancel();
            return;
        }
        if (player instanceof ClientPlayerEntity local) {
            Criticals.beforeAttack(MinecraftClient.getInstance(), local);
        }
    }

    @Inject(method = "attackEntity(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/entity/Entity;)V",
            at = @At("TAIL"), require = 0)
    private void cheat$postAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (player instanceof ClientPlayerEntity) {
            NeuroAura.recordAttack();
        }
    }

    @Inject(method = "getReachDistance", at = @At("RETURN"), cancellable = true, require = 0)
    private void cheat$reach(CallbackInfoReturnable<Float> cir) {
        float extended = (float) Reach.overrideRange(cir.getReturnValueF());
        if (extended != cir.getReturnValueF()) {
            cir.setReturnValue(extended);
        }
    }
}
