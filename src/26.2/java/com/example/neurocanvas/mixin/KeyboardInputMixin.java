package com.example.neurocanvas.mixin;

import com.example.neurocanvas.port.modules.movement.AutoSprint;
import com.example.neurocanvas.port.modules.render.FreeCam;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets AutoSprint patch the rebuilt key presses and FreeCam freeze the player body. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void neurocanvas$input(CallbackInfo callbackInfo) {
        KeyboardInput input = (KeyboardInput) (Object) this;
        AutoSprint.applyTo(input);
        if (FreeCam.isActive()) {
            input.keyPresses = Input.EMPTY;
        }
    }
}
