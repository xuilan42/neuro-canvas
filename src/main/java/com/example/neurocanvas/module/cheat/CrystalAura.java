package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.Blocks;

/** Places end crystals on obsidian/bedrock around the player and breaks crystals in range. */
public final class CrystalAura extends Module {
    private final Setting range = add(Setting.number("Радиус", 3.0, 6.0, 4.5));
    private final Setting place = add(Setting.bool("Ставить", true));
    private final Setting breakCrystals = add(Setting.bool("Ломать", true));
    private final Setting delay = add(Setting.number("Задержка", 50, 500, 150));
    private final Setting onlyPlayers = add(Setting.bool("Только по игрокам", true));

    private long nextActionMs;

    public CrystalAura() {
        super("CrystalAura", Category.COMBAT, "Ставит кристаллы Края на обсидиан/бедрок и взрывает их в радиусе", false);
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
        if (onlyPlayers.on() && !hasNearbyPlayer(mc, p)) {
            return;
        }
        if (breakCrystals.on() && breakCrystal(mc, p)) {
            nextActionMs = now + (long) delay.value;
            return;
        }
        if (place.on() && placeCrystal(mc, p)) {
            nextActionMs = now + (long) delay.value;
        }
    }

    private boolean hasNearbyPlayer(MinecraftClient mc, ClientPlayerEntity player) {
        double max = range.value + 2.0;
        for (Entity entity : mc.world.getEntities()) {
            if (entity != player && entity instanceof PlayerEntity other && !other.isSpectator()
                    && player.squaredDistanceTo(other) <= max * max) {
                return true;
            }
        }
        return false;
    }

    private boolean breakCrystal(MinecraftClient mc, ClientPlayerEntity player) {
        double max = range.value;
        Vec3d eye = player.getEyePos();
        for (EndCrystalEntity crystal : mc.world.getEntitiesByClass(EndCrystalEntity.class,
                player.getBoundingBox().expand(max), e -> true)) {
            if (eye.distanceTo(crystal.getPos()) <= max) {
                player.swingHand(Hand.MAIN_HAND);
                mc.interactionManager.attackEntity(player, crystal);
                return true;
            }
        }
        return false;
    }

    private boolean placeCrystal(MinecraftClient mc, ClientPlayerEntity player) {
        int slot = CheatUtil.findHotbar(player, stack -> stack.getItem() == Items.END_CRYSTAL);
        if (slot < 0) {
            return false;
        }
        BlockPos center = player.getBlockPos();
        int radius = (int) Math.ceil(range.value);
        Vec3d eye = player.getEyePos();
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -3, -radius), center.add(radius, 2, radius))) {
            var state = mc.world.getBlockState(pos);
            if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) {
                continue;
            }
            BlockPos above = pos.up();
            if (!mc.world.getBlockState(above).isAir()) {
                continue;
            }
            if (eye.distanceTo(Vec3d.ofCenter(above)) > range.value) {
                continue;
            }
            CheatUtil.selectHotbar(player, slot);
            mc.interactionManager.interactBlock(player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos.toImmutable(), false));
            player.swingHand(Hand.MAIN_HAND);
            return true;
        }
        return false;
    }
}
