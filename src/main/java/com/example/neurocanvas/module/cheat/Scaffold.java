package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Places blocks below the player while moving, with optional rotation and tower mode. */
public final class Scaffold extends Module {
    private final Setting delay = add(Setting.number("Delay", 50, 250, 80));
    private final Setting rotate = add(Setting.bool("Rotate", true));
    private final Setting tower = add(Setting.bool("Tower", false));

    private long nextPlaceMs;

    public Scaffold() {
        super("Scaffold", Category.MISC, "Places blocks below the player while moving; Tower mode builds up while jumping", false);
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
        if (now < nextPlaceMs) {
            return;
        }
        boolean jumpHeld = p.input.jumping;
        BlockPos target = tower.on() && jumpHeld ? p.getBlockPos() : p.getBlockPos().down();
        BlockState targetState = mc.world.getBlockState(target);
        if (!targetState.isAir() && !(targetState.getBlock() instanceof net.minecraft.block.PlantBlock)) {
            return;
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
                return;
            }
        }
        int blockSlot = CheatUtil.findHotbar(p, stack -> stack.getItem() == Items.OBSIDIAN);
        if (blockSlot < 0) {
            blockSlot = CheatUtil.findHotbar(p, stack -> stack.getItem() instanceof BlockItem);
        }
        if (blockSlot < 0) {
            return;
        }
        Vec3d hitVec = Vec3d.ofCenter(support).add(face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(hitVec, face, support.toImmutable(), false);
        CheatUtil.selectHotbar(p, blockSlot);
        float savedYaw = p.getYaw();
        float savedPitch = p.getPitch();
        if (rotate.on()) {
            Vec3d eye = p.getEyePos();
            Vec3d point = Vec3d.ofCenter(target);
            float yaw = CheatUtil.yawTo(eye, point);
            float pitch = Math.max(-89f, Math.min(89f, CheatUtil.pitchTo(eye, point)));
            p.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(yaw, pitch, p.isOnGround()));
            p.setYaw(yaw);
            p.setPitch(pitch);
        }
        mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, hit);
        p.swingHand(Hand.MAIN_HAND);
        if (rotate.on()) {
            p.setYaw(savedYaw);
            p.setPitch(savedPitch);
        }
        if (tower.on() && jumpHeld) {
            Vec3d v = p.getVelocity();
            p.setVelocity(v.x, 0.42, v.z);
            p.velocityModified = true;
        }
        nextPlaceMs = now + (long) delay.value;
    }
}
