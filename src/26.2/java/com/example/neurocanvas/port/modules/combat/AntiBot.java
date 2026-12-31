package com.example.neurocanvas.port.modules.combat;

import com.example.neurocanvas.port.core.Category;
import com.example.neurocanvas.port.core.Module;
import com.example.neurocanvas.port.core.Setting;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Heuristic trap-entity filter applied to every combat target selector. */
public final class AntiBot extends Module {
    private static volatile AntiBot active;

    private final Setting threshold;
    private final Setting checkInvisible;
    private final Setting checkName;
    private final Setting checkStill;
    private final Setting stillTicks;
    private final Map<Integer, Track> tracks = new HashMap<>();

    public AntiBot() {
        super("antibot", "AntiBot", "Filters suspicious server-side trap entities out of combat target selection.", Category.COMBAT);
        threshold = add(Setting.number("Threshold", 45.0, 1.0, 100.0));
        checkInvisible = add(Setting.bool("CheckInvisible", true));
        checkName = add(Setting.bool("CheckName", true));
        checkStill = add(Setting.bool("CheckStill", true));
        stillTicks = add(Setting.number("StillTicks", 40.0, 5.0, 200.0));
    }

    @Override
    protected void onEnable() {
        active = this;
        listen(ClientTickEvent.class, event -> tracks.values().removeIf(track -> System.currentTimeMillis() - track.lastSeenMs > 10_000L));
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
        tracks.clear();
    }

    /** True when the entity should be dropped from target selection. */
    public static boolean shouldFilter(Entity entity) {
        AntiBot module = active;
        return module != null && module.enabled() && module.suspicious(entity);
    }

    private boolean suspicious(Entity entity) {
        double score = 0.0;
        if (checkInvisible.bool() && entity.isInvisible()) {
            score += 35.0;
        }
        if (checkName.bool() && looksLikeNpc(entity.getName().getString())) {
            score += 50.0;
        }
        if (checkStill.bool()) {
            long now = System.currentTimeMillis();
            Track track = tracks.computeIfAbsent(entity.getId(), ignored -> new Track(entity.position(), now, now));
            track.lastSeenMs = now;
            if (track.position.distanceToSqr(entity.position()) > 0.0025) {
                track.position = entity.position();
                track.lastMoveMs = now;
            }
            if (now - track.lastMoveMs >= (long) (stillTicks.number() * 50.0)) {
                score += 30.0;
            }
        }
        return score >= threshold.number();
    }

    private static boolean looksLikeNpc(String raw) {
        String name = raw.replaceAll("\u00A7.", "").trim().toLowerCase();
        if (name.isEmpty()) {
            return true;
        }
        return name.contains("npc") || name.equals("bot") || name.contains("citizen") || name.startsWith("[bot");
    }

    private static final class Track {
        Vec3 position;
        long lastMoveMs;
        long lastSeenMs;

        Track(Vec3 position, long lastMoveMs, long lastSeenMs) {
            this.position = position;
            this.lastMoveMs = lastMoveMs;
            this.lastSeenMs = lastSeenMs;
        }
    }
}
