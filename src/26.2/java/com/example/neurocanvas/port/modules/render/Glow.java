package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderWorldEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Pulsing coloured outlines around entities, acting as a through-walls glow/chams substitute. */
public final class Glow extends Module {
    private final Setting players;
    private final Setting mobs;
    private final Setting distance;
    private final Setting lineWidth;
    private final Setting color;
    private final Setting pulse;

    public Glow() {
        super("glow", "Glow", "Pulsing coloured outlines around entities through walls.", Category.VISUALS);
        players = add(Setting.bool("Players", true));
        mobs = add(Setting.bool("Mobs", false));
        distance = add(Setting.number("Distance", 64.0, 8.0, 256.0));
        lineWidth = add(Setting.number("LineWidth", 1.5, 1.0, 4.0));
        color = add(Setting.color("Color", 0xFF7CFFB2));
        pulse = add(Setting.bool("Pulse", true));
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
        int base = color.color();
        if (pulse.bool()) {
            float wave = (float) (0.65 + 0.35 * Math.sin(System.currentTimeMillis() / 280.0));
            int alpha = Math.max(0, Math.min(255, Math.round(((base >>> 24) & 0xFF) * wave)));
            base = (alpha << 24) | (base & 0x00FFFFFF);
        }
        float width = (float) lineWidth.number();
        float partialTick = event.partialTick();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == minecraft.player || entity.isRemoved() || !entity.isAlive()) {
                continue;
            }
            if (!(entity instanceof LivingEntity)) {
                continue;
            }
            if (entity instanceof Player player) {
                if (!players.bool() || player.isSpectator()) {
                    continue;
                }
            } else if (!mobs.bool()) {
                continue;
            }
            if (entity.distanceToSqr(camera) > maxSquared) {
                continue;
            }
            Vec3 delta = entity.getPosition(partialTick).subtract(entity.position());
            event.world().box(entity.getBoundingBox().move(delta.x, delta.y, delta.z), base, width);
        }
    }
}
