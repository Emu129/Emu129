package fr.emu129.infrastructure.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.shared.DomainEvent;

class InMemoryEventBusTest {

    private record Ping(String value) implements DomainEvent {
    }

    @Test
    void callsListenersByPriorityThenRegistrationOrder() {
        InMemoryEventBus bus = new InMemoryEventBus();
        List<String> calls = new ArrayList<>();
        bus.subscribe(Ping.class, 5, event -> calls.add("late"));
        bus.subscribe(Ping.class, event -> calls.add("first"));
        bus.subscribe(Ping.class, event -> calls.add("second"));
        bus.subscribe(DomainEvent.class, -1, event -> calls.add("any"));

        bus.publish(new Ping("x"));

        assertThat(calls).containsExactly("any", "first", "second", "late");
    }

    @Test
    void failingListenerDoesNotStopOthers() {
        InMemoryEventBus bus = new InMemoryEventBus();
        List<String> calls = new ArrayList<>();
        bus.subscribe(Ping.class, event -> {
            throw new IllegalStateException("boom");
        });
        bus.subscribe(Ping.class, event -> calls.add(event.value()));

        bus.publish(new Ping("ok"));

        assertThat(calls).containsExactly("ok");
    }
}
