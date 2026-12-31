package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;

/** Hides all blocks except the selected ores by overriding block face rendering. */
public final class XRay extends Module {
    private static volatile XRay active;

    private final Setting diamond = add(Setting.bool("Алмаз", true));
    private final Setting ancientDebris = add(Setting.bool("Древние обломки", true));
    private final Setting emerald = add(Setting.bool("Изумруд", true));
    private final Setting gold = add(Setting.bool("Золото", true));
    private final Setting iron = add(Setting.bool("Железо", false));
    private final Setting redstone = add(Setting.bool("Редстоун", false));
    private final Setting lapis = add(Setting.bool("Лазурит", false));
    private final Setting copper = add(Setting.bool("Медь", false));
    private final Setting coal = add(Setting.bool("Уголь", false));

    private boolean wasEnabled;

    public XRay() {
        super("XRay", Category.VISUALS, "Скрывает все блоки, кроме выбранных руд", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (enabled && !wasEnabled) {
            wasEnabled = true;
            active = this;
            if (mc.worldRenderer != null) {
                mc.worldRenderer.reload();
            }
        } else if (!enabled && wasEnabled) {
            wasEnabled = false;
            if (active == this) {
                active = null;
            }
            if (mc.worldRenderer != null) {
                mc.worldRenderer.reload();
            }
        }
    }

    public static boolean isActive() {
        XRay module = active;
        return module != null && module.enabled;
    }

    public static boolean isVisible(Block block) {
        XRay module = active;
        if (module == null || !module.enabled) {
            return true;
        }
        return module.matches(block);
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
