package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;

/** Keeps the sprint input flag set while the player moves forward. */
public final class AutoSprint extends Module {
    private static volatile AutoSprint active;

    private final Setting onlyForward;
    private final Setting inWater;
    private final Setting minFood;

    public AutoSprint() {
        super("autosprint", "AutoSprint", "Keeps the player sprinting without holding the sprint key.", Category.MOVEMENT);
        onlyForward = add(Setting.bool("OnlyForward", true));
        inWater = add(Setting.bool("InWater", false));
        minFood = add(Setting.number("MinFood", 7.0, 1.0, 20.0));
    }

    @Override
    protected void onEnable() {
        active = this;
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
    }

    /**
     * Called at the tail of {@code KeyboardInput.tick()} by the mixin, after vanilla rebuilt
     * the key presses from the real keyboard state.
     */
    public static void applyTo(KeyboardInput input) {
        AutoSprint module = active;
        if (module == null || !module.enabled()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.input != input) {
            return;
        }
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        if (!module.inWater.bool() && player.isInWater()) {
            return;
        }
        if (player.getFoodData().getFoodLevel() < module.minFood.number()) {
            return;
        }
        Input keys = input.keyPresses;
        if (module.onlyForward.bool() && !keys.forward()) {
            return;
        }
        if (keys.shift()) {
            return;
        }
        if (!keys.sprint()) {
            input.keyPresses = new Input(
                    keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), keys.shift(), true);
        }
    }
}
