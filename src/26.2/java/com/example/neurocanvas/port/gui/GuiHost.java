package com.example.neurocanvas.port.gui;

import com.example.neurocanvas.port.core.ModuleManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared access point for the menu screens: the module registry and the remembered unfolded cards. */
public final class GuiHost {
    private static final Logger LOGGER = LoggerFactory.getLogger("neurocanvas");
    private static ModuleManager modules;
    private static final Set<String> EXPANDED = new LinkedHashSet<>();
    private static boolean expandedLoaded;

    private GuiHost() { }

    /** Called by the bootstrap so the GUI edits the same registry the modules were registered in. */
    public static synchronized void install(ModuleManager manager) {
        modules = manager;
    }

    public static synchronized ModuleManager modules() {
        if (modules == null) {
            modules = new ModuleManager(FabricLoader.getInstance().getGameDir());
            try {
                modules.load();
            } catch (IOException e) {
                LOGGER.error("Cannot load module config", e);
            }
        }
        return modules;
    }

    public static void saveModules() {
        try {
            modules().save();
        } catch (IOException e) {
            LOGGER.error("Cannot save module config", e);
        }
    }

    private static Path menuFile() {
        return modules().configFile().resolveSibling("menu-26.2.json");
    }

    /** Names of the cards that are currently unfolded; every card starts folded when there is no file. */
    public static synchronized Set<String> expanded() {
        if (!expandedLoaded) {
            expandedLoaded = true;
            try {
                Path file = menuFile();
                if (Files.exists(file)) {
                    JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (o.has("open")) {
                        o.getAsJsonArray("open").forEach(e -> EXPANDED.add(e.getAsString()));
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // A missing or broken file means everything starts folded.
            }
        }
        return EXPANDED;
    }

    public static synchronized void saveExpanded() {
        try {
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            expanded().forEach(a::add);
            o.add("open", a);
            Files.createDirectories(menuFile().getParent());
            Files.writeString(menuFile(), o.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // The state is a convenience; losing it is harmless.
        }
    }
}
