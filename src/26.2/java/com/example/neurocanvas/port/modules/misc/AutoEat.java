package com.example.neurocanvas.port.modules.misc;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

/** Automatically eats food or drinks healing potions when health or hunger drops. */
public final class AutoEat extends Module {
    private final Setting health;
    private final Setting hunger;
    private final Setting potions;
    private final Setting delayMs;

    private long nextUseMs;

    public AutoEat() {
        super("autoeat", "AutoEat", "Automatically eats food or drinks healing potions when health or hunger drops.", Category.PLAYER);
        health = add(Setting.number("Health", 8.0, 1.0, 20.0));
        hunger = add(Setting.number("Hunger", 16.0, 1.0, 20.0));
        potions = add(Setting.bool("Potions", true));
        delayMs = add(Setting.number("Delay", 300.0, 100.0, 1500.0));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.gameMode == null || minecraft.gui.screen() != null) {
            return;
        }
        if (player.isUsingItem() || player.isSpectator() || !player.isAlive()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextUseMs) {
            return;
        }
        boolean needHeal = player.getHealth() <= health.number();
        boolean needFood = player.getFoodData().getFoodLevel() <= hunger.number();
        if (!needHeal && !needFood) {
            return;
        }
        int slot = -1;
        if (needHeal && potions.bool()) {
            slot = InventoryUtil.findHotbarSlot(player, stack ->
                    stack.getItem() == Items.POTION || stack.getItem() == Items.SPLASH_POTION);
        }
        boolean food = false;
        if (slot < 0) {
            slot = InventoryUtil.findHotbarSlot(player, stack -> stack.get(DataComponents.FOOD) != null);
            food = slot >= 0;
        }
        if (slot < 0) {
            return;
        }
        if (food && !player.canEat(false)) {
            return;
        }
        InventoryUtil.selectHotbarSlot(player, slot);
        minecraft.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        nextUseMs = now + (long) delayMs.number();
    }
}
