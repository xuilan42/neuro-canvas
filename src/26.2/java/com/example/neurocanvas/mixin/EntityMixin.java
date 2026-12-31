package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.movement.Step;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Widens the entity step height while the Step module is enabled. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true)
    private void neurocanvas$step(CallbackInfoReturnable<Float> callbackInfo) {
        float overridden = Step.stepHeight(callbackInfo.getReturnValueF());
        if (overridden != callbackInfo.getReturnValueF()) {
            callbackInfo.setReturnValue(overridden);
        }
    }
}
