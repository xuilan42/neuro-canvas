package com.example.neurocanvas.mixin;

import com.example.neurocanvas.client.NeuroCanvasClient;
import com.example.neurocanvas.fx.ModelFx;
import com.example.neurocanvas.module.Shimmer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorFeatureRenderer.class)
public abstract class ArmorFeatureRendererMixin {
    private static LivingEntity neurocanvas$currentEntity;
    private static float[] neurocanvas$tint;

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), require = 0)
    private void neurocanvas$captureEntity(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, LivingEntity entity,
                                           float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch,
                                           CallbackInfo ci) {
        neurocanvas$currentEntity = entity;
    }

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V", at = @At("RETURN"), require = 0)
    private void neurocanvas$releaseEntity(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, LivingEntity entity,
                                           float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch,
                                           CallbackInfo ci) {
        neurocanvas$currentEntity = null;
    }

    @org.spongepowered.asm.mixin.gen.Invoker("getArmorTexture")
    public abstract Identifier neurocanvas$callGetArmorTexture(net.minecraft.item.ArmorItem item, boolean secondLayer, String overlay);

    @Inject(method = "renderArmorParts", at = @At("HEAD"), cancellable = true, require = 0)
    private void neurocanvas$overrideArmorParts(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                                                net.minecraft.item.ArmorItem item, net.minecraft.client.render.entity.model.BipedEntityModel<?> model,
                                                boolean secondLayer, float red, float green, float blue, String overlay, CallbackInfo ci) {
        if (com.example.neurocanvas.fx.ModelFx.isDrawing() && neurocanvas$currentEntity != null) {
            Identifier texture = neurocanvas$callGetArmorTexture(item, secondLayer, overlay);
            RenderLayer custom = com.example.neurocanvas.fx.ModelFx.override(neurocanvas$currentEntity, texture);
            if (custom != null) {
                VertexConsumer vertexConsumer = vertexConsumers.getBuffer(custom);
                model.render(matrices, vertexConsumer, light, net.minecraft.client.render.OverlayTexture.DEFAULT_UV, red, green, blue, 1.0F);
                ci.cancel();
            }
        }
    }

    @Inject(method = "renderTrim", at = @At("HEAD"), cancellable = true, require = 0)
    private void neurocanvas$cancelTrim(CallbackInfo ci) {
        if (ModelFx.isDrawing()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderGlint", at = @At("HEAD"), cancellable = true, require = 0)
    private void neurocanvas$cancelGlint(CallbackInfo ci) {
        if (ModelFx.isDrawing()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderArmor", at = @At("HEAD"), require = 0)
    private void neurocanvas$begin(MatrixStack matrices, VertexConsumerProvider vertexConsumers, LivingEntity entity,
                                   EquipmentSlot slot, int light, net.minecraft.client.render.entity.model.BipedEntityModel<?> model,
                                   CallbackInfo ci) {
        neurocanvas$tint = NeuroCanvasClient.modules() == null ? null
                : NeuroCanvasClient.modules().get(Shimmer.class).armorTint(entity, slot);
    }

    @Inject(method = "renderArmor", at = @At("RETURN"), require = 0)
    private void neurocanvas$end(MatrixStack matrices, VertexConsumerProvider vertexConsumers, LivingEntity entity,
                                 EquipmentSlot slot, int light, net.minecraft.client.render.entity.model.BipedEntityModel<?> model,
                                 CallbackInfo ci) {
        neurocanvas$tint = null;
    }

    @ModifyVariable(method = "renderArmorParts", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private float neurocanvas$red(float red) {
        return neurocanvas$tint == null ? red : red * neurocanvas$tint[0];
    }

    @ModifyVariable(method = "renderArmorParts", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private float neurocanvas$green(float green) {
        return neurocanvas$tint == null ? green : green * neurocanvas$tint[1];
    }

    @ModifyVariable(method = "renderArmorParts", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private float neurocanvas$blue(float blue) {
        return neurocanvas$tint == null ? blue : blue * neurocanvas$tint[2];
    }
}
