package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.render.FreeCam;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the extracted camera position with the FreeCam position while active. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void neurocanvas$freecam(CameraRenderState state, float partialTick, CallbackInfo callbackInfo) {
        Vec3 position = FreeCam.cameraPosition();
        if (position != null) {
            state.pos = position;
        }
    }
}
