package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/** Moves armor pieces from the hotbar into empty armor slots. */
public final class AutoArmor extends Module {
    private final Setting onlyEmpty = add(Setting.bool("Only empty", true));
    private final Setting delay = add(Setting.number("Delay", 50, 500, 150));

    private long nextActionMs;

    public AutoArmor() {
        super("AutoArmor", Category.COMBAT, "Moves armor pieces from the hotbar into empty armor slots", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = p.getInventory().getStack(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof ArmorItem armor)) {
                continue;
            }
            EquipmentSlot equipmentSlot = armor.getSlotType();
            int menuSlot = CheatUtil.armorMenuSlot(equipmentSlot);
            if (menuSlot < 0 || (onlyEmpty.on() && !p.getEquippedStack(equipmentSlot).isEmpty())) {
                continue;
            }
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, menuSlot, slot, SlotActionType.SWAP, p);
            nextActionMs = now + (long) delay.value;
            return;
        }
    }
}
