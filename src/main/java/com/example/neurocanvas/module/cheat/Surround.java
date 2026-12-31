package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Places blocks around the player's feet (and head with SelfTrap) one per interval. */
public final class Surround extends Module {
    private final Setting delay = add(Setting.number("Delay", 50, 300, 80));
    private final Setting selfTrap = add(Setting.bool("Self trap", false));

    private long nextActionMs;

    public Surround() {
        super("Surround", Category.COMBAT, "Places obsidian around the player's feet and optionally the head", false);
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
        int blockSlot = CheatUtil.findHotbar(p, stack -> stack.getItem() == Items.OBSIDIAN);
        if (blockSlot < 0) {
            blockSlot = CheatUtil.findHotbar(p, stack -> stack.getItem() instanceof BlockItem);
        }
        if (blockSlot < 0) {
            return;
        }
        BlockPos base = p.getBlockPos();
        List<BlockPos> targets = new ArrayList<>();
        targets.add(base.north());
        targets.add(base.south());
        targets.add(base.east());
        targets.add(base.west());
        if (selfTrap.on()) {
            BlockPos head = base.up();
            targets.add(head.north());
            targets.add(head.south());
            targets.add(head.east());
            targets.add(head.west());
            targets.add(head.up());
        }
        for (BlockPos target : targets) {
            if (!mc.world.getBlockState(target).isAir()) {
                continue;
            }
            Direction face = Direction.UP;
            BlockPos support = target.down();
            if (mc.world.getBlockState(support).isAir()) {
                boolean found = false;
                for (Direction direction : Direction.Type.HORIZONTAL) {
                    BlockPos candidate = target.offset(direction);
                    if (!mc.world.getBlockState(candidate).isAir()) {
                        support = candidate;
                        face = direction.getOpposite();
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    continue;
                }
            }
            CheatUtil.selectHotbar(p, blockSlot);
            Vec3d hitVec = Vec3d.ofCenter(support).add(face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
            mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, new BlockHitResult(hitVec, face, support.toImmutable(), false));
            p.swingHand(Hand.MAIN_HAND);
            nextActionMs = now + (long) delay.value;
            return;
        }
    }
}
