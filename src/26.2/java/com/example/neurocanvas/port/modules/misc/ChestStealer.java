package com.example.neurocanvas.port.modules.misc;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.ChestMenu;

/** Shift-clicks items out of an open chest one slot at a time, then optionally closes it. */
public final class ChestStealer extends Module {
    private final Setting delayMs;
    private final Setting autoClose;

    private long nextActionMs;

    public ChestStealer() {
        super("cheststealer", "ChestStealer", "Shift-clicks items out of an open chest one slot at a time.", Category.PLAYER);
        delayMs = add(Setting.number("Delay", 120.0, 50.0, 400.0));
        autoClose = add(Setting.bool("AutoClose", true));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gameMode == null) {
            return;
        }
        if (!(player.containerMenu instanceof ChestMenu chest)) {
            nextActionMs = 0L;
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        int chestSlots = chest.getRowCount() * 9;
        for (int slot = 0; slot < chestSlots; slot++) {
            if (!chest.getSlot(slot).getItem().isEmpty()) {
                InventoryUtil.quickMove(player, slot);
                nextActionMs = now + (long) delayMs.number();
                return;
            }
        }
        if (autoClose.bool()) {
            player.connection.send(new ServerboundContainerClosePacket(chest.containerId));
            minecraft.setScreenAndShow(null);
        }
    }
}
