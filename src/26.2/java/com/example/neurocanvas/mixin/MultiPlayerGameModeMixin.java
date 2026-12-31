package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.combat.Criticals;
import com.example.neurocanvas.port.modules.combat.NeuroAura;
import com.example.neurocanvas.port.modules.combat.Pace;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Attack hooks: Pace rate limit, Criticals prep for every attack and NeuroAura sample collection. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(
            method = "attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void neurocanvas$preAttack(Player player, Entity target, CallbackInfo callbackInfo) {
        if (!Pace.allowAttack()) {
            callbackInfo.cancel();
            return;
        }
        if (player instanceof LocalPlayer localPlayer) {
            Criticals.beforeAttack(localPlayer);
        }
    }

    @Inject(
            method = "attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("TAIL"))
    private void neurocanvas$postAttack(Player player, Entity target, CallbackInfo callbackInfo) {
        if (player instanceof LocalPlayer) {
            NeuroAura.recordAttack();
        }
    }
}
