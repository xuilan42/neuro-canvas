package com.example.neurocanvas.mixin;

import com.example.neurocanvas.module.cheat.XRay;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chunk mesher hook: hides all blocks except the XRay filter list. */
@Mixin(Block.class)
public abstract class CheatBlockMixin {
    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheat$xray(BlockState state, BlockView world, BlockPos pos, Direction side, BlockPos otherPos,
                                   CallbackInfoReturnable<Boolean> cir) {
        if (XRay.isActive()) {
            cir.setReturnValue(XRay.isVisible(state.getBlock()));
        }
    }
}
