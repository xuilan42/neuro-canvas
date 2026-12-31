package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places blocks around the player's feet (and head with SelfTrap) one per interval. */
public final class Surround extends Module {
    private final Setting delayMs;
    private final Setting selfTrap;

    private long nextActionMs;

    public Surround() {
        super("surround", "Surround", "Places obsidian around the player's feet and optionally the head.", Category.COMBAT);
        delayMs = add(Setting.number("Delay", 80.0, 50.0, 300.0));
        selfTrap = add(Setting.bool("SelfTrap", false));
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
        int blockSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() == Items.OBSIDIAN);
        if (blockSlot < 0) {
            blockSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() instanceof BlockItem);
        }
        if (blockSlot < 0) {
            return;
        }
        BlockPos base = player.blockPosition();
        List<BlockPos> targets = new ArrayList<>();
        targets.add(base.north());
        targets.add(base.south());
        targets.add(base.east());
        targets.add(base.west());
        if (selfTrap.bool()) {
            BlockPos head = base.above();
            targets.add(head.north());
            targets.add(head.south());
            targets.add(head.east());
            targets.add(head.west());
            targets.add(head.above());
        }
        for (BlockPos target : targets) {
            if (!minecraft.level.getBlockState(target).isAir()) {
                continue;
            }
            Direction face = Direction.UP;
            BlockPos support = target.below();
            if (minecraft.level.getBlockState(support).isAir()) {
                boolean found = false;
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    BlockPos candidate = target.relative(direction);
                    if (!minecraft.level.getBlockState(candidate).isAir()) {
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
            InventoryUtil.selectHotbarSlot(player, blockSlot);
            Vec3 hitVec = Vec3.atCenterOf(support).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            BlockHitResult hit = new BlockHitResult(hitVec, face, support.immutable(), false);
            minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            player.swing(InteractionHand.MAIN_HAND);
            nextActionMs = now + (long) delayMs.number();
            return;
        }
    }
}
