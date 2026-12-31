package com.example.neurocanvas.module.cheat;

import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Shared targeting, aiming and inventory helpers for the cheat modules. */
public final class CheatUtil {
    private CheatUtil() { }

    public static double distanceToBox(Vec3d eye, Entity entity) {
        Box b = entity.getBoundingBox();
        double x = Math.max(b.minX, Math.min(eye.x, b.maxX));
        double y = Math.max(b.minY, Math.min(eye.y, b.maxY));
        double z = Math.max(b.minZ, Math.min(eye.z, b.maxZ));
        double dx = eye.x - x, dy = eye.y - y, dz = eye.z - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public static Vec3d aimPoint(Entity entity) {
        return entity.getBoundingBox().getCenter();
    }

    public static Vec3d aimPoint(Entity entity, String mode) {
        return switch (mode) {
            case "Глаза" -> entity.getEyePos();
            case "Ноги" -> entity.getPos();
            default -> entity.getBoundingBox().getCenter();
        };
    }

    public static boolean visible(MinecraftClient mc, ClientPlayerEntity player, Entity target, Vec3d eye, Vec3d point) {
        if (mc.world == null) {
            return true;
        }
        HitResult hit = mc.world.raycast(new RaycastContext(eye, point, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }

    public static double angle(float yawA, float pitchA, float yawB, float pitchB) {
        Vec3d a = Vec3d.fromPolar(pitchA, yawA);
        Vec3d b = Vec3d.fromPolar(pitchB, yawB);
        double dot = Math.max(-1.0, Math.min(1.0, a.dotProduct(b)));
        return Math.toDegrees(Math.acos(dot));
    }

    public static float yawTo(Vec3d eye, Vec3d point) {
        return (float) (Math.toDegrees(Math.atan2(point.z - eye.z, point.x - eye.x)) - 90.0);
    }

    public static float pitchTo(Vec3d eye, Vec3d point) {
        double dx = point.x - eye.x, dy = point.y - eye.y, dz = point.z - eye.z;
        return (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    public static boolean attackable(Entity entity, ClientPlayerEntity player, boolean players, boolean mobs, boolean ignoreInvisible) {
        if (entity == null || entity == player || entity.isRemoved() || !entity.isAlive()) {
            return false;
        }
        if (AntiBot.isFiltered(entity)) {
            return false;
        }
        if (ignoreInvisible && entity.isInvisible()) {
            return false;
        }
        if (!(entity instanceof LivingEntity)) {
            return false;
        }
        if (entity instanceof PlayerEntity other) {
            return players && !other.isSpectator();
        }
        return mobs;
    }

    public static Entity findBest(MinecraftClient mc, ClientPlayerEntity player, double range,
                                  boolean players, boolean mobs, boolean ignoreInvisible,
                                  String mode, double maxAngle) {
        if (mc.world == null) {
            return null;
        }
        Vec3d eye = player.getEyePos();
        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity entity : mc.world.getEntities()) {
            if (!attackable(entity, player, players, mobs, ignoreInvisible)) {
                continue;
            }
            double distance = distanceToBox(eye, entity);
            if (distance > range) {
                continue;
            }
            Vec3d point = aimPoint(entity);
            double angle = "По взгляду".equals(mode)
                    ? Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(
                            yawTo(eye, point) - player.getYaw()))
                    : 0.0;
            if ("По взгляду".equals(mode) && maxAngle > 0.0 && angle > maxAngle) {
                continue;
            }
            double score = switch (mode) {
                case "Меньше HP" -> ((LivingEntity) entity).getHealth();
                case "По взгляду" -> angle;
                default -> distance;
            };
            if (score < bestScore) {
                bestScore = score;
                best = entity;
            }
        }
        return best;
    }

    public static int findHotbar(ClientPlayerEntity player, Predicate<ItemStack> predicate) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!stack.isEmpty() && predicate.test(stack)) {
                return slot;
            }
        }
        return -1;
    }

    public static boolean selectHotbar(ClientPlayerEntity player, int slot) {
        if (slot < 0 || slot > 8) {
            return false;
        }
        if (player.getInventory().selectedSlot != slot) {
            player.getInventory().selectedSlot = slot;
            player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(slot));
        }
        return true;
    }

    /** Player-screen-handler slot id for an armor piece (5 helmet .. 8 boots). */
    public static int armorMenuSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 5;
            case CHEST -> 6;
            case LEGS -> 7;
            case FEET -> 8;
            default -> -1;
        };
    }
}
