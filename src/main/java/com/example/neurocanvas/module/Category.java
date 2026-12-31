package com.example.neurocanvas.module;

public enum Category {
    VISUALS("Визуалы"), COSMETICS("Косметика"), COMBAT("Бой"), WORLD("Мир"), HUD("HUD"), FRIENDS("Друзья"), MISC("Разное"), AI("NeuroConfig"), CONFIG("Конфиги");

    public final String label;

    Category(String label) {
        this.label = label;
    }
}
