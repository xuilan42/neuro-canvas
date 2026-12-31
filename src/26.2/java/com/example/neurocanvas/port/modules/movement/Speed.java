package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Scales the client movement speed attribute while enabled. */
public final class Speed extends Module {
    private final Setting multiplier;

    private LocalPlayer appliedTo;
    private double originalBase = Double.NaN;

    public Speed() {
        super("speed", "Speed", "Scales the client movement speed attribute while enabled.", Category.MOVEMENT);
        multiplier = add(Setting.number("Multiplier", 1.4, 1.0, 3.0));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        restore();
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || player.isSpectator() || !player.isAlive()) {
            restore();
            return;
        }
        AttributeInstance attribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute == null) {
            return;
        }
        if (appliedTo != player) {
            restore();
            appliedTo = player;
            originalBase = attribute.getBaseValue();
        }
        attribute.setBaseValue(originalBase * Math.max(1.0, multiplier.number()));
    }

    private void restore() {
        if (appliedTo != null) {
            AttributeInstance attribute = appliedTo.getAttribute(Attributes.MOVEMENT_SPEED);
            if (attribute != null && !Double.isNaN(originalBase)) {
                attribute.setBaseValue(originalBase);
            }
            appliedTo = null;
            originalBase = Double.NaN;
        }
    }
}
