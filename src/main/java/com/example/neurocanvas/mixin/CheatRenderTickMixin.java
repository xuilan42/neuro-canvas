package com.example.neurocanvas.mixin;

import com.example.neurocanvas.module.cheat.Timer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Scales the client tick delta by the Timer module multiplier. */
@Mixin(RenderTickCounter.class)
public abstract class CheatRenderTickMixin {
    @Shadow
    private long prevTimeMillis;
    @Shadow
    @Final
    private float tickTime;
    @Shadow
    public float tickDelta;
    @Shadow
    public float lastFrameDuration;

    @Inject(method = "beginRenderTick", at = @At("HEAD"), cancellable = true, require = 0)
    private void cheat$timer(long timeMillis, CallbackInfoReturnable<Integer> cir) {
        double multiplier = Timer.multiplier();
        if (multiplier == 1.0) {
            return;
        }
        lastFrameDuration = (float) (timeMillis - prevTimeMillis) / tickTime * (float) multiplier;
        prevTimeMillis = timeMillis;
        tickDelta += lastFrameDuration;
        int whole = (int) tickDelta;
        tickDelta -= whole;
        cir.setReturnValue(whole);
    }
}
