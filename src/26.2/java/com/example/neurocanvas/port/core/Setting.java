package com.example.neurocanvas.port.core;

import java.awt.Color;
import java.util.List;
import java.util.Objects;

/** A typed, validated value belonging to a module. */
public final class Setting {
    public enum Type {
        NUMBER, BOOLEAN, CHOICE, COLOR
    }

    private final String name;
    private final Type type;
    private final double minimum;
    private final double maximum;
    private final List<String> choices;
    private Object value;

    private Setting(String name, Type type, Object value, double minimum, double maximum, List<String> choices) {
        this.name = requireName(name);
        this.type = Objects.requireNonNull(type, "type");
        this.minimum = minimum;
        this.maximum = maximum;
        this.choices = choices == null ? List.of() : List.copyOf(choices);
        this.value = value;
    }

    public static Setting number(String name, double defaultValue, double minimum, double maximum) {
        if (!Double.isFinite(defaultValue) || !Double.isFinite(minimum) || !Double.isFinite(maximum) || minimum > maximum) {
            throw new IllegalArgumentException("Invalid numeric range");
        }
        return new Setting(name, Type.NUMBER, clamp(defaultValue, minimum, maximum), minimum, maximum, null);
    }

    public static Setting bool(String name, boolean defaultValue) {
        return new Setting(name, Type.BOOLEAN, defaultValue, 0.0, 1.0, null);
    }

    public static Setting choice(String name, String defaultValue, String... choices) {
        List<String> values = List.of(choices);
        if (values.isEmpty() || values.stream().anyMatch(choice -> choice == null || choice.isBlank()) || !values.contains(defaultValue)) {
            throw new IllegalArgumentException("Choice default must be one of the non-empty options");
        }
        return new Setting(name, Type.CHOICE, defaultValue, 0.0, values.size() - 1.0, values);
    }

    /** Packed ARGB color. */
    public static Setting color(String name, int defaultArgb) {
        return new Setting(name, Type.COLOR, defaultArgb, 0.0, 0xFFFFFFFFL, null);
    }

    public String name() {
        return name;
    }

    public Type type() {
        return type;
    }

    public double minimum() {
        return minimum;
    }

    public double maximum() {
        return maximum;
    }

    public List<String> choices() {
        return choices;
    }

    public double number() {
        require(Type.NUMBER);
        return (Double) value;
    }

    public void number(double value) {
        require(Type.NUMBER);
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Number must be finite");
        }
        this.value = clamp(value, minimum, maximum);
    }

    public boolean bool() {
        require(Type.BOOLEAN);
        return (Boolean) value;
    }

    public void bool(boolean value) {
        require(Type.BOOLEAN);
        this.value = value;
    }

    public String choice() {
        require(Type.CHOICE);
        return (String) value;
    }

    public void choice(String value) {
        require(Type.CHOICE);
        if (!choices.contains(value)) {
            throw new IllegalArgumentException("Unknown choice: " + value);
        }
        this.value = value;
    }

    public int color() {
        require(Type.COLOR);
        return (Integer) value;
    }

    public void color(int argb) {
        require(Type.COLOR);
        this.value = argb;
    }

    Object persistedValue() {
        return value;
    }

    void applyPersistedValue(Object value) {
        if (value == null) {
            return;
        }
        try {
            switch (type) {
                case NUMBER -> {
                    if (value instanceof Number number) number(number.doubleValue());
                }
                case BOOLEAN -> {
                    if (value instanceof Boolean bool) bool(bool);
                }
                case CHOICE -> {
                    if (value instanceof String choice && choices.contains(choice)) choice(choice);
                }
                case COLOR -> {
                    if (value instanceof Number number) color(number.intValue());
                    else if (value instanceof String text) color((int) Long.decode(text).longValue());
                }
            }
        } catch (IllegalArgumentException ignored) {
            // Leave the default/current value intact when a hand-edited config is invalid.
        }
    }

    private void require(Type expected) {
        if (type != expected) {
            throw new IllegalStateException(name + " is a " + type + " setting");
        }
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Setting name cannot be blank");
        }
        return name;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
