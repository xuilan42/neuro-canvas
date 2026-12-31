package com.example.neurocanvas.port.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class RotationControllerTest {
    private static SettingsBuilder settings() {
        return new SettingsBuilder();
    }

    private static RotationController controller(RotationController.Settings settings) {
        return new RotationController(settings, new Random(1L));
    }

    @Test
    void reactionDelayBlocksEarlySteps() {
        RotationController controller = controller(settings().reactionDelay(120).build());
        controller.setTarget(90.0F, 0.0F, 0L);

        RotationController.Step early = controller.step(0.0F, 0.0F, 100L);
        assertFalse(early.changed());
        assertEquals(0.0F, early.yaw());

        RotationController.Step late = controller.step(0.0F, 0.0F, 125L);
        assertTrue(late.changed());
        assertTrue(late.yaw() > 0.0F);
    }

    @Test
    void speedLimitCapsPerTickRotation() {
        RotationController controller = controller(settings().maxYawSpeed(25.0).smoothness(0.0).build());
        controller.setTarget(90.0F, 0.0F, 0L);

        RotationController.Step step = controller.step(0.0F, 0.0F, 0L);
        assertEquals(25.0F, step.yaw(), 0.001F);
    }

    @Test
    void smoothnessScalesStepBelowTheSpeedCap() {
        RotationController controller = controller(settings().maxYawSpeed(180.0).smoothness(0.75).build());
        controller.setTarget(100.0F, 0.0F, 0L);

        RotationController.Step step = controller.step(0.0F, 0.0F, 0L);
        assertEquals(25.0F, step.yaw(), 0.001F);
    }

    @Test
    void pitchIsClampedToMaximum() {
        RotationController controller = controller(settings()
                .maxYawSpeed(180.0).maxPitchSpeed(180.0).smoothness(0.0).maxPitch(85.0).build());
        controller.setTarget(0.0F, 120.0F, 0L);

        RotationController.Step step = controller.step(0.0F, 80.0F, 0L);
        assertEquals(85.0F, step.pitch(), 0.001F);
    }

    @Test
    void humanInputSuppressesRotationForWindow() {
        RotationController controller = controller(settings().humanOverride(300L).build());
        controller.setTarget(90.0F, 0.0F, 0L);
        controller.noteHumanInput(1_000L);

        RotationController.Step suppressed = controller.step(0.0F, 0.0F, 1_200L);
        assertFalse(suppressed.changed());
        assertEquals(0.0F, suppressed.yaw());

        RotationController.Step resumed = controller.step(0.0F, 0.0F, 1_301L);
        assertTrue(resumed.changed());
    }

    @Test
    void fovLimitPreventsEngagingOutsideCone() {
        RotationController controller = controller(settings().fovLimit(70.0).build());

        controller.setTarget(180.0F, 0.0F, 0L);
        RotationController.Step outside = controller.step(0.0F, 0.0F, 0L);
        assertFalse(outside.changed());
        assertFalse(controller.engaged());

        controller.setTarget(30.0F, 0.0F, 0L);
        RotationController.Step inside = controller.step(0.0F, 0.0F, 0L);
        assertTrue(inside.changed());
        assertTrue(controller.engaged());
    }

    @Test
    void targetLossReleasesAfterDecayWindow() {
        RotationController controller = controller(settings().lossOfTargetDecay(3).build());
        controller.setTarget(50.0F, 0.0F, 0L);
        controller.step(0.0F, 0.0F, 0L);
        assertTrue(controller.engaged());

        controller.clearTarget();
        assertFalse(controller.step(0.0F, 0.0F, 50L).released());
        assertFalse(controller.step(0.0F, 0.0F, 100L).released());
        assertTrue(controller.step(0.0F, 0.0F, 150L).released());
        assertFalse(controller.engaged());
        assertFalse(controller.step(0.0F, 0.0F, 200L).released());
    }

    @Test
    void switchingTargetRestartsReactionDelayAndFovGate() {
        RotationController controller = controller(settings().reactionDelay(100).fovLimit(90.0).build());
        controller.setTarget(30.0F, 0.0F, 0L);
        assertTrue(controller.step(0.0F, 0.0F, 100L).changed());
        assertTrue(controller.engaged());

        controller.clearTarget();
        controller.setTarget(150.0F, 0.0F, 110L);
        assertFalse(controller.engaged());

        RotationController.Step early = controller.step(0.0F, 0.0F, 150L);
        assertFalse(early.changed());
        assertFalse(controller.engaged());

        RotationController.Step late = controller.step(0.0F, 0.0F, 210L);
        assertFalse(late.changed());
        assertFalse(controller.engaged());
    }

    @Test
    void offModeReleasesEngagedRotationOnce() {
        RotationController controller = controller(settings().build());
        controller.setTarget(50.0F, 0.0F, 0L);
        controller.step(0.0F, 0.0F, 0L);
        assertTrue(controller.engaged());

        controller.setSettings(new RotationController.Settings(
                RotationController.Mode.OFF, 45.0, 32.0, 0.5, 0.0, 0.0, 0.0, 89.0, 0, 0L, 3));
        assertTrue(controller.step(0.0F, 0.0F, 0L).released());
        assertFalse(controller.step(0.0F, 0.0F, 0L).released());
        assertFalse(controller.hasTarget());
        assertFalse(controller.engaged());
    }

    @Test
    void jitterAddsVariationButStaysBounded() {
        RotationController.Settings settings = new RotationController.Settings(
                RotationController.Mode.SILENT, 180.0, 180.0, 0.0,
                0.3, 0.2, 0.0, 89.0, 0, 0L, 1);
        RotationController controller = new RotationController(settings, new Random(1234L));
        controller.setTarget(90.0F, 45.0F, 0L);

        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (int i = 0; i < 200; i++) {
            RotationController.Step step = controller.step(0.0F, 0.0F, 0L);
            min = Math.min(min, step.yaw());
            max = Math.max(max, step.yaw());
            assertTrue(step.pitch() <= 89.0F);
            assertTrue(step.pitch() >= -89.0F);
        }
        assertTrue(max - min > 0.1F, "jitter should produce non-zero spread");
    }

    @Test
    void presetsAreOrderedFromHumanToBlatant() {
        var legit = RotationController.Settings.preset(RotationController.Preset.LEGIT);
        var balanced = RotationController.Settings.preset(RotationController.Preset.BALANCED);
        var blatant = RotationController.Settings.preset(RotationController.Preset.BLATANT);

        assertTrue(legit.maxYawSpeed() < balanced.maxYawSpeed());
        assertTrue(balanced.maxYawSpeed() < blatant.maxYawSpeed());
        assertTrue(legit.reactionDelayMs() > balanced.reactionDelayMs());
        assertTrue(balanced.reactionDelayMs() > blatant.reactionDelayMs());
        assertEquals(RotationController.Mode.SILENT, legit.mode());
    }

    @Test
    void wrapDegreesKeepsValuesInHalfTurnRange() {
        assertEquals(10.0F, RotationController.wrapDegrees(370.0F), 0.001F);
        assertEquals(-10.0F, RotationController.wrapDegrees(-370.0F), 0.001F);
        assertEquals(170.0F, RotationController.wrapDegrees(-190.0F), 0.001F);
    }

    /** Mutable test builder with human-friendly defaults (no jitter, no reaction delay, no FOV gate). */
    private static final class SettingsBuilder {
        private double maxYawSpeed = 45.0;
        private double maxPitchSpeed = 32.0;
        private double smoothness = 0.5;
        private double jitterYaw = 0.0;
        private double jitterPitch = 0.0;
        private double fovLimit = 0.0;
        private double maxPitch = 89.0;
        private int reactionDelayMs = 0;
        private long humanOverrideMs = 0L;
        private int lossOfTargetDecayTicks = 3;

        SettingsBuilder maxYawSpeed(double value) {
            maxYawSpeed = value;
            return this;
        }

        SettingsBuilder maxPitchSpeed(double value) {
            maxPitchSpeed = value;
            return this;
        }

        SettingsBuilder smoothness(double value) {
            smoothness = value;
            return this;
        }

        SettingsBuilder fovLimit(double value) {
            fovLimit = value;
            return this;
        }

        SettingsBuilder maxPitch(double value) {
            maxPitch = value;
            return this;
        }

        SettingsBuilder reactionDelay(int value) {
            reactionDelayMs = value;
            return this;
        }

        SettingsBuilder humanOverride(long value) {
            humanOverrideMs = value;
            return this;
        }

        SettingsBuilder lossOfTargetDecay(int value) {
            lossOfTargetDecayTicks = value;
            return this;
        }

        RotationController.Settings build() {
            return new RotationController.Settings(
                    RotationController.Mode.SILENT, maxYawSpeed, maxPitchSpeed, smoothness,
                    jitterYaw, jitterPitch, fovLimit, maxPitch, reactionDelayMs,
                    humanOverrideMs, lossOfTargetDecayTicks);
        }
    }
}
