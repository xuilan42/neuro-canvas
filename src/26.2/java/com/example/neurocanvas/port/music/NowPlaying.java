package com.example.neurocanvas.port.music;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory state for the track currently reported by a local media source.
 *
 * <p>The class deliberately has no transport dependency. A browser bridge, platform media
 * integration, or test can report a {@link Track}; consumers can then read an expiry-aware
 * snapshot and an interpolated playback position.</p>
 */
public final class NowPlaying {
    /** A report is considered current for this long. */
    public static final long FRESHNESS_MILLIS = 5_000L;

    /** Details supplied by a playback source. A negative position means that it is unknown. */
    public record Track(String title, String artist, String album, String art, double position,
                        double duration, boolean playing, String source) {
        public Track {
            title = clean(title);
            artist = clean(artist);
            album = clean(album);
            art = clean(art);
            source = clean(source);
            position = finiteOr(position, -1.0);
            duration = finiteOr(duration, -1.0);
        }

        /** Stable, case-insensitive identity suitable for lyric or artwork caches. */
        public String key() {
            return (artist + "|" + title).toLowerCase(Locale.ROOT);
        }

        private static String clean(String value) {
            return Objects.requireNonNullElse(value, "").strip();
        }

        private static double finiteOr(double value, double fallback) {
            return Double.isFinite(value) ? value : fallback;
        }
    }

    private record Snapshot(Track track, long reportedAtMillis, long browserReportedAtMillis) { }

    private static final AtomicReference<Snapshot> STATE = new AtomicReference<>();

    private NowPlaying() { }

    /**
     * Records a report from a normal (non-browser) source.
     *
     * @return {@code true} if the report became the active state
     */
    public static boolean update(Track track) {
        return update(track, false);
    }

    /**
     * Records a report. Browser reports take precedence over system reports while they remain
     * fresh, matching the fact that browser playback often has a more accurate position.
     *
     * @return {@code true} if the report became the active state
     */
    public static boolean update(Track track, boolean fromBrowser) {
        Objects.requireNonNull(track, "track");
        if (track.title().isEmpty()) {
            return false;
        }

        long now = System.currentTimeMillis();
        while (true) {
            Snapshot old = STATE.get();
            if (!fromBrowser && old != null && now - old.browserReportedAtMillis() < FRESHNESS_MILLIS) {
                return false;
            }

            Track resolved = resolvePosition(track, old, now);
            long browserReportedAt = fromBrowser ? now : old == null ? 0L : old.browserReportedAtMillis();
            Snapshot replacement = new Snapshot(resolved, now, browserReportedAt);
            if (STATE.compareAndSet(old, replacement)) {
                return true;
            }
        }
    }

    /** Returns the active track, or {@code null} when its last report has expired. */
    public static Track current() {
        Snapshot snapshot = STATE.get();
        return isFresh(snapshot, System.currentTimeMillis()) ? snapshot.track() : null;
    }

    /**
     * Returns the current playback position in seconds. While a track plays, its last reported
     * position advances with wall-clock time. Expired and absent reports return zero.
     */
    public static double position() {
        Snapshot snapshot = STATE.get();
        long now = System.currentTimeMillis();
        if (!isFresh(snapshot, now)) {
            return 0.0;
        }
        return positionAt(snapshot, now);
    }

    /** Removes the current report. Useful when a source explicitly stops playback. */
    public static void clear() {
        STATE.set(null);
    }

    private static Track resolvePosition(Track incoming, Snapshot old, long now) {
        if (incoming.position() >= 0.0) {
            return incoming;
        }
        double estimated = old != null && isFresh(old, now) && old.track().key().equals(incoming.key())
                ? positionAt(old, now) : 0.0;
        return new Track(incoming.title(), incoming.artist(), incoming.album(), incoming.art(), estimated,
                incoming.duration(), incoming.playing(), incoming.source());
    }

    private static boolean isFresh(Snapshot snapshot, long now) {
        return snapshot != null && now - snapshot.reportedAtMillis() < FRESHNESS_MILLIS;
    }

    private static double positionAt(Snapshot snapshot, long now) {
        Track track = snapshot.track();
        double position = Math.max(0.0, track.position());
        if (track.playing()) {
            position += Math.max(0L, now - snapshot.reportedAtMillis()) / 1_000.0;
        }
        return track.duration() > 0.0 ? Math.min(position, track.duration()) : position;
    }
}
