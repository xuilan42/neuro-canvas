package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderHudEvent;
import com.example.neurocanvas.port.core.event.RenderWorldEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Projects entity names, health and distance onto the HUD from the last camera snapshot. */
public final class NameTags extends Module {
    private final Setting players;
    private final Setting mobs;
    private final Setting distance;
    private final Setting showHealth;
    private final Setting showDistance;

    private CameraSnapshot camera;

    public NameTags() {
        super("nametags", "NameTags", "Projects entity names, health and distance onto the HUD.", Category.VISUALS);
        players = add(Setting.bool("Players", true));
        mobs = add(Setting.bool("Mobs", false));
        distance = add(Setting.number("Distance", 64.0, 8.0, 128.0));
        showHealth = add(Setting.bool("Health", true));
        showDistance = add(Setting.bool("DistanceText", true));
    }

    @Override
    protected void onEnable() {
        camera = null;
        listen(RenderWorldEvent.class, this::capture);
        listen(RenderHudEvent.class, this::render);
    }

    private void capture(RenderWorldEvent event) {
        CameraRenderState state = event.context().levelState().cameraRenderState;
        if (state.projectionMatrix == null || state.viewRotationMatrix == null) {
            return;
        }
        camera = new CameraSnapshot(state.pos, new Matrix4f(state.projectionMatrix), new Matrix4f(state.viewRotationMatrix));
    }

    private void render(RenderHudEvent event) {
        if (camera == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        GuiGraphicsExtractor graphics = event.graphics();
        Font font = minecraft.font;
        double maxDistance = distance.number();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == player || entity.isRemoved() || !entity.isAlive()) {
                continue;
            }
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            if (entity instanceof Player other) {
                if (!players.bool() || other.isSpectator()) {
                    continue;
                }
            } else if (!mobs.bool()) {
                continue;
            }
            double dist = player.distanceTo(entity);
            if (dist > maxDistance) {
                continue;
            }
            Vec3 head = entity.getPosition(1.0F).add(0.0, entity.getBbHeight() + 0.4, 0.0);
            Vector4f clip = new Vector4f(
                    (float) (head.x - camera.pos.x),
                    (float) (head.y - camera.pos.y),
                    (float) (head.z - camera.pos.z),
                    1.0F);
            clip.mul(camera.view);
            clip.mul(camera.projection);
            if (clip.w <= 0.01F) {
                continue;
            }
            float ndcX = clip.x / clip.w;
            float ndcY = clip.y / clip.w;
            float ndcZ = clip.z / clip.w;
            if (ndcZ < -1.0F || ndcZ > 1.0F) {
                continue;
            }
            int screenX = Math.round((ndcX * 0.5F + 0.5F) * graphics.guiWidth());
            int screenY = Math.round((1.0F - (ndcY * 0.5F + 0.5F)) * graphics.guiHeight());
            StringBuilder label = new StringBuilder(entity.getName().getString());
            if (showHealth.bool()) {
                label.append(' ').append(Math.round(living.getHealth())).append('/').append(Math.round(living.getMaxHealth()));
            }
            if (showDistance.bool()) {
                label.append(' ').append(Math.round(dist)).append('m');
            }
            String text = label.toString();
            graphics.text(font, text, screenX - font.width(text) / 2, screenY, 0xFFFFFFFF, true);
        }
    }

    private record CameraSnapshot(Vec3 pos, Matrix4f projection, Matrix4f view) {
    }
}
