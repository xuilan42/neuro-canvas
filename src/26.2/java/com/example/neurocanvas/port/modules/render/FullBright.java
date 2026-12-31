package com.example.neurocanvas.port.modules.render;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import java.util.Locale;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;

/** Boosts the lightmap gamma without touching the saved vanilla gamma option. */
public final class FullBright extends Module {
    private static volatile FullBright active;

    private final Setting level;
    private OptionInstance<Double> cachedOption;
    private double cachedLevel = Double.NaN;

    public FullBright() {
        super("fullbright", "FullBright", "Raises lightmap gamma so caves and night stay fully lit.", Category.VISUALS);
        level = add(Setting.number("Level", 10.0, 1.0, 15.0));
    }

    public double level() {
        return level.number();
    }

    @Override
    protected void onEnable() {
        active = this;
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
    }

    /** Called by the lightmap mixin; returns the vanilla option while the module is off. */
    public static OptionInstance<Double> gammaFor(Options options) {
        FullBright module = active;
        if (module == null || !module.enabled()) {
            return options.gamma();
        }
        return module.overrideOption(options);
    }

    private OptionInstance<Double> overrideOption(Options options) {
        double target = level.number();
        OptionInstance<Double> cached = cachedOption;
        if (cached == null || cachedLevel != target) {
            cached = new OptionInstance<>(
                    "options.gamma",
                    OptionInstance.noTooltip(),
                    (caption, value) -> Component.literal(String.format(Locale.ROOT, "%.1f", value)),
                    options.gamma().values(),
                    target,
                    value -> { });
            cachedOption = cached;
            cachedLevel = target;
        }
        return cached;
    }
}
