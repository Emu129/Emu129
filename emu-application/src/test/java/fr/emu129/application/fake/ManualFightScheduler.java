package fr.emu129.application.fake;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.out.FightScheduler;

/** Minuteurs que le test déclenche lui-même, dans l'ordre où ils ont été posés. */
public final class ManualFightScheduler implements FightScheduler {

    private final List<Scheduled> pending = new ArrayList<>();

    @Override
    public void schedule(Duration delay, Runnable task) {
        pending.add(new Scheduled(delay, task));
    }

    public List<Duration> delays() {
        return pending.stream().map(Scheduled::delay).toList();
    }

    /** Déclenche le plus ancien minuteur en attente. */
    public void runNext() {
        pending.removeFirst().task().run();
    }

    /** Déclenche le dernier minuteur posé (celui du tour en cours). */
    public void runLatest() {
        pending.removeLast().task().run();
    }

    private record Scheduled(Duration delay, Runnable task) {
    }
}
