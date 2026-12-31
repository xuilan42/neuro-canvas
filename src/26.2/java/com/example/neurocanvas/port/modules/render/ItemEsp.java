package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderWorldEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/** Draws boxes around dropped items and projectiles. */
public final class ItemEsp extends Module {
    private final Setting items;
    private final Setting projectiles;
    private final Setting distance;
    private final Setting lineWidth;
    private final Setting color;

    public ItemEsp() {
        super("itemesp", "ItemESP", "Draws boxes around dropped items and projectiles.", Category.VISUALS);
        items = add(Setting.bool("Items", true));
        projectiles = add(Setting.bool("Projectiles", true));
        distance = add(Setting.number("Distance", 48.0, 8.0, 128.0));
        lineWidth = add(Setting.number("LineWidth", 1.5, 1.0, 4.0));
        color = add(Setting.color("Color", 0xFFB18CFF));
    }

    @Override
    protected void onEnable() {
        listen(RenderWorldEvent.class, this::render);
    }

    private void render(RenderWorldEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        Vec3 camera = event.context().levelState().cameraRenderState.pos;
        double maxSquared = distance.number() * distance.number();
        float width = (float) lineWidth.number();
        int argb = color.color();
        float partialTick = event.partialTick();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == minecraft.player || entity.isRemoved()) {
                continue;
            }
            boolean item = entity instanceof ItemEntity;
            boolean projectile = !item && isProjectile(entity);
            if ((!item || !items.bool()) && (!projectile || !projectiles.bool())) {
                continue;
            }
            if (entity.distanceToSqr(camera) > maxSquared) {
                continue;
            }
            Vec3 delta = entity.getPosition(partialTick).subtract(entity.position());
            event.world().box(entity.getBoundingBox().move(delta.x, delta.y, delta.z), argb, width);
        }
    }

    private static boolean isProjectile(Entity entity) {
        String name = entity.getClass().getSimpleName();
        return name.contains("Arrow") || name.contains("Enderpearl") || name.contains("Potion")
                || name.contains("Fireball") || name.contains("Trident") || name.contains("Snowball");
    }
}
