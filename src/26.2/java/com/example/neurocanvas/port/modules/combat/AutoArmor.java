package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/** Moves armor pieces from the hotbar into empty armor slots. */
public final class AutoArmor extends Module {
    private final Setting onlyEmpty;
    private final Setting delayMs;

    private long nextActionMs;

    public AutoArmor() {
        super("autoarmor", "AutoArmor", "Moves armor pieces from the hotbar into empty armor slots.", Category.COMBAT);
        onlyEmpty = add(Setting.bool("OnlyEmpty", true));
        delayMs = add(Setting.number("Delay", 150.0, 50.0, 500.0));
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
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            if (equippable == null) {
                continue;
            }
            EquipmentSlot equipmentSlot = equippable.slot();
            int menuSlot = InventoryUtil.armorMenuSlot(equipmentSlot);
            if (menuSlot < 0) {
                continue;
            }
            if (onlyEmpty.bool() && !player.getItemBySlot(equipmentSlot).isEmpty()) {
                continue;
            }
            InventoryUtil.swapMenuSlotWithHotbar(player, menuSlot, slot);
            nextActionMs = now + (long) delayMs.number();
            return;
        }
    }
}
