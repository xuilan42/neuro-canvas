package com.example.neurocanvas.port.core;

import java.util.Objects;
import java.util.Random;

/**
 * Shared aim controller for combat modules: speed-limited smoothing, reaction delay,
 * human-input override, loss-of-target decay and optional micro jitter. Pure math so it
 * can be covered by unit tests without a running client.
 */
public final class RotationController {
    public enum Mode {
        /** Controller is inert. */
        OFF,
        /** Rotation is sent to the server without moving the local camera. */
        SILENT,
        /** Rotation is applied to the local camera as well. */
        VISIBLE
    }

    public enum Preset {
        LEGIT, BALANCED, BLATANT
    }

    public record Settings(
            Mode mode,
            double maxYawSpeed,
            double maxPitchSpeed,
            double smoothness,
            double jitterYaw,
            double jitterPitch,
            double fovLimit,
            double maxPitch,
            int reactionDelayMs,
            long humanOverrideMs,
            int lossOfTargetDecayTicks) {

        public Settings {
            Objects.requireNonNull(mode, "mode");
            maxYawSpeed = Math.max(0.0, maxYawSpeed);
            maxPitchSpeed = Math.max(0.0, maxPitchSpeed);
            smoothness = clamp(smoothness, 0.0, 0.95);
            jitterYaw = Math.max(0.0, jitterYaw);
            jitterPitch = Math.max(0.0, jitterPitch);
            fovLimit = clamp(fovLimit, 0.0, 180.0);
            maxPitch = clamp(maxPitch, 1.0, 90.0);
            reactionDelayMs = Math.max(0, reactionDelayMs);
            humanOverrideMs = Math.max(0L, humanOverrideMs);
            lossOfTargetDecayTicks = Math.max(1, lossOfTargetDecayTicks);
        }

        public static Settings preset(Preset preset) {
            Objects.requireNonNull(preset, "preset");
            return switch (preset) {
                case LEGIT -> new Settings(Mode.SILENT, 25.0, 18.0, 0.75, 0.15, 0.08, 70.0, 85.0, 120, 300L, 6);
                case BALANCED -> new Settings(Mode.SILENT, 45.0, 32.0, 0.55, 0.08, 0.05, 120.0, 89.0, 80, 250L, 4);
                case BLATANT -> new Settings(Mode.VISIBLE, 180.0, 180.0, 0.0, 0.0, 0.0, 0.0, 90.0, 0, 0L, 1);
            };
        }
    }

    /** Result of one controller tick. {@code released} means the caller may drop the aim rotation. */
    public record Step(float yaw, float pitch, boolean changed, boolean released) {
    }

    private Settings settings;
    private final Random random;
    private boolean hasTarget;
    private float targetYaw;
    private float targetPitch;
    private long acquiredAtMs;
    private long humanOverrideUntilMs = Long.MIN_VALUE;
    private boolean engaged;
    private int ticksWithoutTarget;

    public RotationController() {
        this(Settings.preset(Preset.LEGIT));
    }

    public RotationController(Settings settings) {
        this(settings, new Random());
    }

    RotationController(Settings settings, Random random) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.random = Objects.requireNonNull(random, "random");
    }

    public Settings settings() {
        return settings;
    }

    public void setSettings(Settings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public boolean hasTarget() {
        return hasTarget;
    }

    public boolean engaged() {
        return engaged;
    }

    public float targetYaw() {
        return targetYaw;
    }

    public float targetPitch() {
        return targetPitch;
    }

    /**
     * Feeds the current aim point. Call {@link #clearTarget()} before switching to another
     * target so the reaction delay, FOV gate and engagement state are reset.
     */
    public void setTarget(float yaw, float pitch, long nowMs) {
        if (!hasTarget) {
            acquiredAtMs = nowMs;
            engaged = false;
            ticksWithoutTarget = 0;
        }
        hasTarget = true;
        targetYaw = wrapDegrees(yaw);
        float maxPitch = (float) settings.maxPitch();
        targetPitch = clamp(pitch, -maxPitch, maxPitch);
    }

    public void clearTarget() {
        hasTarget = false;
    }

    /** Marks real mouse movement so the controller backs off for the configured window. */
    public void noteHumanInput(long nowMs) {
        humanOverrideUntilMs = nowMs + settings.humanOverrideMs();
    }

    public boolean isHumanOverride(long nowMs) {
        return nowMs < humanOverrideUntilMs;
    }

    public Step step(float currentYaw, float currentPitch, long nowMs) {
        if (settings.mode() == Mode.OFF) {
            boolean wasEngaged = engaged;
            engaged = false;
            hasTarget = false;
            ticksWithoutTarget = 0;
            return new Step(currentYaw, currentPitch, false, wasEngaged);
        }
        if (!hasTarget) {
            ticksWithoutTarget++;
            if (engaged && ticksWithoutTarget >= settings.lossOfTargetDecayTicks()) {
                engaged = false;
                return new Step(currentYaw, currentPitch, false, true);
            }
            return new Step(currentYaw, currentPitch, false, false);
        }
        if (nowMs < humanOverrideUntilMs) {
            return new Step(currentYaw, currentPitch, false, false);
        }
        if (nowMs - acquiredAtMs < settings.reactionDelayMs()) {
            return new Step(currentYaw, currentPitch, false, false);
        }
        if (!engaged) {
            if (settings.fovLimit() > 0.0
                    && angularDistance(currentYaw, currentPitch, targetYaw, targetPitch) > settings.fovLimit()) {
                return new Step(currentYaw, currentPitch, false, false);
            }
            engaged = true;
        }

        float deltaYaw = wrapDegrees(targetYaw - currentYaw);
        float deltaPitch = targetPitch - currentPitch;
        double alpha = 1.0 - settings.smoothness();
        double yawStep = clamp(deltaYaw * alpha, -settings.maxYawSpeed(), settings.maxYawSpeed());
        double pitchStep = clamp(deltaPitch * alpha, -settings.maxPitchSpeed(), settings.maxPitchSpeed());
        boolean moving = Math.abs(deltaYaw) > 0.01 || Math.abs(deltaPitch) > 0.01;
        double jitterYaw = moving ? random.nextGaussian() * settings.jitterYaw() : 0.0;
        double jitterPitch = moving ? random.nextGaussian() * settings.jitterPitch() : 0.0;
        float nextYaw = currentYaw + (float) yawStep + (float) jitterYaw;
        float maxPitch = (float) settings.maxPitch();
        float nextPitch = clamp(currentPitch + (float) pitchStep + (float) jitterPitch, -maxPitch, maxPitch);
        boolean changed = Math.abs(yawStep) > 1.0E-4 || Math.abs(pitchStep) > 1.0E-4;
        return new Step(nextYaw, nextPitch, changed, false);
    }

    public static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        }
        if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
    }

    /** Angle in degrees between two look directions (0..180). */
    public static double angularDistance(float yawA, float pitchA, float yawB, float pitchB) {
        double yawARad = Math.toRadians(yawA);
        double pitchARad = Math.toRadians(pitchA);
        double yawBRad = Math.toRadians(yawB);
        double pitchBRad = Math.toRadians(pitchB);
        double ax = -Math.sin(yawARad) * Math.cos(pitchARad);
        double ay = -Math.sin(pitchARad);
        double az = Math.cos(yawARad) * Math.cos(pitchARad);
        double bx = -Math.sin(yawBRad) * Math.cos(pitchBRad);
        double by = -Math.sin(pitchBRad);
        double bz = Math.cos(yawBRad) * Math.cos(pitchBRad);
        double dot = clamp(ax * bx + ay * by + az * bz, -1.0, 1.0);
        return Math.toDegrees(Math.acos(dot));
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
