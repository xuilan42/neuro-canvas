package com.example.neurocanvas.port.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Owns registered modules and stores their state at gameDir/neurocanvas/modules-26.2.json. */
public final class ModuleManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "modules-26.2.json";

    private final Path configFile;
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final HudLayout hudLayout = new HudLayout();
    private final EventBus eventBus = new EventBus();

    public ModuleManager(Path gameDir) {
        this.configFile = Objects.requireNonNull(gameDir, "gameDir").resolve("neurocanvas").resolve(FILE_NAME);
    }

    public Path configFile() {
        return configFile;
    }

    public HudLayout hudLayout() {
        return hudLayout;
    }

    public EventBus eventBus() {
        return eventBus;
    }

    public void register(Module module) {
        Objects.requireNonNull(module, "module");
        if (modules.putIfAbsent(module.id(), module) != null) {
            throw new IllegalArgumentException("Duplicate module id: " + module.id());
        }
        module.attachBus(eventBus);
    }

    public Module get(String id) {
        return modules.get(id);
    }

    public Collection<Module> modules() {
        return List.copyOf(modules.values());
    }

    public void load() throws IOException {
        if (!Files.isRegularFile(configFile)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonObject()) {
                throw new IOException("Module config root must be an object");
            }
            apply(root.getAsJsonObject());
        } catch (IllegalStateException | IllegalArgumentException | JsonParseException exception) {
            throw new IOException("Invalid module config", exception);
        }
    }

    public void save() throws IOException {
        Files.createDirectories(configFile.getParent());
        Path temporary = configFile.resolveSibling(FILE_NAME + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            GSON.toJson(snapshot(), writer);
        }
        try {
            Files.move(temporary, configFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(temporary, configFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private JsonObject snapshot() {
        JsonObject root = new JsonObject();
        JsonObject savedModules = new JsonObject();
        for (Module module : modules.values()) {
            JsonObject state = new JsonObject();
            state.addProperty("enabled", module.enabled());
            state.addProperty("keybind", module.keybind());
            state.addProperty("hold", module.hold());
            JsonObject settings = new JsonObject();
            for (Setting setting : module.settings()) {
                Object value = setting.persistedValue();
                if (value instanceof Boolean bool) settings.addProperty(setting.name(), bool);
                else if (value instanceof Number number) settings.addProperty(setting.name(), number);
                else settings.addProperty(setting.name(), String.valueOf(value));
            }
            state.add("settings", settings);
            savedModules.add(module.id(), state);
        }
        root.add("modules", savedModules);
        root.add("hud", GSON.toJsonTree(hudLayout.snapshot()));
        return root;
    }

    private void apply(JsonObject root) {
        JsonElement savedModules = root.get("modules");
        if (savedModules != null && savedModules.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : savedModules.getAsJsonObject().entrySet()) {
                Module module = modules.get(entry.getKey());
                if (module == null || !entry.getValue().isJsonObject()) {
                    continue;
                }
                applyModule(module, entry.getValue().getAsJsonObject());
            }
        }
        JsonElement savedHud = root.get("hud");
        if (savedHud != null && savedHud.isJsonObject()) {
            hudLayout.apply(readHud(savedHud.getAsJsonObject()));
        }
    }

    private static void applyModule(Module module, JsonObject state) {
        JsonElement keybind = state.get("keybind");
        if (keybind != null && keybind.isJsonPrimitive() && keybind.getAsJsonPrimitive().isNumber()) {
            int key = keybind.getAsInt();
            if (key >= -1) {
                module.setKeybind(key);
            }
        }
        JsonElement hold = state.get("hold");
        if (hold != null && hold.isJsonPrimitive() && hold.getAsJsonPrimitive().isBoolean()) {
            module.setHold(hold.getAsBoolean());
        }
        JsonElement savedSettings = state.get("settings");
        if (savedSettings != null && savedSettings.isJsonObject()) {
            JsonObject settings = savedSettings.getAsJsonObject();
            for (Setting setting : module.settings()) {
                JsonElement value = settings.get(setting.name());
                if (value != null && !value.isJsonNull()) {
                    setting.applyPersistedValue(readValue(value));
                }
            }
        }
        // Enable last so onEnable() sees the persisted keybind and setting values.
        JsonElement enabled = state.get("enabled");
        if (enabled != null && enabled.isJsonPrimitive() && enabled.getAsJsonPrimitive().isBoolean()) {
            module.setEnabled(enabled.getAsBoolean());
        }
    }

    private static Object readValue(JsonElement value) {
        if (!value.isJsonPrimitive()) {
            return null;
        }
        if (value.getAsJsonPrimitive().isBoolean()) return value.getAsBoolean();
        if (value.getAsJsonPrimitive().isNumber()) return value.getAsNumber();
        if (value.getAsJsonPrimitive().isString()) return value.getAsString();
        return null;
    }

    private static Map<String, Map<String, Object>> readHud(JsonObject hud) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : hud.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                continue;
            }
            Map<String, Object> element = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> state : entry.getValue().getAsJsonObject().entrySet()) {
                Object value = readValue(state.getValue());
                if (value != null) {
                    element.put(state.getKey(), value);
                }
            }
            result.put(entry.getKey(), element);
        }
        return result;
    }
}
