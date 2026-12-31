package com.example.neurocanvas.port.modules.misc;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Selects the fastest hotbar tool for the block currently being mined. */
public final class AutoTool extends Module {
    private final Setting minDurability;

    public AutoTool() {
        super("autotool", "AutoTool", "Selects the fastest hotbar tool for the block currently being mined.", Category.PLAYER);
        minDurability = add(Setting.number("MinDurability", 5.0, 0.0, 50.0));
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
        if (!minecraft.gameMode.isDestroying() || !(minecraft.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        BlockState state = minecraft.level.getBlockState(hit.getBlockPos());
        if (state.isAir()) {
            return;
        }
        int currentSlot = player.getInventory().getSelectedSlot();
        float bestSpeed = player.getInventory().getItem(currentSlot).getDestroySpeed(state);
        int bestSlot = currentSlot;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty() || !usable(stack)) {
                continue;
            }
            float speed = stack.getDestroySpeed(state);
            if (speed > bestSpeed + 0.5F) {
                bestSpeed = speed;
                bestSlot = slot;
            }
        }
        if (bestSlot != currentSlot) {
            InventoryUtil.selectHotbarSlot(player, bestSlot);
        }
    }

    private boolean usable(ItemStack stack) {
        if (!stack.isDamageableItem()) {
            return true;
        }
        int max = stack.getMaxDamage();
        if (max <= 0) {
            return true;
        }
        int remaining = max - stack.getDamageValue();
        return remaining * 100.0F / max >= minDurability.number();
    }
}
