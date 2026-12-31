package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.combat.Reach;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Extends entity interaction range (vanilla picking) while the Reach module is enabled. */
@Mixin(Player.class)
public abstract class PlayerReachMixin {
    @Inject(method = "entityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void neurocanvas$reach(CallbackInfoReturnable<Double> callbackInfo) {
        double vanilla = callbackInfo.getReturnValueD();
        double extended = Reach.overrideRange(vanilla);
        if (extended != vanilla) {
            callbackInfo.setReturnValue(extended);
        }
    }
}
