package com.example.neurocanvas.module.cheat;

import com.example.neurocanvas.module.Category;
import com.example.neurocanvas.module.Module;
import com.example.neurocanvas.module.Setting;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** Heuristic trap-entity filter applied to every legacy combat target selector. */
public final class AntiBot extends Module {
    private static volatile AntiBot active;

    private final Setting threshold = add(Setting.number("Порог", 1, 100, 45));
    private final Setting checkInvisible = add(Setting.bool("Проверять невидимых", true));
    private final Setting checkName = add(Setting.bool("Проверять имя", true));
    private final Setting checkStill = add(Setting.bool("Проверять неподвижность", true));
    private final Setting stillTicks = add(Setting.number("Тиков неподвижности", 5, 200, 40));
    private final Map<Integer, Track> tracks = new HashMap<>();

    private boolean wasEnabled;

    public AntiBot() {
        super("AntiBot", Category.COMBAT, "Отсеивает подозрительные сущности-ловушки из выбора целей", false);
        aiControllable = false;
    }

    @Override
    public void tickAlways(MinecraftClient mc) {
        if (enabled) {
            active = this;
            wasEnabled = true;
        } else if (wasEnabled) {
            wasEnabled = false;
            if (active == this) {
                active = null;
            }
            tracks.clear();
        }
    }

    public static boolean isFiltered(Entity entity) {
        AntiBot module = active;
        return module != null && module.enabled && module.suspicious(entity);
    }

    private boolean suspicious(Entity entity) {
        double score = 0.0;
        if (checkInvisible.on() && entity.isInvisible()) {
            score += 35.0;
        }
        if (checkName.on() && looksLikeNpc(entity.getName().getString())) {
            score += 50.0;
        }
        if (checkStill.on()) {
            long now = System.currentTimeMillis();
            Track track = tracks.computeIfAbsent(entity.getId(), ignored -> new Track(entity.getPos(), now));
            if (track.position.squaredDistanceTo(entity.getPos()) > 0.0025) {
                track.position = entity.getPos();
                track.lastMoveMs = now;
            }
            if (now - track.lastMoveMs >= (long) (stillTicks.value * 50.0)) {
                score += 30.0;
            }
        }
        return score >= threshold.value;
    }

    private static boolean looksLikeNpc(String raw) {
        String name = raw.replaceAll("\u00A7.", "").trim().toLowerCase();
        if (name.isEmpty()) {
            return true;
        }
        return name.contains("npc") || name.equals("bot") || name.contains("citizen") || name.startsWith("[bot");
    }

    private static final class Track {
        Vec3d position;
        long lastMoveMs;

        Track(Vec3d position, long lastMoveMs) {
            this.position = position;
            this.lastMoveMs = lastMoveMs;
        }
    }
}
