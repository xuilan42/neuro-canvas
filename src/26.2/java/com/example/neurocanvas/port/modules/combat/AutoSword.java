package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Switches the hotbar to the best melee weapon when an entity is targeted. */
public final class AutoSword extends Module {
    private final Setting onlyWhenHovering;
    private final Setting preferSword;

    private long nextSwitchMs;

    public AutoSword() {
        super("autosword", "AutoSword", "Switches the hotbar to the best melee weapon when an entity is targeted.", Category.COMBAT);
        onlyWhenHovering = add(Setting.bool("OnlyWhenHovering", true));
        preferSword = add(Setting.bool("PreferSword", true));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        if (player.isSpectator() || minecraft.gui.screen() != null) {
            return;
        }
        if (onlyWhenHovering.bool() && !(minecraft.crosshairPickEntity instanceof LivingEntity)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextSwitchMs) {
            return;
        }
        int bestSlot = -1;
        double bestScore = 0.0;
        for (int slot = 0; slot < 9; slot++) {
            double score = weaponScore(player.getInventory().getItem(slot));
            if (score > bestScore) {
                bestScore = score;
                bestSlot = slot;
            }
        }
        if (bestSlot >= 0 && bestSlot != player.getInventory().getSelectedSlot()) {
            InventoryUtil.selectHotbarSlot(player, bestSlot);
            nextSwitchMs = now + 150L;
        }
    }

    private double weaponScore(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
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
        if (preferSword.bool()) {
            return tier * 10.0 + (sword ? 5.0 : 0.0);
        }
        return tier * 10.0 + (axe ? 5.0 : 0.0);
    }
}
