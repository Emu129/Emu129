package fr.emu129.bootstrap.world;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import fr.emu129.application.port.in.bot.RunBotsUseCase;

/**
 * Le battement des bots, sur leur propre fil : s'ils prennent du retard, ni les monstres ni les combats n'attendent. À
 * l'arrêt du serveur, ils quittent le jeu avant que les services ne ferment.
 */
@Component
class BotSchedule implements SmartLifecycle {

    private static final Logger LOGGER = LoggerFactory.getLogger(BotSchedule.class);
    private static final long PERIOD_MILLIS = 500;

    private final RunBotsUseCase bots;
    private ScheduledExecutorService executor;

    BotSchedule(RunBotsUseCase bots) {
        this.bots = bots;
    }

    @Override
    public synchronized void start() {
        executor = Executors.newSingleThreadScheduledExecutor(
                task -> Thread.ofPlatform().name("bots").daemon().unstarted(task));
        executor.scheduleWithFixedDelay(this::tick, PERIOD_MILLIS, PERIOD_MILLIS, TimeUnit.MILLISECONDS);
    }

    private void tick() {
        try {
            bots.tick();
        } catch (RuntimeException exception) {
            LOGGER.warn("Bots tick failed", exception);
        }
    }

    @Override
    public synchronized void stop() {
        executor.shutdown();
        executor = null;
        bots.stop();
    }

    @Override
    public synchronized boolean isRunning() {
        return executor != null;
    }
}
