package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PlayerConnection;

public final class RecordingConnection implements PlayerConnection {

    private final List<GameNotification> received = new ArrayList<>();

    private Predicate<GameNotification> failure = notification -> false;

    /** La prochaine notification de ce genre échoue, une seule fois. */
    public void failOnceOn(Predicate<GameNotification> notification) {
        failure = notification;
    }

    @Override
    public void notify(GameNotification notification) {
        if (failure.test(notification)) {
            failure = other -> false;
            throw new IllegalStateException("Simulated failure on " + notification);
        }
        received.add(notification);
    }

    public List<GameNotification> received() {
        return received;
    }
}
