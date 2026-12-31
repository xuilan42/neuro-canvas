package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Places, charges and detonates respawn anchors near the player. */
public final class AnchorAura extends Module {
    private final Setting range = add(Setting.number("Range", 3.0, 6.0, 4.5));
    private final Setting delay = add(Setting.number("Delay", 100, 800, 250));
    private final Setting onlyPlayers = add(Setting.bool("Only players", true));

    private long nextActionMs;

    public AnchorAura() {
        super("AnchorAura", Category.COMBAT, "Places, charges and detonates respawn anchors near the player", false);
        aiControllable = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null
                || p.isSpectator() || !p.isAlive()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextActionMs) {
            return;
        }
        if (step(mc, p)) {
            nextActionMs = now + (long) delay.value;
        }
    }

    private boolean step(MinecraftClient mc, ClientPlayerEntity player) {
        BlockPos center = player.getBlockPos();
        int radius = (int) Math.ceil(range.value);
        int glowstoneSlot = CheatUtil.findHotbar(player, stack -> stack.getItem() == Items.GLOWSTONE);
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -3, -radius), center.add(radius, 3, radius))) {
            BlockState state = mc.world.getBlockState(pos);
            if (state.getBlock() != Blocks.RESPAWN_ANCHOR) {
                continue;
            }
            int charge = state.get(RespawnAnchorBlock.CHARGES);
            if (charge == 0) {
                if (glowstoneSlot >= 0) {
                    CheatUtil.selectHotbar(player, glowstoneSlot);
                    useOn(mc, player, pos);
                    return true;
                }
                continue;
            }
            if (!onlyPlayers.on() || hasTargetNear(mc, player, Vec3d.ofCenter(pos))) {
                int usedSlot = CheatUtil.findHotbar(player, stack -> stack.getItem() != Items.GLOWSTONE);
                if (usedSlot >= 0) {
                    CheatUtil.selectHotbar(player, usedSlot);
                    useOn(mc, player, pos);
                    return true;
                }
            }
        }
        int anchorSlot = CheatUtil.findHotbar(player, stack -> stack.getItem() == Items.RESPAWN_ANCHOR);
        if (anchorSlot < 0) {
            return false;
        }
        Vec3d eye = player.getEyePos();
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -3, -radius), center.add(radius, 2, radius))) {
            BlockState state = mc.world.getBlockState(pos);
            if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) {
                continue;
            }
            BlockPos above = pos.up();
            if (!mc.world.getBlockState(above).isAir() || eye.distanceTo(Vec3d.ofCenter(above)) > range.value) {
                continue;
            }
            CheatUtil.selectHotbar(player, anchorSlot);
            mc.interactionManager.interactBlock(player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos.toImmutable(), false));
            player.swingHand(Hand.MAIN_HAND);
            return true;
        }
        return false;
    }

    private static void useOn(MinecraftClient mc, ClientPlayerEntity player, BlockPos pos) {
        mc.interactionManager.interactBlock(player, Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos.toImmutable(), false));
        player.swingHand(Hand.MAIN_HAND);
    }

    private boolean hasTargetNear(MinecraftClient mc, ClientPlayerEntity player, Vec3d anchor) {
        for (Entity entity : mc.world.getEntities()) {
            if (entity != player && entity instanceof PlayerEntity other && !other.isSpectator()
                    && other.getPos().distanceTo(anchor) <= 6.0) {
                return true;
            }
        }
        return false;
    }
}
