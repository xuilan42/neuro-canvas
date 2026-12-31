package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.fx.BoxBatch;
import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.RenderEnv;
import com.example.neurocanvas.module.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/** Highlights nearby ore blocks with world-space boxes, refreshed periodically. */
public final class OreESP extends Module {
    private final Setting range = add(Setting.number("Радиус", 8, 32, 16));
    private final Setting refresh = add(Setting.number("Обновление", 10, 120, 40));
    private final Setting diamond = add(Setting.bool("Алмаз", true));
    private final Setting ancientDebris = add(Setting.bool("Древние обломки", true));
    private final Setting emerald = add(Setting.bool("Изумруд", true));
    private final Setting gold = add(Setting.bool("Золото", true));
    private final Setting iron = add(Setting.bool("Железо", false));
    private final Setting redstone = add(Setting.bool("Редстоун", false));
    private final Setting lapis = add(Setting.bool("Лазурит", false));
    private final Setting copper = add(Setting.bool("Медь", false));
    private final Setting coal = add(Setting.bool("Уголь", false));
    private final Setting color = add(Setting.color("Цвет", 0.11));
    private final Setting width = add(Setting.number("Толщина линии", 1, 4, 1.5));

    private final List<BlockPos> matches = new ArrayList<>();
    private long lastScanTick = Long.MIN_VALUE;

    public OreESP() {
        super("OreESP", Category.VISUALS, "Подсвечивает руду рядом боксами", false);
        aiControllable = false;
        color.setArgb(0xFFFFC857);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            return;
        }
        long now = mc.world.getTime();
        if (lastScanTick == Long.MIN_VALUE || now - lastScanTick >= (long) refresh.value) {
            scan(mc);
            lastScanTick = now;
        }
    }

    @Override
    public void renderWorld(RenderEnv env) {
        if (!enabled || matches.isEmpty()) {
            return;
        }
        List<Box> boxes = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int argb = color.argb();
        for (BlockPos pos : matches) {
            boxes.add(new Box(pos));
            colors.add(argb);
        }
        BoxBatch.draw(env, boxes, colors, false, 0f, true, width.f(), false, null);
    }

    private void scan(MinecraftClient mc) {
        matches.clear();
        int radius = (int) range.value;
        int yRadius = Math.min(8, Math.max(2, radius / 2));
        BlockPos center = mc.player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -yRadius, -radius), center.add(radius, yRadius, radius))) {
            if (!mc.world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
                continue;
            }
            if (matches(mc.world.getBlockState(pos).getBlock())) {
                matches.add(pos.toImmutable());
            }
        }
    }

    private boolean matches(Block block) {
        if (diamond.on() && (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE)) return true;
        if (ancientDebris.on() && block == Blocks.ANCIENT_DEBRIS) return true;
        if (emerald.on() && (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE)) return true;
        if (gold.on() && (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE)) return true;
        if (iron.on() && (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE)) return true;
        if (redstone.on() && (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE)) return true;
        if (lapis.on() && (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE)) return true;
        if (copper.on() && (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE)) return true;
        return coal.on() && (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE);
    }
}
