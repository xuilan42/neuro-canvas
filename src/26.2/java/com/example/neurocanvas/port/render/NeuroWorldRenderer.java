package com.example.neurocanvas.port.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Basic 26.2 submit-node renderer for line-based world overlays. */
public final class NeuroWorldRenderer {
    private final List<Line> lines = new ArrayList<>();

    public void clear() {
        lines.clear();
    }

    public void line(Vec3 from, Vec3 to, int argb, float width) {
        lines.add(new Line(from, to, argb, Math.max(1f, width)));
    }

    public void box(AABB box, int argb, float width) {
        double x0 = box.minX, y0 = box.minY, z0 = box.minZ;
        double x1 = box.maxX, y1 = box.maxY, z1 = box.maxZ;
        line(new Vec3(x0, y0, z0), new Vec3(x1, y0, z0), argb, width);
        line(new Vec3(x1, y0, z0), new Vec3(x1, y0, z1), argb, width);
        line(new Vec3(x1, y0, z1), new Vec3(x0, y0, z1), argb, width);
        line(new Vec3(x0, y0, z1), new Vec3(x0, y0, z0), argb, width);
        line(new Vec3(x0, y1, z0), new Vec3(x1, y1, z0), argb, width);
        line(new Vec3(x1, y1, z0), new Vec3(x1, y1, z1), argb, width);
        line(new Vec3(x1, y1, z1), new Vec3(x0, y1, z1), argb, width);
        line(new Vec3(x0, y1, z1), new Vec3(x0, y1, z0), argb, width);
        line(new Vec3(x0, y0, z0), new Vec3(x0, y1, z0), argb, width);
        line(new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), argb, width);
        line(new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), argb, width);
        line(new Vec3(x0, y0, z1), new Vec3(x0, y1, z1), argb, width);
    }

    public void submit(LevelRenderContext context) {
        if (lines.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 camera = minecraft.gameRenderer.mainCamera().position();
        PoseStack poses = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();
        List<Line> snapshot = List.copyOf(lines);
        collector.submitCustomGeometry(poses, RenderTypes.linesTranslucent(), (pose, vertices) -> {
            for (Line line : snapshot) {
                emit(vertices, pose, camera, line);
            }
        });
        lines.clear();
    }

    private static void emit(VertexConsumer vertices, PoseStack.Pose pose, Vec3 camera, Line line) {
        Vec3 from = line.from.subtract(camera);
        Vec3 to = line.to.subtract(camera);
        Vec3 normal = to.subtract(from).normalize();
        int alpha = line.argb >>> 24;
        int red = line.argb >> 16 & 0xFF;
        int green = line.argb >> 8 & 0xFF;
        int blue = line.argb & 0xFF;
        vertices.addVertex(pose, (float) from.x, (float) from.y, (float) from.z)
                .setColor(red, green, blue, alpha)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z)
                .setLineWidth(line.width);
        vertices.addVertex(pose, (float) to.x, (float) to.y, (float) to.z)
                .setColor(red, green, blue, alpha)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z)
                .setLineWidth(line.width);
    }

    private record Line(Vec3 from, Vec3 to, int argb, float width) { }
}
