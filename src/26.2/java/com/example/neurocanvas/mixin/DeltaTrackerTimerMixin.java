package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.movement.Timer;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Scales the client tick delta by the Timer module multiplier. */
@Mixin(DeltaTracker.Timer.class)
public abstract class DeltaTrackerTimerMixin {
    @Shadow
    private long lastMs;
    @Shadow
    @Final
    private float msPerTick;
    @Shadow
    private float deltaTicks;
    @Shadow
    private float deltaTickResidual;

    @Inject(method = "advanceGameTime", at = @At("HEAD"), cancellable = true)
    private void neurocanvas$timer(long nowMs, CallbackInfoReturnable<Integer> callbackInfo) {
        double multiplier = Timer.multiplier();
        if (multiplier == 1.0) {
            return;
        }
        float delta = (float) (nowMs - lastMs) / msPerTick * (float) multiplier;
        lastMs = nowMs;
        deltaTicks = delta;
        deltaTickResidual += delta;
        int wholeTicks = (int) deltaTickResidual;
        deltaTickResidual -= wholeTicks;
        callbackInfo.setReturnValue(wholeTicks);
    }
}
