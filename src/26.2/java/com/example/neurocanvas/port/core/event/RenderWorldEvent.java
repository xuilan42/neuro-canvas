package com.example.neurocanvas.port.core.event;

import com.example.neurocanvas.port.render.NeuroWorldRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

/** Fired while world submits are being collected; modules queue lines into the renderer. */
public record RenderWorldEvent(LevelRenderContext context, NeuroWorldRenderer world, float partialTick) {
}
