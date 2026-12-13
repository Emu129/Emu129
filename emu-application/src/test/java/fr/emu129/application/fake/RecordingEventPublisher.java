package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.domain.shared.DomainEvent;

/** Garde la trace des événements publiés et permet de simuler un abonné (un plugin). */
public final class RecordingEventPublisher implements DomainEventPublisher {

    private final List<DomainEvent> published = new ArrayList<>();
    private final List<Consumer<DomainEvent>> listeners = new ArrayList<>();

    @Override
    public <E extends DomainEvent> E publish(E event) {
        listeners.forEach(listener -> listener.accept(event));
        published.add(event);
        return event;
    }

    public <E extends DomainEvent> void onEvent(Class<E> type, Consumer<E> listener) {
        listeners.add(event -> {
            if (type.isInstance(event)) {
                listener.accept(type.cast(event));
            }
        });
    }

    public List<DomainEvent> published() {
        return List.copyOf(published);
    }
}
