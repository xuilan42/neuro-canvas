package com.example.neurocanvas.port.core;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Typed synchronous publish/subscribe bus shared by the ported modules. */
public final class EventBus {
    private static final Logger LOGGER = Logger.getLogger("neurocanvas");

    private final Map<Class<?>, List<Consumer<?>>> listeners = new ConcurrentHashMap<>();

    public <T> Subscription subscribe(Class<T> eventType, Consumer<T> listener) {
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(listener, "listener");
        List<Consumer<?>> bucket = listeners.computeIfAbsent(eventType, ignored -> new CopyOnWriteArrayList<>());
        bucket.add(listener);
        return () -> {
            bucket.remove(listener);
            if (bucket.isEmpty()) {
                listeners.remove(eventType, bucket);
            }
        };
    }

    public <T> void post(T event) {
        Objects.requireNonNull(event, "event");
        List<Consumer<?>> bucket = listeners.get(event.getClass());
        if (bucket == null) {
            return;
        }
        for (Consumer<?> listener : bucket) {
            try {
                @SuppressWarnings("unchecked")
                Consumer<T> consumer = (Consumer<T>) listener;
                consumer.accept(event);
            } catch (RuntimeException exception) {
                // One broken module must not take down the tick, HUD or the remaining listeners.
                LOGGER.log(Level.WARNING, "Event listener failed for " + event.getClass().getSimpleName(), exception);
            }
        }
    }

    public void clear() {
        listeners.clear();
    }

    @FunctionalInterface
    public interface Subscription {
        void cancel();
    }
}
