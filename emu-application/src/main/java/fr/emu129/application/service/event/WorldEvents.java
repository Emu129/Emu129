package fr.emu129.application.service.event;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.WorldEvent;

/**
 * Les événements de l'année : lesquels ont lieu en ce moment, d'après leurs réglages et la date en France. Un maître du
 * jeu peut en lancer ou en couper un jusqu'au prochain démarrage, ou en lancer un pour un temps donné.
 */
public final class WorldEvents {

    private static final System.Logger LOGGER = System.getLogger(WorldEvents.class.getName());
    private static final ZoneId ZONE = ZoneId.of("Europe/Paris");
    static final Duration CHECK_EVERY = Duration.ofMinutes(1);

    private final Map<WorldEvent, EventSchedule> schedules;
    /** Jusqu'à quand dure chaque événement lancé pour un temps donné. */
    private final Map<WorldEvent, Instant> launched = new EnumMap<>(WorldEvent.class);
    private final Set<WorldEvent> running = EnumSet.noneOf(WorldEvent.class);
    private final Clock clock;
    private final FightScheduler scheduler;
    private final List<Consumer<WorldEvent>> listeners = new CopyOnWriteArrayList<>();

    /** @param schedules quand a lieu chaque événement ; celui qui n'y est pas n'a jamais lieu */
    public WorldEvents(Map<WorldEvent, EventSchedule> schedules, Clock clock, FightScheduler scheduler) {
        this.schedules = new EnumMap<>(WorldEvent.class);
        this.schedules.putAll(schedules);
        this.clock = Objects.requireNonNull(clock, "clock");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.running.addAll(due());
    }

    /** @param listener prévenu de l'événement qui vient de commencer ou de finir */
    public void onChange(Consumer<WorldEvent> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public synchronized boolean isRunning(WorldEvent event) {
        return running.contains(event);
    }

    /** Regarde chaque minute si un événement commence ou finit. */
    public void watch() {
        scheduler.schedule(CHECK_EVERY, () -> {
            try {
                refresh();
            } finally {
                watch();
            }
        });
    }

    /** Lance un événement pour ce temps, à compter de maintenant ; il retrouve ensuite le réglage qu'il avait. */
    public void launch(WorldEvent event, Duration duration) {
        synchronized (this) {
            if (!schedules.containsKey(event)) {
                return;
            }
            launched.put(event, clock.instant().plus(duration));
        }
        refresh();
        scheduler.schedule(duration, this::refresh);
    }

    /** Le temps qui reste à un événement lancé pour un temps donné. */
    public synchronized Optional<Duration> remaining(WorldEvent event) {
        return Optional.ofNullable(launched.get(event)).map(until -> Duration.between(clock.instant(), until))
                .filter(Duration::isPositive);
    }

    /** Lance ou coupe un événement, ou lui fait suivre à nouveau sa saison. */
    public void choose(WorldEvent event, EventSchedule.Mode mode) {
        synchronized (this) {
            launched.remove(event);
            schedules.computeIfPresent(event, (chosen, schedule) -> schedule.withMode(mode));
        }
        refresh();
    }

    /** Quand a lieu chaque événement. */
    public synchronized Map<WorldEvent, EventSchedule> schedules() {
        return Map.copyOf(schedules);
    }

    void refresh() {
        Set<WorldEvent> changed = EnumSet.noneOf(WorldEvent.class);
        synchronized (this) {
            Set<WorldEvent> due = due();
            for (WorldEvent event : WorldEvent.values()) {
                if (due.contains(event) != running.contains(event)) {
                    changed.add(event);
                }
            }
            running.clear();
            running.addAll(due);
        }
        changed.forEach(event -> {
            LOGGER.log(System.Logger.Level.INFO, "Événement " + event.title()
                    + (isRunning(event) ? " : commence" : " : finit"));
            listeners.forEach(listener -> listener.accept(event));
        });
    }

    /** La date en France, celle qui fait commencer et finir les événements. */
    LocalDate today() {
        return LocalDate.ofInstant(clock.instant(), ZONE);
    }

    private Set<WorldEvent> due() {
        LocalDate today = today();
        Set<WorldEvent> due = EnumSet.noneOf(WorldEvent.class);
        schedules.forEach((event, schedule) -> {
            if (schedule.runsOn(today) || remaining(event).isPresent()) {
                due.add(event);
            }
        });
        return due;
    }
}
