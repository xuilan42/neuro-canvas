package com.example.neurocanvas.port.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventBusTest {
    private record Ping(int value) {
    }

    private record Pong(String text) {
    }

    @Test
    void subscribersReceiveMatchingEvents() {
        EventBus bus = new EventBus();
        List<Integer> received = new ArrayList<>();
        bus.subscribe(Ping.class, event -> received.add(event.value()));

        bus.post(new Ping(7));
        bus.post(new Pong("ignored"));
        bus.post(new Ping(9));

        assertEquals(List.of(7, 9), received);
    }

    @Test
    void cancelledSubscriptionStopsDelivery() {
        EventBus bus = new EventBus();
        List<Integer> received = new ArrayList<>();
        EventBus.Subscription subscription = bus.subscribe(Ping.class, event -> received.add(event.value()));

        bus.post(new Ping(1));
        subscription.cancel();
        bus.post(new Ping(2));

        assertEquals(List.of(1), received);
    }

    @Test
    void clearDropsAllListeners() {
        EventBus bus = new EventBus();
        List<Integer> received = new ArrayList<>();
        bus.subscribe(Ping.class, event -> received.add(event.value()));

        bus.clear();
        bus.post(new Ping(3));

        assertEquals(List.of(), received);
    }
}
