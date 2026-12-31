package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderWorldEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws world-space boxes around players, mobs and dropped items. */
public final class Esp extends Module {
    private final Setting players;
    private final Setting mobs;
    private final Setting items;
    private final Setting distance;
    private final Setting lineWidth;
    private final Setting color;
    private final Setting ignoreInvisible;

    public Esp() {
        super("esp", "ESP", "Draws boxes around players, mobs and dropped items.", Category.VISUALS);
        players = add(Setting.bool("Players", true));
        mobs = add(Setting.bool("Mobs", false));
        items = add(Setting.bool("Items", false));
        distance = add(Setting.number("Distance", 64.0, 8.0, 256.0));
        lineWidth = add(Setting.number("LineWidth", 1.5, 1.0, 4.0));
        color = add(Setting.color("Color", 0xFF79D9FF));
        ignoreInvisible = add(Setting.bool("IgnoreInvisible", false));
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
        Vec3 camera = event.context().levelState().cameraRenderState.pos;
        double maxSquared = distance.number() * distance.number();
        float width = (float) lineWidth.number();
        int argb = color.color();
        float partialTick = event.partialTick();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == minecraft.player || entity.isRemoved() || !entity.isAlive()) {
                continue;
            }
            if (ignoreInvisible.bool() && entity.isInvisible()) {
                continue;
            }
            if (!matches(entity)) {
                continue;
            }
            if (entity.distanceToSqr(camera) > maxSquared) {
                continue;
            }
            // Match the rendered entity position instead of lagging one tick behind.
            Vec3 delta = entity.getPosition(partialTick).subtract(entity.position());
            event.world().box(entity.getBoundingBox().move(delta.x, delta.y, delta.z), argb, width);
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
}
