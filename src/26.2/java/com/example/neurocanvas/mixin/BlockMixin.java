package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.render.XRay;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chunk mesher hook: hides all blocks except the XRay filter list. */
@Mixin(Block.class)
public abstract class BlockMixin {
    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void neurocanvas$xray(BlockState state, BlockState adjacentState, Direction direction,
                                         CallbackInfoReturnable<Boolean> callbackInfo) {
        if (XRay.isActive()) {
            callbackInfo.setReturnValue(XRay.isVisible(state.getBlock()));
        }
    }
}
