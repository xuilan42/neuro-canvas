package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Places blocks below the player with legít/bypass modes, smooth silent rotation and humanized randomisation. */
public final class Scaffold extends Module {
    private final Setting mode = add(Setting.choice("Режим", 0, "Обычный", "Легит", "Обход", "Башня"));
    private final Setting delay = add(Setting.number("Задержка", 50, 250, 80));
    private final Setting delaySpread = add(Setting.number("Разброс задержки", 0, 100, 30));
    private final Setting rotate = add(Setting.bool("Ротация", true));
    private final Setting rotSpeed = add(Setting.number("Скорость поворота", 5, 90, 30));
    private final Setting rotSmoothness = add(Setting.number("Плавность поворота", 0, 95, 50));
    private final Setting rotJitter = add(Setting.number("Дрожание", 0, 1, 0.15));
    private final Setting rotSpread = add(Setting.number("Разброс скорости", 0, 100, 25));
    private final Setting randomMoves = add(Setting.bool("Случайные движения", true));
    private final Setting randomPause = add(Setting.number("Случайные паузы", 0, 30, 5));

    private long nextPlaceMs;
    private float silentYaw;
    private float silentPitch;
    private float previousSilentYaw;
    private float previousSilentPitch;
    private ClientPlayerEntity rotationPlayer;
    private boolean rotInit;

    public Scaffold() {
        super("Scaffold", Category.MISC, "Ставит блоки под игрока с режимами, обходами, ротацией и случайными движениями", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (!enabled || mc.player != rotationPlayer || mc.world == null) {
            rotInit = false;
            rotationPlayer = mc.player;
        }
        if (!enabled) {
            nextPlaceMs = 0L;
        }
    }

    /** Local third-person model pose only; never writes the player's camera or position. */
    public boolean hasRenderRotation(ClientPlayerEntity player) {
        return enabled && rotate.on() && rotInit && rotationPlayer == player
                && player.isAlive() && !player.hasVehicle();
    }

    public float renderYaw(ClientPlayerEntity player, float tickDelta) {
        return MathHelper.lerpAngleDegrees(tickDelta, previousSilentYaw, silentYaw);
    }

    public float renderPitch(ClientPlayerEntity player, float tickDelta) {
        return MathHelper.lerp(tickDelta, previousSilentPitch, silentPitch);
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null
                || p.isSpectator() || !p.isAlive()) {
            rotInit = false;
            return;
        }
        String m = mode.option();
        boolean legit = "Легит".equals(m);
        boolean bypass = "Обход".equals(m);
        boolean towerMode = "Башня".equals(m);
        boolean jumpHeld = p.input.jumping;
        BlockPos target = towerMode && jumpHeld ? p.getBlockPos() : p.getBlockPos().down();
        BlockState targetState = mc.world.getBlockState(target);
        if (!targetState.isAir() && !(targetState.getBlock() instanceof net.minecraft.block.PlantBlock)) {
            rotInit = false;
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
                rotInit = false;
                return;
            }
        }
        int blockSlot = CheatUtil.findHotbar(p, stack -> stack.getItem() == Items.OBSIDIAN);
        if (blockSlot < 0) {
            blockSlot = CheatUtil.findHotbar(p, stack -> stack.getItem() instanceof BlockItem);
        }
        if (blockSlot < 0) {
            rotInit = false;
            return;
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        Vec3d eye = p.getEyePos();
        Vec3d point = Vec3d.ofCenter(target);
        float wantYaw = CheatUtil.yawTo(eye, point);
        float wantPitch = CheatUtil.pitchTo(eye, point);
        if (randomMoves.on() && random.nextDouble() < 0.35) {
            wantYaw += (float) random.nextGaussian() * 1.2f;
            wantPitch = MathHelper.clamp(wantPitch + (float) random.nextGaussian() * 0.8f, -89f, 89f);
        }

        boolean rot = rotate.on();
        boolean sentRot = false;
        if (rot) {
            if (!rotInit) {
                silentYaw = p.getYaw();
                silentPitch = p.getPitch();
                previousSilentYaw = silentYaw;
                previousSilentPitch = silentPitch;
                rotInit = true;
            }
            float alpha = (float) (1.0 - rotSmoothness.value / 100.0);
            double factor = 1.0 + (random.nextDouble() * 2.0 - 1.0) * (rotSpread.value / 100.0);
            float maxStep = (float) Math.max(2.0, rotSpeed.f() * factor);
            if (legit) {
                maxStep *= 0.7f;
            }
            float dYaw = MathHelper.wrapDegrees(wantYaw - silentYaw);
            float dPitch = wantPitch - silentPitch;
            float stepYaw = MathHelper.clamp(dYaw * alpha, -maxStep, maxStep);
            float stepPitch = MathHelper.clamp(dPitch * alpha, -maxStep, maxStep);
            if (Math.abs(dYaw) > 0.01f) {
                stepYaw += (float) (random.nextGaussian() * rotJitter.value);
            }
            if (Math.abs(dPitch) > 0.01f) {
                stepPitch += (float) (random.nextGaussian() * rotJitter.value * 0.6);
            }
            float nextYaw = silentYaw + stepYaw;
            float nextPitch = MathHelper.clamp(silentPitch + stepPitch, -89f, 89f);
            boolean moved = Math.abs(nextYaw - silentYaw) > 0.001f || Math.abs(nextPitch - silentPitch) > 0.001f;
            previousSilentYaw = silentYaw;
            previousSilentPitch = silentPitch;
            silentYaw = nextYaw;
            silentPitch = nextPitch;
            if (moved) {
                p.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(silentYaw, silentPitch, p.isOnGround()));
                sentRot = true;
            }
        } else {
            rotInit = false;
        }

        long now = System.currentTimeMillis();
        if (now < nextPlaceMs) {
            return;
        }
        int pause = (int) randomPause.value + (legit ? 6 : bypass ? 8 : 0);
        if (pause > 0 && random.nextDouble() * 100.0 < pause) {
            nextPlaceMs = now + 45L;
            return;
        }

        Vec3d hitVec = Vec3d.ofCenter(support)
                .add(face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
        if (randomMoves.on()) {
            hitVec = randomHitPoint(hitVec, face, random);
        }
        CheatUtil.selectHotbar(p, blockSlot);
        if (rot) {
            if (bypass) {
                // Bypass: a tiny off-angle packet first, then the real aim, then restore the camera rotation.
                p.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                        silentYaw + (float) random.nextGaussian() * 1.5f,
                        MathHelper.clamp(silentPitch + (float) random.nextGaussian() * 1.5f, -89f, 89f),
                        p.isOnGround()));
            }
            if (!sentRot) {
                p.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(silentYaw, silentPitch, p.isOnGround()));
            }
        }
        mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, new BlockHitResult(hitVec, face, support.toImmutable(), false));
        p.swingHand(Hand.MAIN_HAND);
        if (rot && bypass) {
            p.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(p.getYaw(), p.getPitch(), p.isOnGround()));
        }
        if (towerMode && jumpHeld) {
            Vec3d v = p.getVelocity();
            p.setVelocity(v.x, 0.42, v.z);
            p.velocityModified = true;
        }
        double spreadDelay = delaySpread.value / 100.0;
        double baseDelay = delay.value * (1.0 + (random.nextDouble() * 2.0 - 1.0) * spreadDelay);
        if (legit) {
            baseDelay = Math.max(110.0, baseDelay);
        }
        nextPlaceMs = now + Math.max(50L, Math.round(baseDelay));
    }

    private static Vec3d randomHitPoint(Vec3d center, Direction face, ThreadLocalRandom random) {
        double a = (random.nextDouble() - 0.5) * 0.4;
        double b = (random.nextDouble() - 0.5) * 0.4;
        if (face.getOffsetX() != 0) {
            return center.add(0, a, b);
        }
        if (face.getOffsetY() != 0) {
            return center.add(a, 0, b);
        }
        return center.add(a, b, 0);
    }
}
