package fr.emu129.server.net;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Aiguille un message vers son gestionnaire selon son préfixe (AT, AL, AA…).
 * Le préfixe le plus long l'emporte, ce qui permet d'avoir "GA" et "GA001" à la fois.
 *
 * @param <S> la session du serveur concerné
 */
public final class PacketRouter<S> {

    @FunctionalInterface
    public interface Handler<S> {
        /** @param body le message sans son préfixe */
        void handle(S session, String body);
    }

    private record Route<S>(String prefix, Handler<S> handler) {
    }

    private final List<Route<S>> routes = new ArrayList<>();

    public PacketRouter<S> on(String prefix, Handler<S> handler) {
        routes.add(new Route<>(prefix, handler));
        routes.sort(Comparator.comparingInt((Route<S> r) -> r.prefix().length()).reversed());
        return this;
    }

    /** @return false si aucun gestionnaire ne correspond */
    public boolean dispatch(S session, String packet) {
        for (Route<S> route : routes) {
            if (packet.startsWith(route.prefix())) {
                route.handler().handle(session, packet.substring(route.prefix().length()));
                return true;
            }
        }
        return false;
    }
}
