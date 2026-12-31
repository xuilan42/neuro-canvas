package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderWorldEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Lines from the camera to nearby entities. */
public final class Tracers extends Module {
    private final Setting players;
    private final Setting mobs;
    private final Setting items;
    private final Setting distance;
    private final Setting lineWidth;
    private final Setting color;
    private final Setting target;

    public Tracers() {
        super("tracers", "Tracers", "Draws lines from the crosshair towards tracked entities.", Category.VISUALS);
        players = add(Setting.bool("Players", true));
        mobs = add(Setting.bool("Mobs", false));
        items = add(Setting.bool("Items", false));
        distance = add(Setting.number("Distance", 64.0, 8.0, 256.0));
        lineWidth = add(Setting.number("LineWidth", 1.0, 1.0, 4.0));
        color = add(Setting.color("Color", 0xFF9AE6FF));
        target = add(Setting.choice("Target", "Eyes", "Eyes", "Feet"));
    }

    @Override
    protected void onEnable() {
        listen(RenderWorldEvent.class, this::render);
    }

    private void render(RenderWorldEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        CameraRenderState camera = event.context().levelState().cameraRenderState;
        Vec3 start = camera.pos.add(lookVector(camera.yRot, camera.xRot).scale(0.5));
        double maxSquared = distance.number() * distance.number();
        float width = (float) lineWidth.number();
        int argb = color.color();
        boolean eyes = "Eyes".equals(target.choice());
        float partialTick = event.partialTick();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == minecraft.player || entity.isRemoved() || !entity.isAlive()) {
                continue;
            }
            if (!matches(entity)) {
                continue;
            }
            if (entity.distanceToSqr(camera.pos) > maxSquared) {
                continue;
            }
            Vec3 interpolated = entity.getPosition(partialTick);
            Vec3 delta = interpolated.subtract(entity.position());
            Vec3 end = eyes ? entity.getEyePosition().add(delta) : interpolated;
            event.world().line(start, end, argb, width);
        }
    }

    private boolean matches(Entity entity) {
        if (entity instanceof Player player) {
            return players.bool() && !player.isSpectator();
        }
        if (entity instanceof LivingEntity) {
            return mobs.bool();
        }
        if (entity instanceof ItemEntity) {
            return items.bool();
        }
        return false;
    }

    private static Vec3 lookVector(float yawDegrees, float pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        double x = -Math.sin(yaw) * Math.cos(pitch);
        double y = -Math.sin(pitch);
        double z = Math.cos(yaw) * Math.cos(pitch);
        return new Vec3(x, y, z);
    }
}
