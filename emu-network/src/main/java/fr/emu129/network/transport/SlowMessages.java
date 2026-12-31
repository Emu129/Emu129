package fr.emu129.network.transport;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Repère les messages dont le traitement dure : pendant ce temps, le serveur reste muet pour les joueurs du même fil.
 * Un message encore en cours est noté avec l'endroit où son fil attend (verrou, base de données…), qu'on ne peut plus
 * connaître une fois l'attente finie.
 */
final class SlowMessages {

    private static final Logger LOGGER = LoggerFactory.getLogger(SlowMessages.class);
    private static final Duration SLOW = Duration.ofSeconds(1);

    private final LongSupplier nanoTime;
    private final Map<Thread, Handling> current = new ConcurrentHashMap<>();

    SlowMessages() {
        this(System::nanoTime);
    }

    SlowMessages(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
    }

    /** Traite un message, et note sa durée si elle est longue. */
    void time(String serverName, String remoteAddress, String message, Runnable handling) {
        Handling started = new Handling(serverName, remoteAddress, message, nanoTime.getAsLong());
        current.put(Thread.currentThread(), started);
        try {
            handling.run();
        } finally {
            current.remove(Thread.currentThread());
            Duration duration = since(started);
            if (duration.compareTo(SLOW) >= 0) {
                LOGGER.warn("[{}] {} waited {} ms for '{}'", serverName, remoteAddress, duration.toMillis(),
                        PacketSecrets.maskReceived(message));
            }
        }
    }

    /** À appeler régulièrement, depuis un fil qui ne traite pas de messages. Chaque message n'est noté qu'une fois. */
    void inspect() {
        current.forEach((thread, handling) -> {
            if (!handling.reported && since(handling).compareTo(SLOW) >= 0) {
                handling.reported = true;
                Throwable place = new Throwable("Where " + thread.getName() + " is waiting");
                place.setStackTrace(thread.getStackTrace());
                LOGGER.warn("[{}] {} is still waiting for '{}'", handling.serverName, handling.remoteAddress,
                        PacketSecrets.maskReceived(handling.message), place);
            }
        });
    }

    private Duration since(Handling handling) {
        return Duration.ofNanos(nanoTime.getAsLong() - handling.startedAt);
    }

    private static final class Handling {
        private final String serverName;
        private final String remoteAddress;
        private final String message;
        private final long startedAt;
        /** Lu et écrit par le seul fil qui inspecte. */
        private boolean reported;

        private Handling(String serverName, String remoteAddress, String message, long startedAt) {
            this.serverName = serverName;
            this.remoteAddress = remoteAddress;
            this.message = message;
            this.startedAt = startedAt;
        }
    }
}
