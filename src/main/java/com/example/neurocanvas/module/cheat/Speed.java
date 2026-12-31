package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;

/** Scales the client movement speed attribute while enabled. */
public final class Speed extends Module {
    private final Setting multiplier = add(Setting.number("Multiplier", 1.0, 3.0, 1.4));

    private ClientPlayerEntity appliedTo;
    private double originalBase = Double.NaN;
    private boolean wasEnabled;

    public Speed() {
        super("Speed", Category.MISC, "Scales the client movement speed attribute while enabled", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (!enabled && wasEnabled) {
            wasEnabled = false;
            restore();
        }
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || p.isSpectator() || !p.isAlive()) {
            restore();
            return;
        }
        wasEnabled = true;
        EntityAttributeInstance attribute = p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attribute == null) {
            return;
        }
        if (appliedTo != p) {
            restore();
            appliedTo = p;
            originalBase = attribute.getBaseValue();
        }
        p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        attribute.setBaseValue(originalBase * Math.max(1.0, multiplier.value));
    }

    private void restore() {
        if (appliedTo != null) {
            EntityAttributeInstance attribute = appliedTo.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
            if (attribute != null && !Double.isNaN(originalBase)) {
                attribute.setBaseValue(originalBase);
            }
            appliedTo = null;
            originalBase = Double.NaN;
        }
    }
}
