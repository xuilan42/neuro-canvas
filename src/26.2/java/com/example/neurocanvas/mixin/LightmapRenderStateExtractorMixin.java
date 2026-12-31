package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.render.FullBright;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Substitutes the gamma option read by the lightmap extractor while FullBright is active. */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {
    @Redirect(
            method = "extract",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;"))
    private OptionInstance<Double> neurocanvas$fullbrightGamma(Options options) {
        return FullBright.gammaFor(options);
    }
}
