package com.example.neurocanvas.port.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Base unit of a feature toggle and its settings. */
public abstract class Module {
    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting> settings = new ArrayList<>();
    private final List<EventBus.Subscription> subscriptions = new ArrayList<>();
    private EventBus eventBus;
    private boolean enabled;
    private int keybind = -1;
    private boolean hold;

    protected Module(String id, String name, String description, Category category) {
        this.id = requireText(id, "id");
        this.name = requireText(name, "name");
        this.description = Objects.requireNonNullElse(description, "");
        this.category = Objects.requireNonNull(category, "category");
    }

    public final String id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public final String description() {
        return description;
    }

    public final Category category() {
        return category;
    }

    public final boolean enabled() {
        return enabled;
    }

    public final void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        if (enabled) {
            this.enabled = true;
            try {
                onEnable();
            } catch (RuntimeException exception) {
                this.enabled = false;
                cancelSubscriptions();
                throw exception;
            }
        } else {
            this.enabled = false;
            cancelSubscriptions();
            onDisable();
        }
    }

    /** Injected by {@link ModuleManager#register(Module)} so modules can listen for events. */
    public final void attachBus(EventBus eventBus) {
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus");
    }

    /** Registers an event listener that is cancelled automatically when the module is disabled. */
    protected final <T> void listen(Class<T> eventType, Consumer<T> listener) {
        if (eventBus == null) {
            throw new IllegalStateException("Module " + id + " is not registered with a ModuleManager");
        }
        if (!enabled) {
            throw new IllegalStateException("Module " + id + " subscribed while disabled");
        }
        subscriptions.add(eventBus.subscribe(eventType, listener));
    }

    private void cancelSubscriptions() {
        for (EventBus.Subscription subscription : subscriptions) {
            subscription.cancel();
        }
        subscriptions.clear();
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    /** Key code owned by the caller, or -1 when unbound. */
    public final int keybind() {
        return keybind;
    }

    public final void setKeybind(int keybind) {
        if (keybind < -1) {
            throw new IllegalArgumentException("Keybind must be -1 or a non-negative key code");
        }
        this.keybind = keybind;
    }

    /** True when the keybind enables the module only while the key is held; false toggles on each press. */
    public final boolean hold() {
        return hold;
    }

    public final void setHold(boolean hold) {
        this.hold = hold;
    }

    public final List<Setting> settings() {
        return Collections.unmodifiableList(settings);
    }

    public final Setting setting(String name) {
        for (Setting setting : settings) {
            if (setting.name().equalsIgnoreCase(name)) {
                return setting;
            }
        }
        return null;
    }

    protected final <T extends Setting> T add(T setting) {
        Objects.requireNonNull(setting, "setting");
        if (setting(setting.name()) != null) {
            throw new IllegalArgumentException("Duplicate setting: " + setting.name());
        }
        settings.add(setting);
        return setting;
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be blank");
        }
        return value;
    }
}
