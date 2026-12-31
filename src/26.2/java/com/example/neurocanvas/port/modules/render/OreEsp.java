package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.RenderWorldEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Highlights nearby ore blocks with world-space boxes, refreshed periodically. */
public final class OreEsp extends Module {
    private final Setting range;
    private final Setting refresh;
    private final Setting diamond;
    private final Setting ancientDebris;
    private final Setting emerald;
    private final Setting gold;
    private final Setting iron;
    private final Setting redstone;
    private final Setting lapis;
    private final Setting copper;
    private final Setting coal;
    private final Setting tracers;
    private final Setting color;
    private final Setting lineWidth;

    private final List<BlockPos> matches = new ArrayList<>();
    private long lastScanTick = Long.MIN_VALUE;

    public OreEsp() {
        super("oreesp", "OreESP", "Highlights nearby ore blocks with boxes and optional tracers.", Category.VISUALS);
        range = add(Setting.number("Range", 16.0, 8.0, 32.0));
        refresh = add(Setting.number("Refresh", 40.0, 10.0, 120.0));
        diamond = add(Setting.bool("Diamond", true));
        ancientDebris = add(Setting.bool("AncientDebris", true));
        emerald = add(Setting.bool("Emerald", true));
        gold = add(Setting.bool("Gold", true));
        iron = add(Setting.bool("Iron", false));
        redstone = add(Setting.bool("Redstone", false));
        lapis = add(Setting.bool("Lapis", false));
        copper = add(Setting.bool("Copper", false));
        coal = add(Setting.bool("Coal", false));
        tracers = add(Setting.bool("Tracers", false));
        color = add(Setting.color("Color", 0xFFFFC857));
        lineWidth = add(Setting.number("LineWidth", 1.5, 1.0, 4.0));
    }

    @Override
    protected void onEnable() {
        lastScanTick = Long.MIN_VALUE;
        matches.clear();
        listen(RenderWorldEvent.class, this::render);
    }

    @Override
    protected void onDisable() {
        matches.clear();
    }

    private void render(RenderWorldEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        long now = minecraft.level.getGameTime();
        if (lastScanTick == Long.MIN_VALUE || now - lastScanTick >= (long) refresh.number()) {
            scan(minecraft);
            lastScanTick = now;
        }
        if (matches.isEmpty()) {
            return;
        }
        int argb = color.color();
        float width = (float) lineWidth.number();
        Vec3 start = null;
        if (tracers.bool()) {
            CameraRenderState camera = event.context().levelState().cameraRenderState;
            double yaw = Math.toRadians(camera.yRot);
            double pitch = Math.toRadians(camera.xRot);
            Vec3 look = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
            start = camera.pos.add(look.scale(0.5));
        }
        for (BlockPos pos : matches) {
            event.world().box(new AABB(pos), argb, width);
            if (start != null) {
                event.world().line(start, Vec3.atCenterOf(pos), argb, 1.0F);
            }
        }
    }

    private void scan(Minecraft minecraft) {
        matches.clear();
        int radius = (int) range.number();
        int yRadius = Math.min(8, Math.max(2, radius / 2));
        BlockPos center = minecraft.player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -yRadius, -radius), center.offset(radius, yRadius, radius))) {
            if (!minecraft.level.isLoaded(pos)) {
                continue;
            }
            if (matches(minecraft.level.getBlockState(pos).getBlock())) {
                matches.add(pos.immutable());
            }
        }
    }

    private boolean matches(Block block) {
        if (diamond.bool() && (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE)) {
            return true;
        }
        if (ancientDebris.bool() && block == Blocks.ANCIENT_DEBRIS) {
            return true;
        }
        if (emerald.bool() && (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE)) {
            return true;
        }
        if (gold.bool() && (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE)) {
            return true;
        }
        if (iron.bool() && (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE)) {
            return true;
        }
        if (redstone.bool() && (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE)) {
            return true;
        }
        if (lapis.bool() && (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE)) {
            return true;
        }
        if (copper.bool() && (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE)) {
            return true;
        }
        return coal.bool() && (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE);
    }
}
