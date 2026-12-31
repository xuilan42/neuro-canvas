package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.client.NeuroCanvasClient;
import com.example.neurocanvas.gui.Ui;
import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.HudLayout;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.MathHelper;
import org.slf4j.LoggerFactory;

/** Keeps independent local statistics for each held item, learned from manual attacks only. */
public final class NeuroAura extends Module {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final HudLayout.Element HUD = HudLayout.register("neuroaura", "NeuroAura", false, 0.015, 0.35);
    private static NeuroAura active;

    private final Setting samples = add(Setting.number("Сэмплы", 10, 200, 40));
    private final Setting variation = add(Setting.number("Разброс", 0, 1, 0.3));
    private final Setting confidence = add(Setting.number("Уверенность", 0, 100, 60));
    private final Setting showHud = add(Setting.bool("HUD обучения", true));
    private final Setting reset = add(Setting.button("Сбросить текущий профиль"));

    private static final class Profile {
        long count;
        double mean;
        double m2;
        long turns;
        double turnMean;

        void attack(double interval) {
            count++;
            double delta = interval - mean;
            mean += delta / count;
            m2 += delta * (interval - mean);
        }

        void turn(double degrees) {
            turns++;
            turnMean += (degrees - turnMean) / turns;
        }

        double deviation() {
            return count > 1 ? Math.sqrt(Math.max(0, m2 / (count - 1))) : 0;
        }

        double confidence() {
            if (count < 2 || mean <= 0) return 0;
            double relativeError = 1.96 * deviation() / (Math.sqrt(count) * mean);
            return 100 * Math.max(0, 1 - relativeError);
        }

        boolean valid() {
            return count >= 0 && turns >= 0 && Double.isFinite(mean) && Double.isFinite(m2)
                    && Double.isFinite(turnMean) && m2 >= 0 && turnMean >= 0 && turnMean <= 90
                    && (count == 0 || mean >= 30 && mean <= 1200);
        }
    }

    private final Path file;
    private final Map<String, Profile> profiles = new LinkedHashMap<>();
    private long lastAttack;
    private long lastSave;
    private String previousWeapon;
    private ClientPlayerEntity previousPlayer;
    private float previousYaw;
    private boolean yawInit;
    private boolean dirty;
    private boolean paused;

    public NeuroAura(Path file) {
        super("NeuroAura", Category.COMBAT, "Локальная статистика ручных атак по типу оружия", false);
        this.file = file;
        aiControllable = false;
        hudSize();
        active = this;
        load();
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> save());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            clearSession();
            save();
        });
    }

    private static String weapon(ClientPlayerEntity p) {
        return Registries.ITEM.getId(p.getMainHandStack().getItem()).toString();
    }

    private Profile current(ClientPlayerEntity p) {
        return p == null ? null : profiles.get(weapon(p));
    }

    private boolean learningAllowed(MinecraftClient mc) {
        if (!enabled || mc.player == null || mc.world == null || mc.currentScreen != null || !mc.player.isAlive()) {
            return false;
        }
        var modules = NeuroCanvasClient.modules();
        return modules != null && !modules.get(KillAura.class).enabled && !modules.get(AutoClicker.class).enabled
                && !modules.get(CrystalAura.class).enabled && !modules.get(AnchorAura.class).enabled;
    }

    private void clearSession() {
        lastAttack = 0;
        previousWeapon = null;
        previousPlayer = null;
        yawInit = false;
    }

    private void selectWeapon(ClientPlayerEntity p) {
        String key = weapon(p);
        if (previousPlayer != p || !key.equals(previousWeapon)) {
            lastAttack = 0;
            yawInit = false;
            previousWeapon = key;
            previousPlayer = p;
        }
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (reset.on()) {
            reset.set(0);
            if (mc.player != null) {
                profiles.remove(weapon(mc.player));
                dirty = true;
                clearSession();
                save();
            }
        }
        if (!learningAllowed(mc)) {
            boolean wasLearning = !paused && previousPlayer != null;
            paused = enabled;
            clearSession();
            if (wasLearning || dirty && System.currentTimeMillis() - lastSave >= 5000) save();
            return;
        }
        paused = false;
        ClientPlayerEntity p = mc.player;
        selectWeapon(p);
        float yaw = p.getYaw();
        if (yawInit && !NeuroCanvasClient.modules().get(AimAssist.class).enabled) {
            double delta = Math.abs(MathHelper.wrapDegrees(yaw - previousYaw));
            if (delta > 0.01 && delta < 90 && lastAttack != 0 && System.nanoTime() - lastAttack < 1_200_000_000L) {
                profiles.computeIfAbsent(previousWeapon, k -> new Profile()).turn(delta);
                dirty = true;
            }
        }
        previousYaw = yaw;
        yawInit = true;
        if (dirty && System.currentTimeMillis() - lastSave >= 5000) save();
    }

    /** Called only by the vanilla manual entity-attack path, never by a module attack hook. */
    public static void recordManualAttack(MinecraftClient mc) {
        NeuroAura module = active;
        if (module == null || !module.learningAllowed(mc)) return;
        module.selectWeapon(mc.player);
        long now = System.nanoTime();
        if (module.lastAttack != 0) {
            double interval = (now - module.lastAttack) / 1e6;
            if (interval >= 30 && interval <= 1200) {
                module.profiles.computeIfAbsent(module.previousWeapon, k -> new Profile()).attack(interval);
                module.dirty = true;
            }
        }
        module.lastAttack = now;
    }

    private boolean ready(Profile p) {
        return p != null && p.valid() && p.count >= (int) samples.value && p.confidence() >= confidence.value;
    }

    public static boolean ready() {
        NeuroAura module = active;
        return module != null && module.enabled && module.ready(module.current(MinecraftClient.getInstance().player));
    }

    public static long intervalMs() {
        NeuroAura module = active;
        Profile p = module == null ? null : module.current(MinecraftClient.getInstance().player);
        if (p == null || !module.ready(p)) return 0;
        return Math.max(50L, Math.round(p.mean + ThreadLocalRandom.current().nextGaussian() * p.deviation() * module.variation.value));
    }

    private void load() {
        if (!Files.isRegularFile(file)) return;
        try (Reader reader = Files.newBufferedReader(file)) {
            Map<String, Profile> loaded = GSON.fromJson(reader, new TypeToken<Map<String, Profile>>() { }.getType());
            if (loaded != null) loaded.forEach((key, p) -> {
                if (key != null && p != null && p.valid()) profiles.put(key, p);
            });
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("neurocanvas").warn("Cannot load NeuroAura profiles", e);
        }
    }

    private void save() {
        if (!dirty) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tmp)) {
                GSON.toJson(profiles, writer);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            dirty = false;
            lastSave = System.currentTimeMillis();
        } catch (IOException e) {
            lastSave = System.currentTimeMillis();
            LoggerFactory.getLogger("neurocanvas").warn("Cannot save NeuroAura profiles", e);
        }
    }

    @Override
    public void renderHud(DrawContext ctx, MinecraftClient mc) {
        if (!showHud.on() || mc.player == null || mc.options.hudHidden) return;
        Profile p = current(mc.player);
        long count = p == null ? 0 : p.count;
        int needed = (int) samples.value;
        int w = 150, h = 70;
        HUD.w = w;
        HUD.h = h;
        int x = HUD.x(ctx.getScaledWindowWidth());
        int y = HUD.y(ctx.getScaledWindowHeight());
        boolean ready = ready(p);
        int color = ready ? 0xFF72E0AD : 0xFFB79CFF;
        Ui.roundRect(ctx, x, y, w, h, 7, 0xE51B202B);
        Ui.text(ctx, mc.textRenderer, "NeuroAura", x + 7, y + 6, color);
        String status = paused ? "Пауза" : ready ? "Готово" : "Обучение";
        Ui.text(ctx, mc.textRenderer, status, x + w - 7 - Ui.width(mc.textRenderer, status), y + 6, 0xFFB5C0D4);
        Ui.text(ctx, mc.textRenderer, Ui.fit(mc.textRenderer, mc.player.getMainHandStack().getName().getString(), w - 14), x + 7, y + 18, 0xFFEAF0FA);
        Ui.text(ctx, mc.textRenderer, count + " / " + needed + "  |  " + Math.round(p == null ? 0 : p.confidence()) + "%", x + 7, y + 30, 0xFFEAF0FA);
        String cps = p == null || count == 0 ? "—" : String.format(Locale.ROOT, "%.1f", 1000 / p.mean);
        String turn = p == null || p.turns == 0 ? "—" : String.format(Locale.ROOT, "%.1f°/t", p.turnMean);
        Ui.text(ctx, mc.textRenderer, "CPS " + cps + "   " + turn, x + 7, y + 43, 0xFFB5C0D4);
        Ui.roundRect(ctx, x + 7, y + 58, w - 14, 4, 2, 0xFF394357);
        Ui.roundRect(ctx, x + 7, y + 58, Math.round((w - 14) * Math.min(1f, count / (float) needed)), 4, 2, color);
    }
}
