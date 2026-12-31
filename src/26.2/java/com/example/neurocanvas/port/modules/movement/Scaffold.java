package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places blocks below the player while moving, with optional silent rotation and tower mode. */
public final class Scaffold extends Module {
    private final Setting delayMs;
    private final Setting rotate;
    private final Setting tower;

    private long nextPlaceMs;

    public Scaffold() {
        super("scaffold", "Scaffold", "Places blocks below the player while moving; Tower mode builds up while jumping.", Category.MOVEMENT);
        delayMs = add(Setting.number("Delay", 80.0, 50.0, 250.0));
        rotate = add(Setting.bool("Rotate", true));
        tower = add(Setting.bool("Tower", false));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        nextPlaceMs = 0L;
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
        if (now < nextPlaceMs) {
            return;
        }
        boolean jumpHeld = player.input.keyPresses.jump();
        BlockPos target = tower.bool() && jumpHeld ? player.blockPosition() : player.blockPosition().below();
        BlockState targetState = minecraft.level.getBlockState(target);
        if (!targetState.isAir() && !targetState.canBeReplaced()) {
            return;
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
                return;
            }
        }

        int blockSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() == Items.OBSIDIAN);
        if (blockSlot < 0) {
            blockSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() instanceof BlockItem);
        }
        if (blockSlot < 0) {
            return;
        }

        Vec3 hitVec = Vec3.atCenterOf(support).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(hitVec, face, support.immutable(), false);
        InventoryUtil.selectHotbarSlot(player, blockSlot);

        float savedYaw = player.getYRot();
        float savedPitch = player.getXRot();
        if (rotate.bool()) {
            Vec3 eye = player.getEyePosition();
            Vec3 point = Vec3.atCenterOf(target);
            double dx = point.x - eye.x;
            double dy = point.y - eye.y;
            double dz = point.z - eye.z;
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
            pitch = Math.max(-89.0F, Math.min(89.0F, pitch));
            player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, player.onGround(), player.horizontalCollision));
            player.setYRot(yaw);
            player.setXRot(pitch);
        }
        minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        if (rotate.bool()) {
            player.setYRot(savedYaw);
            player.setXRot(savedPitch);
        }
        if (tower.bool() && jumpHeld) {
            player.setDeltaMovement(player.getDeltaMovement().x, 0.42, player.getDeltaMovement().z);
        }
        nextPlaceMs = now + (long) delayMs.number();
    }
}
