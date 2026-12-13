package fr.emu129.plugin.api;

import java.util.function.Consumer;

import fr.emu129.domain.shared.DomainEvent;

/** Abonnement aux événements métier. Les abonnés sont appelés par priorité croissante. */
public interface EventSubscriptions {

    int DEFAULT_PRIORITY = 0;

    <E extends DomainEvent> void subscribe(Class<E> eventType, int priority, Consumer<? super E> listener);

    default <E extends DomainEvent> void subscribe(Class<E> eventType, Consumer<? super E> listener) {
        subscribe(eventType, DEFAULT_PRIORITY, listener);
    }
}
