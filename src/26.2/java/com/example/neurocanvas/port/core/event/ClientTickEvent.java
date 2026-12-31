package com.example.neurocanvas.port.core.event;

import net.minecraft.client.Minecraft;

/** Fired at the start of every client tick. */
public record ClientTickEvent(Minecraft client) {
}
