package com.example.neurocanvas.mixin;

import com.example.neurocanvas.fx.ModelFx;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemFeatureRenderer.class)
public abstract class HeldItemFeatureRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void neurocanvas$hideHeldItemOnModelFx(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                                                   LivingEntity entity, float limbAngle, float limbDistance, float tickDelta,
                                                   float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        if (ModelFx.isDrawing()) {
            ci.cancel();
        }
    }
}
