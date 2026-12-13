package fr.emu129.infrastructure.event;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.domain.shared.DomainEvent;
import fr.emu129.plugin.api.EventSubscriptions;

/**
 * Bus synchrone : le métier publie (port DomainEventPublisher), les plugins s'abonnent
 * (EventSubscriptions). Un abonné qui plante est journalisé sans bloquer les suivants.
 */
public final class InMemoryEventBus implements DomainEventPublisher, EventSubscriptions {

    private static final Logger LOGGER = LoggerFactory.getLogger(InMemoryEventBus.class);

    private record Subscription(Class<? extends DomainEvent> eventType, int priority, long order,
                                Consumer<DomainEvent> listener) {
    }

    private static final Comparator<Subscription> ORDER =
            Comparator.comparingInt(Subscription::priority).thenComparingLong(Subscription::order);

    private final List<Subscription> subscriptions = new CopyOnWriteArrayList<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public <E extends DomainEvent> void subscribe(Class<E> eventType, int priority, Consumer<? super E> listener) {
        subscriptions.add(new Subscription(eventType, priority, sequence.getAndIncrement(),
                event -> listener.accept(eventType.cast(event))));
        subscriptions.sort(ORDER);
    }

    @Override
    public <E extends DomainEvent> E publish(E event) {
        for (Subscription subscription : subscriptions) {
            if (subscription.eventType().isInstance(event)) {
                notify(subscription, event);
            }
        }
        return event;
    }

    private static void notify(Subscription subscription, DomainEvent event) {
        try {
            subscription.listener().accept(event);
        } catch (RuntimeException failure) {
            LOGGER.error("Listener of {} failed", event.getClass().getSimpleName(), failure);
        }
    }
}
