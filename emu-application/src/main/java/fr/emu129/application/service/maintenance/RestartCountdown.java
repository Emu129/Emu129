package fr.emu129.application.service.maintenance;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.ServerRestarter;

/** Le redémarrage décidé par un maître du jeu : un compte à rebours annoncé à tous, puis l'arrêt du serveur. */
public final class RestartCountdown {

    /** Temps restants, en secondes, où l'annonce est répétée. */
    private static final List<Integer> REMINDERS = List.of(3600, 1800, 900, 600, 300, 120, 60, 30, 10, 5, 4, 3, 2, 1);
    private static final int MINUTE = 60;

    private final PresenceRegistry presence;
    private final FightScheduler scheduler;
    private final ServerRestarter restarter;
    /** Le compte à rebours en cours : un minuteur posé par un autre ne fait plus rien. */
    private Object current;

    public RestartCountdown(PresenceRegistry presence, FightScheduler scheduler, ServerRestarter restarter) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.restarter = Objects.requireNonNull(restarter, "restarter");
    }

    /**
     * Lance le compte à rebours ; il remplace celui en cours.
     *
     * @param seconds temps avant l'arrêt ; zéro pour redémarrer sans attendre
     */
    public synchronized void start(int seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("Negative delay: " + seconds);
        }
        current = new Object();
        tick(current, seconds);
    }

    /** @return faux si aucun redémarrage n'était prévu */
    public synchronized boolean cancel() {
        if (current == null) {
            return false;
        }
        current = null;
        announce("Le redémarrage du serveur est annulé.");
        return true;
    }

    private synchronized void tick(Object countdown, int left) {
        if (countdown != current) {
            return;
        }
        if (left == 0) {
            current = null;
            restarter.restart();
            return;
        }
        announce("Pour des raisons de maintenance, le serveur redémarrera dans " + describe(left) + ".");
        int next = REMINDERS.stream().filter(reminder -> reminder < left).findFirst().orElse(0);
        scheduler.schedule(Duration.ofSeconds((long) left - next), () -> tick(countdown, next));
    }

    private void announce(String text) {
        presence.all().forEach(player -> player.connection().notify(new ChatNotification.Announcement(text)));
    }

    /** Un temps en toutes lettres, comme « 1 heure 30 minutes ». */
    public static String describe(int seconds) {
        return Stream.of(count(seconds / MINUTE / MINUTE, "heure"), count(seconds / MINUTE % MINUTE, "minute"),
                count(seconds % MINUTE, "seconde")).filter(part -> !part.isEmpty()).collect(Collectors.joining(" "));
    }

    private static String count(int number, String unit) {
        return number == 0 ? "" : number + " " + unit + (number > 1 ? "s" : "");
    }
}
