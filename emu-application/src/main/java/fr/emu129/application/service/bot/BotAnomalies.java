package fr.emu129.application.service.bot;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import fr.emu129.application.port.out.BotAnomalyRepository;
import fr.emu129.domain.bot.BotAnomaly;

/**
 * Les anomalies relevées. Une erreur peut revenir cent fois par minute : elles sont comptées en mémoire, et enregistrées de
 * temps en temps.
 */
public final class BotAnomalies {

    /** Au-delà, la plus ancienne laisse sa place. */
    static final int MAX_KEPT = 500;

    private final BotAnomalyRepository repository;
    private final Map<Key, BotAnomaly> known = new LinkedHashMap<>();
    private final Set<Key> unsaved = new HashSet<>();
    private boolean loaded;

    public BotAnomalies(BotAnomalyRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    private record Key(BotAnomaly.Kind kind, String subject) {

        static Key of(BotAnomaly anomaly) {
            return new Key(anomaly.kind(), anomaly.subject());
        }
    }

    private void load() {
        if (!loaded) {
            repository.findAll().forEach(anomaly -> known.put(Key.of(anomaly), anomaly));
            loaded = true;
        }
    }

    /** @param extract demandé la première fois seulement */
    synchronized void seen(BotAnomaly.Kind kind, String subject, String summary, Supplier<String> extract, Instant now) {
        load();
        Key key = new Key(kind, subject);
        BotAnomaly before = known.get(key);
        if (before == null && known.size() >= MAX_KEPT) {
            known.values().stream().min(Comparator.comparing(BotAnomaly::lastSeen)).ifPresent(oldest -> {
                known.remove(Key.of(oldest));
                unsaved.remove(Key.of(oldest));
                repository.remove(oldest);
            });
        }
        known.put(key, before == null ? new BotAnomaly(kind, subject, summary, extract.get(), now) : before.again(now));
        unsaved.add(key);
    }

    synchronized Collection<BotAnomaly> all() {
        load();
        return List.copyOf(known.values());
    }

    /** Elle a pu revenir, ou être oubliée, le temps de la signaler. */
    synchronized void follow(BotAnomaly reported, BotAnomaly.Ticket ticket) {
        Key key = Key.of(reported);
        if (known.computeIfPresent(key, (same, current) -> current.followedBy(ticket)) != null) {
            unsaved.add(key);
            save();
        }
    }

    synchronized void save() {
        for (Key key : List.copyOf(unsaved)) {
            repository.save(known.get(key));
            unsaved.remove(key);
        }
    }

    synchronized void forgetAll() {
        repository.removeAll();
        known.clear();
        unsaved.clear();
        loaded = true;
    }
}
