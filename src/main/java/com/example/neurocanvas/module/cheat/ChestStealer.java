package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

/** Shift-clicks items out of an open chest one slot at a time, then optionally closes it. */
public final class ChestStealer extends Module {
    private final Setting delay = add(Setting.number("Задержка", 50, 400, 120));
    private final Setting autoClose = add(Setting.bool("Автозакрытие", true));

    private long nextActionMs;

    public ChestStealer() {
        super("ChestStealer", Category.PLAYER, "Забирает предметы из открытого сундука шифт-кликом по слотам", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) {
            return;
        }
        if (!(p.currentScreenHandler instanceof GenericContainerScreenHandler chest)) {
            nextActionMs = 0L;
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        int slots = chest.getRows() * 9;
        for (int slot = 0; slot < slots; slot++) {
            if (!chest.getSlot(slot).getStack().isEmpty()) {
                mc.interactionManager.clickSlot(chest.syncId, slot, 0, SlotActionType.QUICK_MOVE, p);
                nextActionMs = now + (long) delay.value;
                return;
            }
        }
        if (autoClose.on()) {
            p.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(chest.syncId));
            if (mc.currentScreen != null) {
                mc.currentScreen.close();
            }
        }
    }
}
