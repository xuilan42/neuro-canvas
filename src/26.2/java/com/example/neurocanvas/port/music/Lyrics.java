package com.example.neurocanvas.port.music;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Utilities for parsing synchronized LRC lyric text without external dependencies. */
public final class Lyrics {
    /** A timed lyric row. Multiple cues may share the same text or timestamp. */
    public record Cue(double time, String text) {
        public Cue {
            if (!Double.isFinite(time) || time < 0.0) {
                throw new IllegalArgumentException("time must be a finite non-negative value");
            }
            text = Objects.requireNonNullElse(text, "");
        }
    }

    private static final Pattern TIMESTAMP = Pattern.compile("\\[(\\d+):(\\d{1,2}(?:[.:]\\d{1,3})?)\\]");
    private static final Pattern OFFSET = Pattern.compile("(?i)^\\[offset:([+-]?\\d+)]$");

    private Lyrics() { }

    /**
     * Parses LRC rows with one or more leading timestamps and returns chronological lyric cues.
     * Metadata rows, malformed timestamps, and timestamp-only rows are ignored. The optional
     * {@code [offset:+/-milliseconds]} metadata is applied to every cue, with negative results
     * clamped to zero.
     */
    public static List<Cue> parseLrc(String lrc) {
        if (lrc == null || lrc.isBlank()) {
            return List.of();
        }

        List<RawCue> rawCues = new ArrayList<>();
        long offsetMillis = 0L;
        long sequence = 0L;
        for (String line : lrc.split("\\R", -1)) {
            String row = line.strip();
            Matcher offsetMatcher = OFFSET.matcher(row);
            if (offsetMatcher.matches()) {
                try {
                    offsetMillis = Long.parseLong(offsetMatcher.group(1));
                } catch (NumberFormatException ignored) {
                    // Ignore an offset that does not fit in a long.
                }
                continue;
            }

            Matcher matcher = TIMESTAMP.matcher(row);
            int end = 0;
            List<Double> times = new ArrayList<>();
            while (matcher.find() && matcher.start() == end) {
                double seconds = parseTimestamp(matcher.group(1), matcher.group(2));
                if (seconds >= 0.0) {
                    times.add(seconds);
                }
                end = matcher.end();
            }
            String text = row.substring(end).strip();
            if (times.isEmpty() || text.isEmpty()) {
                continue;
            }
            for (double time : times) {
                rawCues.add(new RawCue(time, text, sequence++));
            }
        }

        if (rawCues.isEmpty()) {
            return List.of();
        }
        List<Cue> cues = new ArrayList<>(rawCues.size());
        for (RawCue raw : rawCues) {
            double adjusted = Math.max(0.0, raw.time() + offsetMillis / 1_000.0);
            cues.add(new Cue(adjusted, raw.text()));
        }
        cues.sort(Comparator.comparingDouble(Cue::time));
        return List.copyOf(cues);
    }

    private static double parseTimestamp(String minutes, String seconds) {
        try {
            long minuteValue = Long.parseLong(minutes);
            double secondValue = Double.parseDouble(seconds.replace(':', '.'));
            if (minuteValue < 0L || secondValue < 0.0 || secondValue >= 60.0 || !Double.isFinite(secondValue)) {
                return -1.0;
            }
            double result = minuteValue * 60.0 + secondValue;
            return Double.isFinite(result) ? result : -1.0;
        } catch (NumberFormatException ignored) {
            return -1.0;
        }
    }

    private record RawCue(double time, String text, long sequence) { }
}
