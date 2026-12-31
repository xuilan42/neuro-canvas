package com.example.neurocanvas.mixin;

import com.example.neurocanvas.module.cheat.Step;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Widens the entity step height while the Step module is enabled. */
@Mixin(Entity.class)
public abstract class CheatEntityMixin {
    @Inject(method = "getStepHeight", at = @At("RETURN"), cancellable = true, require = 0)
    private void cheat$step(CallbackInfoReturnable<Float> cir) {
        float overridden = Step.stepHeight(cir.getReturnValueF());
        if (overridden != cir.getReturnValueF()) {
            cir.setReturnValue(overridden);
        }
    }
}
