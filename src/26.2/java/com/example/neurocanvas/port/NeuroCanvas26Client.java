package com.example.neurocanvas.port;

import com.example.neurocanvas.port.core.EventBus;
import com.example.neurocanvas.port.core.ModuleManager;
import com.example.neurocanvas.port.core.event.ClientTickEvent;
import com.example.neurocanvas.port.core.event.RenderHudEvent;
import com.example.neurocanvas.port.core.event.RenderWorldEvent;
import com.example.neurocanvas.port.hud.NowPlayingToastRenderer;
import com.example.neurocanvas.port.hud.StatusHudCardRenderer;
import com.example.neurocanvas.port.modules.combat.AimAssist;
import com.example.neurocanvas.port.modules.combat.AnchorAura;
import com.example.neurocanvas.port.modules.combat.AntiBot;
import com.example.neurocanvas.port.modules.combat.AntiHunger;
import com.example.neurocanvas.port.modules.combat.AntiKnockback;
import com.example.neurocanvas.port.modules.combat.AntiTotem;
import com.example.neurocanvas.port.modules.combat.AutoArmor;
import com.example.neurocanvas.port.modules.combat.AutoClicker;
import com.example.neurocanvas.port.modules.combat.AutoSword;
import com.example.neurocanvas.port.modules.combat.Criticals;
import com.example.neurocanvas.port.modules.combat.CrystalAura;
import com.example.neurocanvas.port.modules.combat.KillAura;
import com.example.neurocanvas.port.modules.combat.NeuroAura;
import com.example.neurocanvas.port.modules.combat.Pace;
import com.example.neurocanvas.port.modules.combat.Reach;
import com.example.neurocanvas.port.modules.combat.Surround;
import com.example.neurocanvas.port.modules.combat.Velocity;
import com.example.neurocanvas.port.modules.hud.ArrayListHud;
import com.example.neurocanvas.port.modules.hud.HudInfo;
import com.example.neurocanvas.port.modules.misc.AntiAFK;
import com.example.neurocanvas.port.modules.misc.AutoEat;
import com.example.neurocanvas.port.modules.misc.AutoTool;
import com.example.neurocanvas.port.modules.misc.ChestStealer;
import com.example.neurocanvas.port.modules.misc.InterfaceModule;
import com.example.neurocanvas.port.modules.misc.PacketLogger;
import com.example.neurocanvas.port.modules.misc.ShulkerTooltip;
import com.example.neurocanvas.port.modules.movement.AirJump;
import com.example.neurocanvas.port.modules.movement.AutoSprint;
import com.example.neurocanvas.port.modules.movement.Blink;
import com.example.neurocanvas.port.modules.movement.ElytraFly;
import com.example.neurocanvas.port.modules.movement.EntitySpeed;
import com.example.neurocanvas.port.modules.movement.Fly;
import com.example.neurocanvas.port.modules.movement.NoFall;
import com.example.neurocanvas.port.modules.movement.NoSlow;
import com.example.neurocanvas.port.modules.movement.Scaffold;
import com.example.neurocanvas.port.modules.movement.Speed;
import com.example.neurocanvas.port.modules.movement.Spider;
import com.example.neurocanvas.port.modules.movement.Step;
import com.example.neurocanvas.port.modules.movement.Timer;
import com.example.neurocanvas.port.modules.movement.VClip;
import com.example.neurocanvas.port.modules.render.Esp;
import com.example.neurocanvas.port.modules.render.FreeCam;
import com.example.neurocanvas.port.modules.render.FullBright;
import com.example.neurocanvas.port.modules.render.Glow;
import com.example.neurocanvas.port.modules.render.ItemEsp;
import com.example.neurocanvas.port.modules.render.NameTags;
import com.example.neurocanvas.port.modules.render.OreEsp;
import com.example.neurocanvas.port.modules.render.Tracers;
import com.example.neurocanvas.port.modules.render.XRay;
import com.example.neurocanvas.port.music.NowPlaying;
import com.example.neurocanvas.port.render.NeuroWorldRenderer;
import java.io.IOException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Native 26.2 bootstrap: module registry, config, keybinds and event dispatch. */
public final class NeuroCanvas26Client implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("neurocanvas");
    private static final Identifier HUD_ID = Identifier.fromNamespaceAndPath("neurocanvas", "status");
    private static final NeuroWorldRenderer WORLD = new NeuroWorldRenderer();
    private static final StatusHudCardRenderer STATUS_CARD = new StatusHudCardRenderer();
    private static final NowPlayingToastRenderer NOW_PLAYING_TOAST = new NowPlayingToastRenderer();

    private static ModuleManager modules;
    private static EventBus events;

    @Override
    public void onInitializeClient() {
        Minecraft minecraft = Minecraft.getInstance();
        modules = new ModuleManager(minecraft.gameDirectory.toPath());
        events = modules.eventBus();
        registerModules(modules);
        try {
            modules.load();
        } catch (IOException exception) {
            LOGGER.error("Failed to load module config {}", modules.configFile(), exception);
        }
        com.example.neurocanvas.port.gui.GuiHost.install(modules);
        com.example.neurocanvas.port.gui.GuiKeys.register();

        ClientTickEvents.START_CLIENT_TICK.register(NeuroCanvas26Client::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveConfig());
        HudElementRegistry.addLast(HUD_ID, NeuroCanvas26Client::extractHud);
        LevelRenderEvents.COLLECT_SUBMITS.register(NeuroCanvas26Client::collectSubmits);
    }

    public static NeuroWorldRenderer worldRenderer() {
        return WORLD;
    }

    public static ModuleManager modules() {
        return modules;
    }

    private static void registerModules(ModuleManager manager) {
        // Visuals / HUD
        manager.register(new FullBright());
        manager.register(new Esp());
        manager.register(new Tracers());
        manager.register(new Glow());
        manager.register(new OreEsp());
        manager.register(new ItemEsp());
        manager.register(new XRay());
        manager.register(new FreeCam());
        manager.register(new NameTags());
        manager.register(new HudInfo());
        manager.register(new ArrayListHud(manager::modules));
        manager.register(new ShulkerTooltip());
        // Combat
        manager.register(new KillAura());
        manager.register(new AimAssist());
        manager.register(new AutoClicker());
        manager.register(new Criticals());
        manager.register(new Velocity());
        manager.register(new AntiKnockback());
        manager.register(new Reach());
        manager.register(new AntiBot());
        manager.register(new AntiHunger());
        manager.register(new AutoSword());
        manager.register(new AutoArmor());
        manager.register(new AntiTotem());
        manager.register(new Pace());
        manager.register(new NeuroAura());
        manager.register(new CrystalAura());
        manager.register(new AnchorAura());
        manager.register(new Surround());
        // Movement
        manager.register(new AutoSprint());
        manager.register(new Fly());
        manager.register(new Speed());
        manager.register(new Step());
        manager.register(new NoSlow());
        manager.register(new Timer());
        manager.register(new Scaffold());
        manager.register(new ElytraFly());
        manager.register(new AirJump());
        manager.register(new NoFall());
        manager.register(new Spider());
        manager.register(new EntitySpeed());
        manager.register(new VClip());
        manager.register(new Blink());
        // Misc
        manager.register(new AutoTool());
        manager.register(new ChestStealer());
        manager.register(new AntiAFK());
        manager.register(new AutoEat());
        manager.register(new PacketLogger());
        manager.register(new InterfaceModule());
    }

    private static void tick(Minecraft client) {
        events.post(new ClientTickEvent(client));
    }

    private static void collectSubmits(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            try {
                events.post(new RenderWorldEvent(context, WORLD, partialTick));
            } finally {
                WORLD.submit(context);
            }
            return;
        }
        WORLD.submit(context);
    }

    private static void extractHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        events.post(new RenderHudEvent(graphics, deltaTracker));
        STATUS_CARD.render(graphics);
        NowPlaying.Track track = NowPlaying.current();
        if (track != null && track.playing()) {
            NOW_PLAYING_TOAST.render(graphics);
        }
    }

    private static void saveConfig() {
        if (modules == null) {
            return;
        }
        try {
            modules.save();
        } catch (IOException exception) {
            LOGGER.error("Failed to save module config {}", modules.configFile(), exception);
        }
    }
}
