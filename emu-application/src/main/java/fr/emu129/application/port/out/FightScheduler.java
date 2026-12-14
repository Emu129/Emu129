package fr.emu129.application.port.out;

import java.time.Duration;

/** Minuteurs des combats : fin du placement, fin d'un tour. */
public interface FightScheduler {

    /** Lance la tâche une fois, après ce délai, sur un autre fil. */
    void schedule(Duration delay, Runnable task);
}
