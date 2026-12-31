package com.example.neurocanvas.port.modules.movement;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.InventoryUtil;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import java.util.concurrent.ThreadLocalRandom;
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

/** Places blocks below the player with legít/bypass modes, smooth silent rotation and humanized randomisation. */
public final class Scaffold extends Module {
    private final Setting mode;
    private final Setting delay;
    private final Setting delaySpread;
    private final Setting rotate;
    private final Setting rotSpeed;
    private final Setting rotSmoothness;
    private final Setting rotJitter;
    private final Setting rotSpread;
    private final Setting randomMoves;
    private final Setting randomPause;

    private long nextPlaceMs;
    private float silentYaw;
    private float silentPitch;
    private boolean rotInit;

    public Scaffold() {
        super("scaffold", "Scaffold", "Places blocks below the player with modes, bypasses, rotation and random movement.", Category.WORLD);
        mode = add(Setting.choice("Mode", "Normal", "Normal", "Legit", "Bypass", "Tower"));
        delay = add(Setting.number("Delay", 80.0, 50.0, 250.0));
        delaySpread = add(Setting.number("DelaySpread", 30.0, 0.0, 100.0));
        rotate = add(Setting.bool("Rotate", true));
        rotSpeed = add(Setting.number("RotSpeed", 30.0, 5.0, 90.0));
        rotSmoothness = add(Setting.number("RotSmoothness", 50.0, 0.0, 95.0));
        rotJitter = add(Setting.number("RotJitter", 0.15, 0.0, 1.0));
        rotSpread = add(Setting.number("RotSpeedSpread", 25.0, 0.0, 100.0));
        randomMoves = add(Setting.bool("RandomMoves", true));
        randomPause = add(Setting.number("RandomPause", 5.0, 0.0, 30.0));
    }

    @Override
    protected void onEnable() {
        listen(ClientTickEvent.class, this::tick);
    }

    @Override
    protected void onDisable() {
        nextPlaceMs = 0L;
        rotInit = false;
    }

    private void tick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.gameMode == null || minecraft.gui.screen() != null) {
            rotInit = false;
            return;
        }
        if (player.isSpectator() || !player.isAlive()) {
            rotInit = false;
            return;
        }
        String m = mode.choice();
        boolean legit = "Legit".equals(m);
        boolean bypass = "Bypass".equals(m);
        boolean towerMode = "Tower".equals(m);
        boolean jumpHeld = player.input.keyPresses.jump();
        BlockPos target = towerMode && jumpHeld ? player.blockPosition() : player.blockPosition().below();
        BlockState targetState = minecraft.level.getBlockState(target);
        if (!targetState.isAir() && !targetState.canBeReplaced()) {
            rotInit = false;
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
                rotInit = false;
                return;
            }
        }
        int blockSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() == Items.OBSIDIAN);
        if (blockSlot < 0) {
            blockSlot = InventoryUtil.findHotbarSlot(player, stack -> stack.getItem() instanceof BlockItem);
        }
        if (blockSlot < 0) {
            rotInit = false;
            return;
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        Vec3 eye = player.getEyePosition();
        Vec3 point = Vec3.atCenterOf(target);
        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        float wantYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float wantPitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        if (randomMoves.bool() && random.nextDouble() < 0.35) {
            wantYaw += (float) random.nextGaussian() * 1.2F;
            wantPitch = Math.max(-89.0F, Math.min(89.0F, wantPitch + (float) random.nextGaussian() * 0.8F));
        }

        boolean rot = rotate.bool();
        boolean sentRot = false;
        if (rot) {
            if (!rotInit) {
                silentYaw = player.getYRot();
                silentPitch = player.getXRot();
                rotInit = true;
            }
            float alpha = (float) (1.0 - rotSmoothness.number() / 100.0);
            double factor = 1.0 + (random.nextDouble() * 2.0 - 1.0) * (rotSpread.number() / 100.0);
            float maxStep = (float) Math.max(2.0, rotSpeed.number() * factor);
            if (legit) {
                maxStep *= 0.7F;
            }
            float dYaw = wrapDegrees(wantYaw - silentYaw);
            float dPitch = wantPitch - silentPitch;
            float stepYaw = clamp(dYaw * alpha, -maxStep, maxStep);
            float stepPitch = clamp(dPitch * alpha, -maxStep, maxStep);
            if (Math.abs(dYaw) > 0.01F) {
                stepYaw += (float) (random.nextGaussian() * rotJitter.number());
            }
            if (Math.abs(dPitch) > 0.01F) {
                stepPitch += (float) (random.nextGaussian() * rotJitter.number() * 0.6);
            }
            float nextYaw = silentYaw + stepYaw;
            float nextPitch = Math.max(-89.0F, Math.min(89.0F, silentPitch + stepPitch));
            boolean moved = Math.abs(nextYaw - silentYaw) > 0.001F || Math.abs(nextPitch - silentPitch) > 0.001F;
            silentYaw = nextYaw;
            silentPitch = nextPitch;
            if (moved) {
                player.connection.send(new ServerboundMovePlayerPacket.Rot(
                        silentYaw, silentPitch, player.onGround(), player.horizontalCollision));
                sentRot = true;
            }
        } else {
            rotInit = false;
        }

        long now = System.currentTimeMillis();
        if (now < nextPlaceMs) {
            return;
        }
        int pause = (int) randomPause.number() + (legit ? 6 : bypass ? 8 : 0);
        if (pause > 0 && random.nextDouble() * 100.0 < pause) {
            nextPlaceMs = now + 45L;
            return;
        }

        Vec3 hitVec = Vec3.atCenterOf(support).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        if (randomMoves.bool()) {
            hitVec = randomHitPoint(hitVec, face, random);
        }
        InventoryUtil.selectHotbarSlot(player, blockSlot);
        if (rot) {
            if (bypass) {
                // Bypass: a tiny off-angle packet first, then the real aim, then restore the camera rotation.
                player.connection.send(new ServerboundMovePlayerPacket.Rot(
                        silentYaw + (float) random.nextGaussian() * 1.5F,
                        Math.max(-89.0F, Math.min(89.0F, silentPitch + (float) random.nextGaussian() * 1.5F)),
                        player.onGround(), player.horizontalCollision));
            }
            if (!sentRot) {
                player.connection.send(new ServerboundMovePlayerPacket.Rot(
                        silentYaw, silentPitch, player.onGround(), player.horizontalCollision));
            }
        }
        minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(hitVec, face, support.immutable(), false));
        player.swing(InteractionHand.MAIN_HAND);
        if (rot && bypass) {
            player.connection.send(new ServerboundMovePlayerPacket.Rot(
                    player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision));
        }
        if (towerMode && jumpHeld) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, 0.42, v.z);
        }
        double spreadDelay = delaySpread.number() / 100.0;
        double baseDelay = delay.number() * (1.0 + (random.nextDouble() * 2.0 - 1.0) * spreadDelay);
        if (legit) {
            baseDelay = Math.max(110.0, baseDelay);
        }
        nextPlaceMs = now + Math.max(50L, Math.round(baseDelay));
    }

    private static Vec3 randomHitPoint(Vec3 center, Direction face, ThreadLocalRandom random) {
        double a = (random.nextDouble() - 0.5) * 0.4;
        double b = (random.nextDouble() - 0.5) * 0.4;
        if (face.getStepX() != 0) {
            return center.add(0.0, a, b);
        }
        if (face.getStepY() != 0) {
            return center.add(a, 0.0, b);
        }
        return center.add(a, b, 0.0);
    }

    private static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) wrapped -= 360.0F;
        if (wrapped < -180.0F) wrapped += 360.0F;
        return wrapped;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
