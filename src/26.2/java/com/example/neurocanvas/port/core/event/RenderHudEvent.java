package com.example.neurocanvas.port.core.event;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Fired from the HUD extractor callback for overlay modules. */
public record RenderHudEvent(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
}
