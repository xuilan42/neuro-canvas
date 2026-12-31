package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/** Switches the hotbar to the best melee weapon when an entity is targeted. */
public final class AutoSword extends Module {
    private final Setting onlyWhenHovering = add(Setting.bool("Only when hovering", true));
    private final Setting preferSword = add(Setting.bool("Prefer sword", true));

    private long nextSwitchMs;

    public AutoSword() {
        super("AutoSword", Category.COMBAT, "Switches the hotbar to the best melee weapon when an entity is targeted", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || p.isSpectator() || mc.currentScreen != null) {
            return;
        }
        if (onlyWhenHovering.on() && !(mc.targetedEntity instanceof LivingEntity)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextSwitchMs) {
            return;
        }
        int bestSlot = -1;
        double bestScore = 0.0;
        for (int slot = 0; slot < 9; slot++) {
            double score = weaponScore(p.getInventory().getStack(slot));
            if (score > bestScore) {
                bestScore = score;
                bestSlot = slot;
            }
        }
        if (bestSlot >= 0 && bestSlot != p.getInventory().selectedSlot) {
            CheatUtil.selectHotbar(p, bestSlot);
            nextSwitchMs = now + 150L;
        }
    }

    private double weaponScore(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0;
        }
        String path = Registries.ITEM.getId(stack.getItem()).getPath();
        boolean sword = path.endsWith("_sword");
        boolean axe = path.endsWith("_axe");
        if (!sword && !axe) {
            return 0.0;
        }
        double tier = switch (path.split("_")[0]) {
            case "netherite" -> 6.0;
            case "diamond" -> 5.0;
            case "iron" -> 4.0;
            case "stone" -> 3.0;
            case "golden" -> 2.0;
            case "wooden" -> 1.0;
            default -> 0.5;
        };
        if (preferSword.on()) {
            return tier * 10.0 + (sword ? 5.0 : 0.0);
        }
        return tier * 10.0 + (axe ? 5.0 : 0.0);
    }
}
