package com.example.neurocanvas.port.core;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

/** Hotbar and player-menu helpers shared by inventory-related modules. */
public final class InventoryUtil {
    private InventoryUtil() {
    }

    /** Returns the hotbar slot 0..8 holding a matching stack, or -1. */
    public static int findHotbarSlot(LocalPlayer player, Predicate<ItemStack> predicate) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && predicate.test(stack)) {
                return slot;
            }
        }
        return -1;
    }

    /** Selects a hotbar slot and tells the server about the held item change. */
    public static boolean selectHotbarSlot(LocalPlayer player, int slot) {
        if (slot < 0 || slot > 8) {
            return false;
        }
        if (player.getInventory().getSelectedSlot() != slot) {
            player.getInventory().setSelectedSlot(slot);
            player.connection.send(new ServerboundSetCarriedItemPacket(slot));
        }
        return true;
    }

    /** Vanilla SWAP click: swaps a player-menu slot with a hotbar slot (button 0..8). */
    public static void swapMenuSlotWithHotbar(LocalPlayer player, int menuSlot, int hotbarSlot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleContainerInput(InventoryMenu.CONTAINER_ID, menuSlot, hotbarSlot, ContainerInput.SWAP, player);
        }
    }

    /** Shift-click (QUICK_MOVE) on a slot of the currently open container. */
    public static void quickMove(LocalPlayer player, int menuSlot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode != null && player.containerMenu != null) {
            minecraft.gameMode.handleContainerInput(player.containerMenu.containerId, menuSlot, 0, ContainerInput.QUICK_MOVE, player);
        }
    }

    public static int hotbarMenuSlot(int hotbarSlot) {
        return InventoryMenu.USE_ROW_SLOT_START + hotbarSlot;
    }

    public static int armorMenuSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> InventoryMenu.ARMOR_SLOT_START;
            case CHEST -> InventoryMenu.ARMOR_SLOT_START + 1;
            case LEGS -> InventoryMenu.ARMOR_SLOT_START + 2;
            case FEET -> InventoryMenu.ARMOR_SLOT_START + 3;
            default -> -1;
        };
    }
}
