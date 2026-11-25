package com.example.neurocanvas.port;

import net.fabricmc.api.ClientModInitializer;
import com.example.neurocanvas.port.hud.NowPlayingToastRenderer;
import com.example.neurocanvas.port.hud.StatusHudCardRenderer;
import com.example.neurocanvas.port.music.NowPlaying;
import com.example.neurocanvas.port.render.NeuroWorldRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Native 26.2 bootstrap. Feature families are enabled only after their 26.2 render-state ports are ready. */
public final class NeuroCanvas26Client implements ClientModInitializer {
    private static final Identifier HUD_ID = Identifier.fromNamespaceAndPath("neurocanvas", "status");
    private static final NeuroWorldRenderer WORLD = new NeuroWorldRenderer();
    private static final StatusHudCardRenderer STATUS_CARD = new StatusHudCardRenderer();
    private static final NowPlayingToastRenderer NOW_PLAYING_TOAST = new NowPlayingToastRenderer();

    @Override
    public void onInitializeClient() {
        com.example.neurocanvas.port.gui.GuiKeys.register();
        HudElementRegistry.addLast(HUD_ID, NeuroCanvas26Client::extractHud);
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            if (Minecraft.getInstance().player != null) {
                WORLD.box(Minecraft.getInstance().player.getBoundingBox(), 0xFF9AE6FF, 1.5f);
            }
            WORLD.submit(context);
        });
    }

    public static NeuroWorldRenderer worldRenderer() {
        return WORLD;
    }

    private static void extractHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        STATUS_CARD.render(graphics);
        NowPlaying.Track track = NowPlaying.current();
        if (track != null && track.playing()) {
            NOW_PLAYING_TOAST.render(graphics);
        }
    }
}
