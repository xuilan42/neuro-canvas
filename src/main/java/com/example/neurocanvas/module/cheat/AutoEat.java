package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Automatically eats food or drinks healing potions when health or hunger drops. */
public final class AutoEat extends Module {
    private final Setting health = add(Setting.number("Health", 1, 20, 8));
    private final Setting hunger = add(Setting.number("Hunger", 1, 20, 16));
    private final Setting potions = add(Setting.bool("Potions", true));
    private final Setting delay = add(Setting.number("Delay", 100, 1500, 300));

    private long nextUseMs;

    public AutoEat() {
        super("AutoEat", Category.MISC, "Automatically eats food or drinks healing potions when health or hunger drops", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null) {
            return;
        }
        if (p.isUsingItem() || p.isSpectator() || !p.isAlive()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextUseMs) {
            return;
        }
        boolean needHeal = p.getHealth() <= health.value;
        boolean needFood = p.getHungerManager().getFoodLevel() <= hunger.value;
        if (!needHeal && !needFood) {
            return;
        }
        int slot = -1;
        if (needHeal && potions.on()) {
            slot = CheatUtil.findHotbar(p, stack -> stack.getItem() == Items.POTION || stack.getItem() == Items.SPLASH_POTION);
        }
        boolean food = false;
        if (slot < 0) {
            slot = CheatUtil.findHotbar(p, stack -> stack.isFood());
            food = slot >= 0;
        }
        if (slot < 0 || (food && !p.canFoodHeal())) {
            return;
        }
        CheatUtil.selectHotbar(p, slot);
        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
        nextUseMs = now + (long) delay.value;
    }
}
