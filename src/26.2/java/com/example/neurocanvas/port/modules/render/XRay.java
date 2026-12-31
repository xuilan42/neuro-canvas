package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Hides all blocks except the selected ores by overriding block face rendering. */
public final class XRay extends Module {
    private static volatile XRay active;

    private final Setting diamond;
    private final Setting ancientDebris;
    private final Setting emerald;
    private final Setting gold;
    private final Setting iron;
    private final Setting redstone;
    private final Setting lapis;
    private final Setting copper;
    private final Setting coal;

    public XRay() {
        super("xray", "XRay", "Hides all blocks except the selected ores.", Category.VISUALS);
        diamond = add(Setting.bool("Diamond", true));
        ancientDebris = add(Setting.bool("AncientDebris", true));
        emerald = add(Setting.bool("Emerald", true));
        gold = add(Setting.bool("Gold", true));
        iron = add(Setting.bool("Iron", false));
        redstone = add(Setting.bool("Redstone", false));
        lapis = add(Setting.bool("Lapis", false));
        copper = add(Setting.bool("Copper", false));
        coal = add(Setting.bool("Coal", false));
    }

    @Override
    protected void onEnable() {
        active = this;
        rebuildChunks();
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
        rebuildChunks();
    }

    public static boolean isActive() {
        XRay module = active;
        return module != null && module.enabled();
    }

    public static boolean isVisible(Block block) {
        XRay module = active;
        if (module == null || !module.enabled()) {
            return true;
        }
        return module.matches(block);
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

    private static void rebuildChunks() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.levelRenderer != null && minecraft.gameRenderer != null) {
            minecraft.levelRenderer.invalidateCompiledGeometry(
                    minecraft.level, minecraft.options, minecraft.gameRenderer.mainCamera(), minecraft.getBlockColors());
        }
    }
}
