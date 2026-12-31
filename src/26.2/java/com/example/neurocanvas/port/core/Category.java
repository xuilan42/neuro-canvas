package com.example.neurocanvas.port.core;

/** Groups modules for menus and configuration views. */
public enum Category {
    VISUALS("Visuals"),
    HUD("HUD"),
    WORLD("World"),
    COMBAT("Combat"),
    MOVEMENT("Movement"),
    PLAYER("Player"),
    MISC("Misc");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
