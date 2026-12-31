package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;

/** Shows the contents of a held shulker box in the HUD. */
public final class ShulkerTooltip extends Module {
    private final Setting maxLines = add(Setting.number("Макс. строк", 1, 27, 9));
    private final Setting showTitle = add(Setting.bool("Показывать заголовок", true));

    public ShulkerTooltip() {
        super("ShulkerTooltip", Category.HUD, "Показывает содержимое шалкера в руке на HUD", false);
        aiControllable = false;
    }

    @Override
    public void renderHud(DrawContext ctx, MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (!enabled || p == null || mc.options.hudHidden) {
            return;
        }
        ItemStack held = p.getMainHandStack();
        if (!(held.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof ShulkerBoxBlock)) {
            return;
        }
        NbtCompound nbt = held.getSubNbt("BlockEntityTag");
        if (nbt == null) {
            return;
        }
        DefaultedList<ItemStack> items = DefaultedList.ofSize(27, ItemStack.EMPTY);
        Inventories.readNbt(nbt, items);
        List<String> lines = new ArrayList<>();
        int limit = (int) maxLines.value;
        for (ItemStack stack : items) {
            if (!stack.isEmpty() && lines.size() < limit) {
                lines.add(stack.getName().getString() + " x" + stack.getCount());
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        int lineHeight = mc.textRenderer.fontHeight + 2;
        int width = 0;
        if (showTitle.on()) {
            width = mc.textRenderer.getWidth(held.getName());
        }
        for (String line : lines) {
            width = Math.max(width, mc.textRenderer.getWidth(line));
        }
        int boxWidth = width + 18;
        int rows = lines.size() + (showTitle.on() ? 1 : 0);
        int boxHeight = rows * lineHeight + 12;
        int x = Math.max(8, ctx.getScaledWindowWidth() - boxWidth - 8);
        int y = Math.max(8, ctx.getScaledWindowHeight() - boxHeight - 8);
        ctx.fill(x, y, x + boxWidth, y + boxHeight, 0xDE10151F);
        ctx.drawBorder(x, y, boxWidth, boxHeight, 0xFF35445E);
        int textY = y + 6;
        if (showTitle.on()) {
            ctx.drawText(mc.textRenderer, held.getName(), x + 9, textY, 0xFF79D9FF, true);
            textY += lineHeight;
        }
        for (String line : lines) {
            ctx.drawText(mc.textRenderer, Text.literal(line), x + 9, textY, 0xFFFFFFFF, true);
            textY += lineHeight;
        }
    }
}
