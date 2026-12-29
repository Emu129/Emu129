package fr.emu129.application.service.event;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.EventRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MapRenewal;
import fr.emu129.domain.calendar.EggHunt;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.world.GameMap;

/**
 * Les Krokilles de la presqu'île des Dragoeufs : chacune mène un groupe. Quand la dernière est détruite, Grozilla et
 * Grasmera s'éveillent ensemble quelque part sur la presqu'île ; eux vaincus, de nouvelles Krokilles apparaissent.
 */
public final class EggHunts {

    static final Duration NEW_EGGS_AFTER = Duration.ofMinutes(10);
    /** Un groupe en combat quand l'événement finit : on revient le chercher. */
    static final Duration RETRY_TIME = Duration.ofMinutes(1);

    private final WorldEvents events;
    private final MapPopulations populations;
    private final MapRepository maps;
    private final PresenceRegistry presence;
    private final MapRenewal renewal;
    private final FightScheduler scheduler;
    private final RandomGenerator random;
    private final Map<WorldEvent, Hunt> hunts = new HashMap<>();

    public EggHunts(WorldEvents events, EventRepository repository, MapPopulations populations, MapRepository maps,
                    PresenceRegistry presence, FightScheduler scheduler, RandomGenerator random) {
        this.events = Objects.requireNonNull(events, "events");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.renewal = new MapRenewal(populations, presence);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.random = Objects.requireNonNull(random, "random");
        for (WorldEvent event : WorldEvent.values()) {
            repository.findEggHunt(event).ifPresent(rules -> hunts.put(event, new Hunt(event, rules)));
        }
    }

    /** Où en est une chasse : les cartes des œufs qui restent, ou celle où se tiennent ceux qu'ils ont éveillés. */
    private static final class Hunt {

        private final WorldEvent event;
        private final EggHunt rules;
        private final TreeSet<Integer> eggs = new TreeSet<>();
        private Integer awakeOn;

        Hunt(WorldEvent event, EggHunt rules) {
            this.event = event;
            this.rules = rules;
        }

        boolean idle() {
            return eggs.isEmpty() && awakeOn == null;
        }
    }

    /** Sème les œufs des événements qui ont déjà lieu. */
    public synchronized void release() {
        hunts.values().forEach(this::layEggs);
    }

    /** L'événement commence ou finit. */
    public synchronized void changed(WorldEvent event) {
        Hunt hunt = hunts.get(event);
        if (hunt == null) {
            return;
        }
        if (events.isRunning(event)) {
            layEggs(hunt);
        } else {
            clear(hunt);
        }
    }

    /** Un joueur a vaincu ces monstres, sur la carte où il se tient encore. */
    public synchronized void defeated(CharacterId winner, Map<Integer, Integer> species) {
        Optional<Integer> map = presence.find(winner).map(OnlinePlayer::mapId);
        if (map.isEmpty()) {
            return;
        }
        for (Hunt hunt : hunts.values()) {
            // Une seule fois par combat, quel que soit le nombre de vainqueurs : l'œuf ou les dragons n'y sont plus
            if (species.containsKey(hunt.rules.eggId()) && hunt.eggs.remove(map.get())) {
                if (hunt.eggs.isEmpty()) {
                    awaken(hunt);
                }
            } else if (map.get().equals(hunt.awakeOn) && species.containsKey(hunt.rules.sleepers().getFirst())) {
                hunt.awakeOn = null;
                scheduler.schedule(NEW_EGGS_AFTER, () -> layEggsAgain(hunt));
            }
        }
    }

    /** Où en sont les chasses en cours ; pour les maîtres du jeu. */
    public synchronized List<String> progress() {
        return hunts.values().stream().filter(hunt -> !hunt.idle()).map(hunt -> hunt.awakeOn == null
                ? hunt.event.title() + " : œufs sur les cartes " + hunt.eggs
                : hunt.event.title() + " : éveil sur la carte " + hunt.awakeOn).toList();
    }

    private synchronized void layEggsAgain(Hunt hunt) {
        layEggs(hunt);
    }

    private void layEggs(Hunt hunt) {
        if (!events.isRunning(hunt.event) || !hunt.idle()) {
            return;
        }
        for (EggHunt.Clutch clutch : hunt.rules.clutches()) {
            List<Integer> places = new ArrayList<>(clutch.maps());
            Collections.shuffle(places, random);
            places.stream().filter(place -> layEgg(hunt, place)).limit(clutch.eggs()).forEach(hunt.eggs::add);
        }
    }

    private boolean layEgg(Hunt hunt, int mapId) {
        return maps.findById(mapId).flatMap(map -> show(map, populations.addGroupLedBy(map, hunt.rules.eggId(), random)))
                .isPresent();
    }

    private void awaken(Hunt hunt) {
        if (!events.isRunning(hunt.event)) {
            return;
        }
        List<Integer> places = new ArrayList<>(hunt.rules.lairs());
        Collections.shuffle(places, random);
        for (int place : places) {
            Optional<MonsterGroup> group = maps.findById(place).flatMap(map ->
                    show(map, populations.addGroupOf(map, hunt.rules.sleepers(), random)));
            if (group.isPresent()) {
                hunt.awakeOn = place;
                announce(maps.findById(place).orElseThrow(), group.get());
                return;
            }
        }
    }

    private Optional<MonsterGroup> show(GameMap map, Optional<MonsterGroup> group) {
        group.ifPresent(appeared -> renewal.appeared(map, appeared));
        return group;
    }

    private void announce(GameMap map, MonsterGroup group) {
        String names = String.join(" et ", group.members().stream().map(member -> member.monster().name()).toList());
        ChatNotification.Announcement news = new ChatNotification.Announcement("La dernière Krokille est détruite : "
                + names + " s'éveillent en [" + map.coordinates().x() + "," + map.coordinates().y() + "] !");
        presence.all().forEach(player -> player.connection().notify(news));
    }

    private synchronized void clearAgain(Hunt hunt) {
        if (!events.isRunning(hunt.event)) {
            clear(hunt);
        }
    }

    private void clear(Hunt hunt) {
        hunt.eggs.removeIf(place -> remove(place, hunt.rules.eggId()));
        if (hunt.awakeOn != null && remove(hunt.awakeOn, hunt.rules.sleepers().getFirst())) {
            hunt.awakeOn = null;
        }
        if (!hunt.idle()) {
            scheduler.schedule(RETRY_TIME, () -> clearAgain(hunt));
        }
    }

    private boolean remove(int mapId, int leader) {
        Optional<MonsterGroup> removed = populations.removeGroupLedBy(mapId, leader);
        removed.ifPresent(group -> renewal.removed(maps.findById(mapId).orElseThrow(), group));
        return removed.isPresent();
    }
}
