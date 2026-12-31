package com.example.neurocanvas.mixin;

import com.example.neurocanvas.fx.GhostLayer;
import com.example.neurocanvas.client.NeuroCanvasClient;
import com.example.neurocanvas.module.cheat.KillAura;
import com.example.neurocanvas.module.cheat.Scaffold;
import com.example.neurocanvas.module.cheat.AimAssist;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The target of TargetESP's Phantom style is drawn with our hologram layer instead of its normal one. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "getRenderLayer", at = @At("RETURN"), cancellable = true, require = 0)
    private void neurocanvas$phantom(LivingEntity entity, boolean showBody, boolean translucent, boolean showOutline,
                                     CallbackInfoReturnable<RenderLayer> cir) {
        if (cir.getReturnValue() == null) {
            return;
        }
        try {
            net.minecraft.util.Identifier texture = ((LivingEntityRenderer<LivingEntity, ?>) (Object) this).getTexture(entity);
            RenderLayer layer = com.example.neurocanvas.fx.ModelFx.override(entity, texture);
            if (layer == null) {
                layer = GhostLayer.forEntity(entity, texture);
            }
            if (layer != null) {
                cir.setReturnValue(layer);
            }
        } catch (RuntimeException ignored) {
            // Keep the game's own layer.
        }
    }

    private static Float neurocanvas$renderAngle(LivingEntity entity, float delta, boolean pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (entity != mc.player || !(entity instanceof ClientPlayerEntity local)
                || mc.options.getPerspective().isFirstPerson() || NeuroCanvasClient.modules() == null
                || !local.isAlive() || local.hasVehicle()) {
            return null;
        }
        Scaffold scaffold = NeuroCanvasClient.modules().get(Scaffold.class);
        if (scaffold.hasRenderRotation(local)) {
            return pitch ? scaffold.renderPitch(local, delta) : scaffold.renderYaw(local, delta);
        }
        KillAura aura = NeuroCanvasClient.modules().get(KillAura.class);
        if (aura.hasRenderRotation(local)) {
            return pitch ? aura.renderPitch(delta) : aura.renderYaw(delta);
        }
        AimAssist aim = NeuroCanvasClient.modules().get(AimAssist.class);
        return aim.hasRenderRotation(local) ? (pitch ? aim.renderPitch(delta) : aim.renderYaw(delta)) : null;
    }

    @ModifyArgs(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;lerpAngleDegrees(FFF)F", ordinal = 0), require = 0)
    private void neurocanvas$bodyYaw(Args args, LivingEntity entity, float yaw, float tickDelta,
                                     MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        Float angle = neurocanvas$renderAngle(entity, tickDelta, false);
        if (angle != null) {
            args.set(1, angle);
            args.set(2, angle);
        }
    }

    @ModifyArgs(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;lerpAngleDegrees(FFF)F", ordinal = 1), require = 0)
    private void neurocanvas$headYaw(Args args, LivingEntity entity, float yaw, float tickDelta,
                                     MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        neurocanvas$bodyYaw(args, entity, yaw, tickDelta, matrices, consumers, light);
    }

    @ModifyArgs(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;lerp(FFF)F", ordinal = 0), require = 0)
    private void neurocanvas$headPitch(Args args, LivingEntity entity, float yaw, float tickDelta,
                                       MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        Float angle = neurocanvas$renderAngle(entity, tickDelta, true);
        if (angle != null) {
            args.set(1, angle);
            args.set(2, angle);
        }
    }

    /** A creature whose death is replaced by an effect is not drawn by the game while the effect plays. */
    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void neurocanvas$hideBody(LivingEntity entity, float yaw, float tickDelta, net.minecraft.client.util.math.MatrixStack matrices,
                                      net.minecraft.client.render.VertexConsumerProvider vertexConsumers, int light,
                                      org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (com.example.neurocanvas.fx.ModelFx.hidden(entity)) {
            ci.cancel();
        }
    }
}
