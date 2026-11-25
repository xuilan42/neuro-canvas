package com.example.neurocanvas.port.core;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Resolution-independent positions for draggable HUD elements. */
public final class HudLayout {
    public enum Anchor {
        TOP_LEFT(0.0, 0.0), TOP_CENTER(0.5, 0.0), TOP_RIGHT(1.0, 0.0),
        CENTER_LEFT(0.0, 0.5), CENTER(0.5, 0.5), CENTER_RIGHT(1.0, 0.5),
        BOTTOM_LEFT(0.0, 1.0), BOTTOM_CENTER(0.5, 1.0), BOTTOM_RIGHT(1.0, 1.0);

        private final double x;
        private final double y;

        Anchor(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    public static final class Element {
        private final String id;
        private Anchor anchor;
        private double offsetX;
        private double offsetY;
        private final Anchor defaultAnchor;
        private final double defaultOffsetX;
        private final double defaultOffsetY;
        private int width = 80;
        private int height = 16;
        private float scale = 1f;

        private Element(String id, Anchor anchor, double offsetX, double offsetY) {
            this.id = id;
            this.anchor = anchor;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.defaultAnchor = anchor;
            this.defaultOffsetX = offsetX;
            this.defaultOffsetY = offsetY;
        }

        /** Last known on-screen size, reported by the renderer so editors can draw a matching box. */
        public int width() {
            return width;
        }

        public int height() {
            return height;
        }

        public void setSize(int width, int height) {
            this.width = Math.max(1, width);
            this.height = Math.max(1, height);
        }

        /** Size multiplier chosen in the HUD editor (0.5 to 2); renderers apply it around the element's top-left corner. */
        public float scale() {
            return scale;
        }

        public void setScale(float scale) {
            if (!Float.isFinite(scale)) {
                throw new IllegalArgumentException("HUD scale must be finite");
            }
            this.scale = Math.max(0.5f, Math.min(2f, scale));
        }

        public void reset() {
            scale = 1f;
            anchor = defaultAnchor;
            offsetX = defaultOffsetX;
            offsetY = defaultOffsetY;
        }

        public String id() {
            return id;
        }

        public Anchor anchor() {
            return anchor;
        }

        public double offsetX() {
            return offsetX;
        }

        public double offsetY() {
            return offsetY;
        }

        public void setAnchor(Anchor anchor) {
            this.anchor = Objects.requireNonNull(anchor, "anchor");
        }

        public void setOffset(double x, double y) {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException("HUD offsets must be finite");
            }
            offsetX = x;
            offsetY = y;
        }

        public double x(int screenWidth, int elementWidth) {
            return anchor.x * screenWidth + offsetX - anchor.x * elementWidth;
        }

        public double y(int screenHeight, int elementHeight) {
            return anchor.y * screenHeight + offsetY - anchor.y * elementHeight;
        }
    }

    private final Map<String, Element> elements = new LinkedHashMap<>();

    public Element register(String id, Anchor anchor, double offsetX, double offsetY) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Element id cannot be blank");
        }
        if (elements.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate HUD element: " + id);
        }
        Element element = new Element(id, Objects.requireNonNull(anchor, "anchor"), offsetX, offsetY);
        element.setOffset(offsetX, offsetY);
        elements.put(id, element);
        return element;
    }

    public Element get(String id) {
        return elements.get(id);
    }

    public void resetAll() {
        for (Element element : elements.values()) {
            element.reset();
        }
    }

    public Collection<Element> elements() {
        return ListCopy.copy(elements.values());
    }

    Map<String, Map<String, Object>> snapshot() {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        for (Element element : elements.values()) {
            Map<String, Object> state = new LinkedHashMap<>();
            state.put("anchor", element.anchor.name());
            state.put("x", element.offsetX);
            state.put("y", element.offsetY);
            state.put("scale", (double) element.scale);
            result.put(element.id, state);
        }
        return result;
    }

    void apply(Map<String, Map<String, Object>> saved) {
        if (saved == null) {
            return;
        }
        for (Map.Entry<String, Map<String, Object>> entry : saved.entrySet()) {
            Element element = elements.get(entry.getKey());
            Map<String, Object> state = entry.getValue();
            if (element == null || state == null) {
                continue;
            }
            Object anchor = state.get("anchor");
            if (anchor instanceof String text) {
                try {
                    element.setAnchor(Anchor.valueOf(text));
                } catch (IllegalArgumentException ignored) {
                    // Keep the current anchor for unknown enum values.
                }
            }
            if (state.get("scale") instanceof Number scale && Float.isFinite(scale.floatValue())) {
                element.setScale(scale.floatValue());
            }
            Object x = state.get("x");
            Object y = state.get("y");
            if (x instanceof Number xNumber && y instanceof Number yNumber
                    && Double.isFinite(xNumber.doubleValue()) && Double.isFinite(yNumber.doubleValue())) {
                element.setOffset(xNumber.doubleValue(), yNumber.doubleValue());
            }
        }
    }

    private static final class ListCopy {
        private ListCopy() {
        }

        static <T> Collection<T> copy(Collection<T> values) {
            return java.util.List.copyOf(values);
        }
    }
}
