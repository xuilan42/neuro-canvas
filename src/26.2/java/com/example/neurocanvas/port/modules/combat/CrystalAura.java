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
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places end crystals on obsidian/bedrock around the player and breaks crystals in range. */
public final class CrystalAura extends Module {
    private final Setting range;
    private final Setting place;
    private final Setting breakCrystals;
    private final Setting delayMs;
    private final Setting onlyPlayers;

    private long nextActionMs;

    public CrystalAura() {
        super("crystalaura", "CrystalAura", "Places end crystals on obsidian/bedrock around the player and breaks crystals in range.", Category.COMBAT);
        range = add(Setting.number("Range", 4.5, 3.0, 6.0));
        place = add(Setting.bool("Place", true));
        breakCrystals = add(Setting.bool("Break", true));
        delayMs = add(Setting.number("Delay", 150.0, 50.0, 500.0));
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
        if (onlyPlayers.bool() && !hasNearbyPlayer(minecraft, player)) {
            return;
        }
        if (breakCrystals.bool() && breakCrystal(minecraft, player)) {
            nextActionMs = now + (long) delayMs.number();
            return;
        }
        if (place.bool() && placeCrystal(minecraft, player)) {
            nextActionMs = now + (long) delayMs.number();
        }
    }

    private boolean hasNearbyPlayer(Minecraft minecraft, LocalPlayer player) {
        double max = range.number() + 2.0;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == player || !(entity instanceof Player other) || other.isSpectator()) {
                continue;
            }
            if (player.distanceToSqr(other) <= max * max) {
                return true;
            }
        }
        return false;
    }

    private boolean breakCrystal(Minecraft minecraft, LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        double max = range.number();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof EndCrystal crystal && eye.distanceTo(crystal.position()) <= max) {
                player.swing(InteractionHand.MAIN_HAND);
                minecraft.gameMode.attack(player, crystal);
                return true;
            }
        }
        return false;
    }

    private boolean placeCrystal(Minecraft minecraft, LocalPlayer player) {
        int crystalSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() == Items.END_CRYSTAL);
        if (crystalSlot < 0) {
            return false;
        }
        BlockPos center = player.blockPosition();
        int radius = (int) Math.ceil(range.number());
        Vec3 eye = player.getEyePosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -3, -radius), center.offset(radius, 2, radius))) {
            var state = minecraft.level.getBlockState(pos);
            if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) {
                continue;
            }
            BlockPos above = pos.above();
            if (!minecraft.level.getBlockState(above).isAir()) {
                continue;
            }
            Vec3 target = Vec3.atCenterOf(above);
            if (eye.distanceTo(target) > range.number()) {
                continue;
            }
            InventoryUtil.selectHotbarSlot(player, crystalSlot);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos.immutable(), false);
            minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            player.swing(InteractionHand.MAIN_HAND);
            return true;
        }
        return false;
    }
}
