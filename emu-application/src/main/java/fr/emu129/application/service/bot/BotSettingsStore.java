package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import fr.emu129.application.port.out.BotSettingsRepository;
import fr.emu129.domain.bot.BotSettings;

/** Les réglages en vigueur, relus de temps en temps : un changement fait en base s'applique sans redémarrer. */
public final class BotSettingsStore {

    private final BotSettingsRepository repository;
    private volatile BotSettings current;
    private Instant readAt = Instant.MIN;

    public BotSettingsStore(BotSettingsRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public BotSettings current() {
        BotSettings known = current;
        return known == null ? reload() : known;
    }

    private synchronized BotSettings reload() {
        current = repository.load();
        return current;
    }

    synchronized BotSettings freshWithin(Duration age, Instant now) {
        if (current == null || Duration.between(readAt, now).compareTo(age) >= 0) {
            reload();
            readAt = now;
        }
        return current;
    }

    synchronized void save(BotSettings settings) {
        repository.save(settings);
        current = settings;
    }
}
