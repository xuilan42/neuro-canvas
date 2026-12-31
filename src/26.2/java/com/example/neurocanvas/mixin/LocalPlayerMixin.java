package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.movement.NoSlow;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Disables the item-use movement slowdown while NoSlow is enabled. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "isSlowDueToUsingItem", at = @At("HEAD"), cancellable = true)
    private void neurocanvas$noslow(CallbackInfoReturnable<Boolean> callbackInfo) {
        if (!NoSlow.shouldSlowdown()) {
            callbackInfo.setReturnValue(false);
        }
    }
}
