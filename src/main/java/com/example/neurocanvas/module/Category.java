package com.example.neurocanvas.module;

public enum Category {
    VISUALS("Визуалы"),
    HUD("HUD"),
    WORLD("Мир"),
    COMBAT("Бой"),
    MOVEMENT("Движение"),
    PLAYER("Игрок"),
    MISC("Разное"),
    COSMETICS("Косметика"),
    FRIENDS("Друзья"),
    AI("NeuroConfig"),
    CONFIG("Конфиги");

    public final String label;

    Category(String label) {
        this.label = label;
    }
}
