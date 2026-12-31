package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;

/** Selects the fastest hotbar tool for the block currently being mined. */
public final class AutoTool extends Module {
    private final Setting minDurability = add(Setting.number("Min durability", 0, 50, 5));

    public AutoTool() {
        super("AutoTool", Category.MISC, "Selects the fastest hotbar tool for the block currently being mined", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null) {
            return;
        }
        if (!mc.interactionManager.isBreakingBlock() || !(mc.crosshairTarget instanceof BlockHitResult hit)) {
            return;
        }
        BlockState state = mc.world.getBlockState(hit.getBlockPos());
        if (state.isAir()) {
            return;
        }
        int current = p.getInventory().selectedSlot;
        float bestSpeed = p.getInventory().getStack(current).getMiningSpeedMultiplier(state);
        int bestSlot = current;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = p.getInventory().getStack(slot);
            if (stack.isEmpty() || !usable(stack)) {
                continue;
            }
            float speed = stack.getMiningSpeedMultiplier(state);
            if (speed > bestSpeed + 0.5f) {
                bestSpeed = speed;
                bestSlot = slot;
            }
        }
        if (bestSlot != current) {
            CheatUtil.selectHotbar(p, bestSlot);
        }
    }

    private boolean usable(ItemStack stack) {
        if (!stack.isDamageable()) {
            return true;
        }
        int max = stack.getMaxDamage();
        if (max <= 0) {
            return true;
        }
        int remaining = max - stack.getDamage();
        return remaining * 100.0f / max >= minDurability.value;
    }
}
