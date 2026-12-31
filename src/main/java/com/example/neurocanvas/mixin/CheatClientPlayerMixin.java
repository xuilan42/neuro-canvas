package com.example.neurocanvas.mixin;

import com.example.neurocanvas.module.cheat.NoSlow;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Disables the item-use movement slowdown while NoSlow is enabled. */
@Mixin(ClientPlayerEntity.class)
public abstract class CheatClientPlayerMixin {
    @Redirect(method = "tickMovement", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"))
    private boolean cheat$noslow(ClientPlayerEntity self) {
        return !NoSlow.blockSlowdown() && self.isUsingItem();
    }
}
