package fr.emu129.bootstrap.world;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import fr.emu129.application.port.in.bot.ReportAnomaliesUseCase;
import fr.emu129.application.port.in.bot.RunBotsUseCase;

/**
 * Le battement des bots, sur leur propre fil : s'ils prennent du retard, ni les monstres ni les combats n'attendent. À
 * l'arrêt du serveur, ils quittent le jeu avant que les services ne ferment.
 */
@Component
class BotSchedule implements SmartLifecycle {

    private static final Logger LOGGER = LoggerFactory.getLogger(BotSchedule.class);
    private static final long PERIOD_MILLIS = 500;
    private static final long REPORT_PERIOD_SECONDS = 60;

    private final RunBotsUseCase bots;
    private final ReportAnomaliesUseCase anomalies;
    private ScheduledExecutorService executor;
    /** À part : l'outil de suivi des bugs peut tarder à répondre. */
    private ScheduledExecutorService reports;

    BotSchedule(RunBotsUseCase bots, ReportAnomaliesUseCase anomalies) {
        this.bots = bots;
        this.anomalies = anomalies;
    }

    @Override
    public synchronized void start() {
        executor = singleThread("bots");
        reports = singleThread("bot-reports");
        reports.scheduleWithFixedDelay(this::report, REPORT_PERIOD_SECONDS, REPORT_PERIOD_SECONDS, TimeUnit.SECONDS);
        executor.scheduleWithFixedDelay(this::tick, PERIOD_MILLIS, PERIOD_MILLIS, TimeUnit.MILLISECONDS);
    }

    private static ScheduledExecutorService singleThread(String name) {
        return Executors.newSingleThreadScheduledExecutor(
                task -> Thread.ofPlatform().name(name).daemon().unstarted(task));
    }

    private void report() {
        try {
            anomalies.report();
        } catch (RuntimeException exception) {
            LOGGER.warn("Bot anomalies not saved", exception);
        }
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
        reports.shutdownNow();
        executor.shutdown();
        executor = null;
        bots.stop();
    }

    @Override
    public synchronized boolean isRunning() {
        return executor != null;
    }
}
