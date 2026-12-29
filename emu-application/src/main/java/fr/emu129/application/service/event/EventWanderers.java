package fr.emu129.application.service.event;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.EventRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MapRenewal;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.character.CharacterId;

/**
 * Les monstres uniques des événements, comme le Jack'O Lent et Terne : chacun mène un groupe quelque part dans ses
 * sous-zones et, vaincu, reparaît dix minutes plus tard ailleurs, tant que l'événement a lieu.
 */
public final class EventWanderers {

    static final Duration RETURN_TIME = Duration.ofMinutes(10);
    /** S'il est en combat quand l'événement finit, on revient le chercher. */
    static final Duration RETRY_TIME = Duration.ofMinutes(1);

    private final WorldEvents events;
    private final MapPopulations populations;
    private final MapRepository maps;
    private final MapRenewal renewal;
    private final FightScheduler scheduler;
    private final RandomGenerator random;
    private final Map<Integer, Wanderer> wanderers = new HashMap<>();
    private final Map<Integer, Integer> mapByWanderer = new HashMap<>();

    public EventWanderers(WorldEvents events, EventRepository repository, MapPopulations populations, MapRepository maps,
                          PresenceRegistry presence, FightScheduler scheduler, RandomGenerator random) {
        this.events = Objects.requireNonNull(events, "events");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.renewal = new MapRenewal(populations, presence);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.random = Objects.requireNonNull(random, "random");
        for (WorldEvent event : WorldEvent.values()) {
            repository.findWanderers(event).forEach((monster, places) ->
                    wanderers.put(monster, new Wanderer(event, List.copyOf(places))));
        }
    }

    private record Wanderer(WorldEvent event, List<Integer> maps) {
    }

    /** Place ceux dont l'événement a déjà lieu. */
    public void release() {
        wanderers.keySet().forEach(this::place);
    }

    /** L'événement commence ou finit. */
    public void changed(WorldEvent event) {
        wanderers.forEach((monster, wanderer) -> {
            if (wanderer.event() == event) {
                if (events.isRunning(event)) {
                    place(monster);
                } else {
                    dismiss(monster);
                }
            }
        });
    }

    /** Un joueur a vaincu ces monstres. */
    public void defeated(CharacterId winner, Map<Integer, Integer> species) {
        species.keySet().stream().filter(this::leftItsMap)
                .forEach(monster -> scheduler.schedule(RETURN_TIME, () -> place(monster)));
    }

    /** La carte où se tient ce monstre ; pour les maîtres du jeu. */
    public synchronized Map<Integer, Integer> places() {
        return Map.copyOf(mapByWanderer);
    }

    /** Vrai une seule fois par défaite, quel que soit le nombre de vainqueurs. */
    private synchronized boolean leftItsMap(int monster) {
        Integer map = mapByWanderer.get(monster);
        return map != null && !standsOn(map, monster) && mapByWanderer.remove(monster, map);
    }

    private boolean standsOn(int mapId, int monster) {
        return populations.ifPopulated(mapId).stream().flatMap(population -> population.monsterGroups().stream())
                .anyMatch(group -> group.members().stream().anyMatch(member -> member.monster().id() == monster));
    }

    private synchronized void place(int monster) {
        Wanderer wanderer = wanderers.get(monster);
        if (!events.isRunning(wanderer.event()) || mapByWanderer.containsKey(monster) || wanderer.maps().isEmpty()) {
            return;
        }
        int chosen = wanderer.maps().get(random.nextInt(wanderer.maps().size()));
        maps.findById(chosen).ifPresent(map -> populations.addGroupLedBy(map, monster, random).ifPresent(group -> {
            mapByWanderer.put(monster, chosen);
            renewal.appeared(map, group);
        }));
    }

    private synchronized void dismiss(int monster) {
        Integer place = mapByWanderer.get(monster);
        if (place == null || events.isRunning(wanderers.get(monster).event())) {
            return;
        }
        maps.findById(place).ifPresent(map -> populations.removeGroupLedBy(place, monster).ifPresentOrElse(group -> {
            mapByWanderer.remove(monster);
            renewal.removed(map, group);
        }, () -> scheduler.schedule(RETRY_TIME, () -> dismiss(monster))));
    }
}
