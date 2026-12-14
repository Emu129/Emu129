package fr.emu129.infrastructure.schedule;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.FightScheduler;

/** Minuteurs des combats sur un fil dédié ; une tâche qui échoue est notée sans arrêter les suivantes. */
public final class ExecutorFightScheduler implements FightScheduler, AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(ExecutorFightScheduler.class);

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "fight-timers");
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public void schedule(Duration delay, Runnable task) {
        Objects.requireNonNull(task, "task");
        executor.schedule(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                LOGGER.error("Fight timer failed", e);
            }
        }, delay.toMillis(), TimeUnit.MILLISECONDS);
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
