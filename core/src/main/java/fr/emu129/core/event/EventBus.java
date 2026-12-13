package fr.emu129.core.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bus d'événements synchrone du domaine. C'est le point d'accroche principal des plugins :
 * le cœur publie, les plugins s'abonnent.
 *
 * <p>Les abonnés sont appelés dans l'ordre de priorité croissante, puis d'inscription.
 * Une exception chez un abonné est journalisée et n'empêche pas les suivants.
 */
public final class EventBus {

    private static final Logger log = LoggerFactory.getLogger(EventBus.class);

    private record Subscription<E>(Class<E> type, int priority, Consumer<? super E> listener, long order) {
    }

    private final Map<Class<?>, List<Subscription<?>>> subscriptions = new ConcurrentHashMap<>();
    private long counter;

    public <E extends GameEvent> void subscribe(Class<E> type, Consumer<? super E> listener) {
        subscribe(type, 0, listener);
    }

    public synchronized <E extends GameEvent> void subscribe(Class<E> type, int priority, Consumer<? super E> listener) {
        List<Subscription<?>> list = subscriptions.computeIfAbsent(type, t -> new CopyOnWriteArrayList<>());
        list.add(new Subscription<>(type, priority, listener, counter++));
        list.sort((a, b) -> a.priority() != b.priority()
                ? Integer.compare(a.priority(), b.priority())
                : Long.compare(a.order(), b.order()));
    }

    /** Publie l'événement et le renvoie, pour pouvoir lire ses champs modifiés ou son annulation. */
    public <E extends GameEvent> E publish(E event) {
        for (Map.Entry<Class<?>, List<Subscription<?>>> entry : subscriptions.entrySet()) {
            if (!entry.getKey().isInstance(event)) {
                continue;
            }
            for (Subscription<?> subscription : entry.getValue()) {
                deliver(subscription, event);
            }
        }
        return event;
    }

    @SuppressWarnings("unchecked")
    private static <E> void deliver(Subscription<E> subscription, Object event) {
        try {
            subscription.listener().accept((E) event);
        } catch (RuntimeException e) {
            log.error("Un abonné à {} a échoué", subscription.type().getSimpleName(), e);
        }
    }
}
