package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;

/** Attacks the entity under the crosshair while the attack key is held. */
public final class AutoClicker extends Module {
    private final Setting cpsMin = add(Setting.number("Мин. CPS", 2, 20, 8));
    private final Setting cpsMax = add(Setting.number("Макс. CPS", 2, 20, 12));
    private final Setting players = add(Setting.bool("Игроки", true));
    private final Setting mobs = add(Setting.bool("Мобы", true));
    private final Setting ignoreInvisible = add(Setting.bool("Игнорировать невидимых", false));

    private long nextClickMs;

    public AutoClicker() {
        super("AutoClicker", Category.COMBAT, "Attacks the entity under the crosshair while the attack key is held", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) {
            return;
        }
        if (mc.currentScreen != null || !mc.options.attackKey.isPressed() || p.isSpectator() || !p.isAlive()) {
            nextClickMs = 0L;
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextClickMs) {
            return;
        }
        Entity target = mc.targetedEntity;
        if (!CheatUtil.attackable(target, p, players.on(), mobs.on(), ignoreInvisible.on())) {
            return;
        }
        Criticals.beforeAttack(mc, p);
        p.swingHand(Hand.MAIN_HAND);
        mc.interactionManager.attackEntity(p, target);
        nextClickMs = now + nextIntervalMs();
    }

    private long nextIntervalMs() {
        double minimum = Math.min(cpsMin.value, cpsMax.value);
        double maximum = Math.max(cpsMin.value, cpsMax.value);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double cps = minimum + random.nextDouble() * (maximum - minimum);
        cps += random.nextGaussian() * 0.8;
        cps = Math.max(minimum, Math.min(maximum, cps));
        return Math.max(50L, Math.round(1000.0 / cps));
    }
}
