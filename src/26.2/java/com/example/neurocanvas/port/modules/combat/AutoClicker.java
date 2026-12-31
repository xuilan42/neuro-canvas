package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

/** Attacks the entity under the crosshair while the attack key is held. */
public final class AutoClicker extends Module {
    private final Setting cpsMin;
    private final Setting cpsMax;
    private final Setting players;
    private final Setting mobs;
    private final Setting ignoreInvisible;

    private long nextClickMs;

    public AutoClicker() {
        super("autoclicker", "AutoClicker", "Attacks the entity under the crosshair while the attack key is held.", Category.COMBAT);
        cpsMin = add(Setting.number("CpsMin", 8.0, 2.0, 20.0));
        cpsMax = add(Setting.number("CpsMax", 12.0, 2.0, 20.0));
        players = add(Setting.bool("Players", true));
        mobs = add(Setting.bool("Mobs", true));
        ignoreInvisible = add(Setting.bool("IgnoreInvisible", false));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        nextClickMs = 0L;
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.gameMode == null) {
            return;
        }
        if (player.isSpectator() || !player.isAlive() || minecraft.gui.screen() != null
                || !minecraft.options.keyAttack.isDown()) {
            nextClickMs = 0L;
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextClickMs) {
            return;
        }
        Entity target = minecraft.crosshairPickEntity;
        if (!TargetUtil.isAttackable(target, player, players.bool(), mobs.bool(), ignoreInvisible.bool())) {
            return;
        }
        // Criticals runs from the MultiPlayerGameMode mixin for both manual and automated attacks.
        player.swing(InteractionHand.MAIN_HAND);
        minecraft.gameMode.attack(player, target);
        nextClickMs = now + nextIntervalMs();
    }

    private long nextIntervalMs() {
        double minimum = Math.min(cpsMin.number(), cpsMax.number());
        double maximum = Math.max(cpsMin.number(), cpsMax.number());
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double cps = minimum + random.nextDouble() * (maximum - minimum);
        cps += random.nextGaussian() * 0.8;
        cps = Math.max(minimum, Math.min(maximum, cps));
        return Math.max(50L, Math.round(1000.0 / cps));
    }
}
