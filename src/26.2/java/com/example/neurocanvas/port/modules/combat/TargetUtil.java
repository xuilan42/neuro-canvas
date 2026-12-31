package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.RotationController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Shared target filtering, scoring and aim math for combat modules. */
public final class TargetUtil {
    private TargetUtil() {
    }

    public static boolean isAttackable(Entity entity, LocalPlayer player, boolean includePlayers, boolean includeMobs, boolean ignoreInvisible) {
        if (entity == null || entity == player || entity.isRemoved() || !entity.isAlive()) {
            return false;
        }
        if (AntiBot.shouldFilter(entity)) {
            return false;
        }
        if (ignoreInvisible && entity.isInvisible()) {
            return false;
        }
        if (!(entity instanceof LivingEntity living) || living.isDeadOrDying()) {
            return false;
        }
        if (entity instanceof Player other) {
            return includePlayers && !other.isSpectator();
        }
        return includeMobs;
    }

    public static double distanceToBox(Vec3 eye, Entity entity) {
        return Math.sqrt(entity.getBoundingBox().distanceToSqr(eye));
    }

    public static Vec3 aimPoint(Entity entity, float partialTick) {
        Vec3 delta = entity.getPosition(partialTick).subtract(entity.position());
        return entity.getBoundingBox().getCenter().add(delta);
    }

    public static float yawTo(Vec3 eye, Vec3 point) {
        return (float) (Math.toDegrees(Math.atan2(point.z - eye.z, point.x - eye.x)) - 90.0);
    }

    public static float pitchTo(Vec3 eye, Vec3 point) {
        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        return (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));
    }

    /**
     * Finds the best attackable entity inside the range. {@code mode} is one of
     * {@code Nearest}, {@code LowestHealth} or {@code Looking}; {@code maxAngle} (degrees, &lt;= 0
     * disables the cone) limits how far from the current view direction a target may be.
     */
    public static Entity findBest(
            Minecraft minecraft,
            LocalPlayer player,
            double range,
            boolean includePlayers,
            boolean includeMobs,
            boolean ignoreInvisible,
            String mode,
            double maxAngle) {
        if (minecraft.level == null) {
            return null;
        }
        Vec3 eye = player.getEyePosition();
        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!isAttackable(entity, player, includePlayers, includeMobs, ignoreInvisible)) {
                continue;
            }
            double distance = distanceToBox(eye, entity);
            if (distance > range) {
                continue;
            }
            Vec3 point = aimPoint(entity, 1.0F);
            double angle = "Looking".equals(mode)
                    ? RotationController.angularDistance(
                            player.getYRot(), player.getXRot(), yawTo(eye, point), pitchTo(eye, point))
                    : 0.0;
            if ("Looking".equals(mode) && maxAngle > 0.0 && angle > maxAngle) {
                continue;
            }
            double score = switch (mode) {
                case "LowestHealth" -> ((LivingEntity) entity).getHealth();
                case "Looking" -> angle;
                default -> distance;
            };
            if (score < bestScore) {
                bestScore = score;
                best = entity;
            }
        }
        return best;
    }
}
