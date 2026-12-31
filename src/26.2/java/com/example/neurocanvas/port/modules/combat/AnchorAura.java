package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places, charges and detonates respawn anchors near the player. */
public final class AnchorAura extends Module {
    private final Setting range;
    private final Setting delayMs;
    private final Setting onlyPlayers;

    private long nextActionMs;

    public AnchorAura() {
        super("anchoraura", "AnchorAura", "Places, charges and detonates respawn anchors near the player.", Category.COMBAT);
        range = add(Setting.number("Range", 4.5, 3.0, 6.0));
        delayMs = add(Setting.number("Delay", 250.0, 100.0, 800.0));
        onlyPlayers = add(Setting.bool("OnlyPlayers", true));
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
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        if (step(minecraft, player)) {
            nextActionMs = now + (long) delayMs.number();
        }
    }

    private boolean step(Minecraft minecraft, LocalPlayer player) {
        BlockPos center = player.blockPosition();
        int radius = (int) Math.ceil(range.number());
        int glowstoneSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() == Items.GLOWSTONE);

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -3, -radius), center.offset(radius, 3, radius))) {
            BlockState state = minecraft.level.getBlockState(pos);
            if (state.getBlock() != Blocks.RESPAWN_ANCHOR) {
                continue;
            }
            int charge = state.getValue(RespawnAnchorBlock.CHARGE);
            Vec3 anchorCenter = Vec3.atCenterOf(pos);
            if (charge == 0) {
                if (glowstoneSlot >= 0) {
                    InventoryUtil.selectHotbarSlot(player, glowstoneSlot);
                    useOn(minecraft, player, pos);
                    return true;
                }
                continue;
            }
            if (!onlyPlayers.bool() || hasTargetNear(minecraft, player, anchorCenter)) {
                int usedSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() != Items.GLOWSTONE);
                if (usedSlot >= 0) {
                    InventoryUtil.selectHotbarSlot(player, usedSlot);
                    useOn(minecraft, player, pos);
                    return true;
                }
            }
        }

        int anchorSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() == Items.RESPAWN_ANCHOR);
        if (anchorSlot < 0) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -3, -radius), center.offset(radius, 2, radius))) {
            BlockState state = minecraft.level.getBlockState(pos);
            if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) {
                continue;
            }
            BlockPos above = pos.above();
            if (!minecraft.level.getBlockState(above).isAir()) {
                continue;
            }
            if (eye.distanceTo(Vec3.atCenterOf(above)) > range.number()) {
                continue;
            }
            InventoryUtil.selectHotbarSlot(player, anchorSlot);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos.immutable(), false);
            minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            player.swing(InteractionHand.MAIN_HAND);
            return true;
        }
        return false;
    }

    private static void useOn(Minecraft minecraft, LocalPlayer player, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos.immutable(), false);
        minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
    }

    private boolean hasTargetNear(Minecraft minecraft, LocalPlayer player, Vec3 anchor) {
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == player || !(entity instanceof Player other) || other.isSpectator()) {
                continue;
            }
            if (other.position().distanceTo(anchor) <= 6.0) {
                return true;
            }
        }
        return false;
    }
}
