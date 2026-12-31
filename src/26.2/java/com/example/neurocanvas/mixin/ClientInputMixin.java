package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.render.FreeCam;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Freezes player movement input while FreeCam owns the camera. */
@Mixin(ClientInput.class)
public abstract class ClientInputMixin {
    @Inject(method = "getMoveVector", at = @At("HEAD"), cancellable = true)
    private void neurocanvas$freecam(CallbackInfoReturnable<Vec2> callbackInfo) {
        if (FreeCam.isActive()) {
            callbackInfo.setReturnValue(Vec2.ZERO);
        }
    }
}
