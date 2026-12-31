package fr.emu129.infrastructure.bot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.BotLog;

/** Démarrages, arrêts et erreurs des bots, dans le journal du serveur. */
public final class Slf4jBotLog implements BotLog {

    private static final Logger LOGGER = LoggerFactory.getLogger(Slf4jBotLog.class);

    @Override
    public void started(int target) {
        LOGGER.info("Bots switched on, {} wanted right now", target);
    }

    @Override
    public void stopped(int removed) {
        LOGGER.info("Bots switched off, {} removed", removed);
    }

    @Override
    public void failed(String botName, RuntimeException failure) {
        LOGGER.warn("Bot {} failed and leaves the game", botName, failure);
    }

    @Override
    public void reportFailed(RuntimeException failure) {
        LOGGER.warn("Bot anomalies not reported, next try later: {}", failure.getMessage());
    }
}
