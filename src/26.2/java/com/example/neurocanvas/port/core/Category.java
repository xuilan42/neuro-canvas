package com.example.neurocanvas.port.core;

/** Groups modules for menus and configuration views. */
public enum Category {
    VISUALS("Визуалы"),
    HUD("HUD"),
    WORLD("Мир"),
    COMBAT("Бой"),
    MOVEMENT("Движение"),
    PLAYER("Игрок"),
    MISC("Разное");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
