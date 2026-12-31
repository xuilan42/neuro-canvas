package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Keeps a totem of undying in the offhand, swapping from the hotbar or main inventory. */
public final class AntiTotem extends Module {
    private final Setting mode;
    private final Setting health;
    private final Setting delayMs;

    private long nextActionMs;

    public AntiTotem() {
        super("antitotem", "AntiTotem", "Keeps a totem of undying in the offhand when health drops.", Category.COMBAT);
        mode = add(Setting.choice("Mode", "OnDamage", "OnDamage", "Always"));
        health = add(Setting.number("Health", 8.0, 1.0, 20.0));
        delayMs = add(Setting.number("Delay", 200.0, 50.0, 800.0));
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
        if (player.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING) {
            return;
        }
        boolean always = "Always".equals(mode.choice());
        if (!always && player.getHealth() > health.number()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        int hotbarSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() == Items.TOTEM_OF_UNDYING);
        if (hotbarSlot >= 0) {
            InventoryUtil.swapMenuSlotWithHotbar(player, InventoryMenu.SHIELD_SLOT, hotbarSlot);
            nextActionMs = now + (long) delayMs.number();
            return;
        }
        // Move a totem from the main inventory into the first hotbar slot; the next cycle swaps it to offhand.
        for (int inventorySlot = 9; inventorySlot < 36; inventorySlot++) {
            ItemStack stack = player.getInventory().getItem(inventorySlot);
            if (!stack.isEmpty() && stack.getItem() == Items.TOTEM_OF_UNDYING) {
                InventoryUtil.swapMenuSlotWithHotbar(player, inventorySlot, 0);
                nextActionMs = now + (long) delayMs.number();
                return;
            }
        }
    }
}
