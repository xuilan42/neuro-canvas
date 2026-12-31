package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Keeps a totem of undying in the offhand, swapping from the hotbar or main inventory. */
public final class AntiTotem extends Module {
    private final Setting mode = add(Setting.choice("Mode", 0, "OnDamage", "Always"));
    private final Setting health = add(Setting.number("Health", 1, 20, 8));
    private final Setting delay = add(Setting.number("Delay", 50, 800, 200));

    private long nextActionMs;

    public AntiTotem() {
        super("AntiTotem", Category.COMBAT, "Keeps a totem of undying in the offhand when health drops", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null) {
            return;
        }
        if (p.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) {
            return;
        }
        if (!"Always".equals(mode.option()) && p.getHealth() > health.value) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        int hotbarSlot = CheatUtil.findHotbar(p, stack -> stack.getItem() == Items.TOTEM_OF_UNDYING);
        if (hotbarSlot >= 0) {
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, 45, hotbarSlot, SlotActionType.SWAP, p);
            nextActionMs = now + (long) delay.value;
            return;
        }
        for (int slot = 9; slot < 36; slot++) {
            if (p.getInventory().getStack(slot).getItem() == Items.TOTEM_OF_UNDYING) {
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 0, SlotActionType.SWAP, p);
                nextActionMs = now + (long) delay.value;
                return;
            }
        }
    }
}
