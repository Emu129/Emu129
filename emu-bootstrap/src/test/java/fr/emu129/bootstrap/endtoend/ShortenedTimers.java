package fr.emu129.bootstrap.endtoend;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import fr.emu129.application.port.out.FightScheduler;

/** Les minuteurs des combats, sauf le prochain quand un test ne veut pas attendre aussi longtemps que les joueurs. */
final class ShortenedTimers implements FightScheduler {

    private final FightScheduler timers;
    private final AtomicReference<Duration> planned = new AtomicReference<>();

    ShortenedTimers(FightScheduler timers) {
        this.timers = timers;
    }

    /** Le prochain minuteur posé durera ce temps-là. */
    void next(Duration delay) {
        planned.set(delay);
    }

    void reset() {
        planned.set(null);
    }

    @Override
    public void schedule(Duration delay, Runnable task) {
        Duration shorter = planned.getAndSet(null);
        timers.schedule(shorter == null ? delay : shorter, task);
    }
}
