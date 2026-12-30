package fr.emu129.application.service.fight;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlacement;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;

/** Ouvre un combat : ses cellules, ses combattants et son temps de placement. */
final class FightOpenings {

    /** Cellules de placement générées par équipe, pour une carte qui n'en a pas. */
    static final int GENERATED_PLACES_PER_TEAM = 8;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final RunningFights fights;
    private final FightFlags flags;
    private final FightSpectators spectators;
    private final Sentries sentries;
    private final FighterFactory fighterFactory;
    private final FightScheduler scheduler;
    private final Clock clock;
    private final RandomGenerator random;
    private final Consumer<RunningFight> beginning;
    private final AtomicInteger nextFightId = new AtomicInteger(1);

    FightOpenings(PresenceRegistry presence, MapRepository maps, RunningFights fights, FightFlags flags,
                  FightSpectators spectators, Sentries sentries, FighterFactory fighterFactory,
                  FightScheduler scheduler, Clock clock, RandomGenerator random, Consumer<RunningFight> beginning) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.spectators = Objects.requireNonNull(spectators, "spectators");
        this.sentries = Objects.requireNonNull(sentries, "sentries");
        this.fighterFactory = Objects.requireNonNull(fighterFactory, "fighterFactory");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
        this.beginning = Objects.requireNonNull(beginning, "beginning");
    }

    boolean free(OnlinePlayer player) {
        return !player.fighting() && player.movement().isEmpty() && player.character().energy().isAlive()
                && !fights.engaged(player.character().id());
    }

    /** Celles de la base, sinon des cellules autour des deux adversaires ; vide si la carte n'a pas la place. */
    Optional<FightPlaces> placesBetween(GameMap map, int attackerCell, int targetCell) {
        MapLayout layout = MapLayout.of(map);
        return maps.findFightPlaces(map.id()).map(stored -> stored.standableOn(layout))
                .filter(stored -> stored.fits(1, 1))
                .or(() -> Optional.of(FightPlacement.around(layout, attackerCell, targetCell,
                        GENERATED_PLACES_PER_TEAM)))
                .filter(chosen -> chosen.fits(1, 1));
    }

    /** Un nouveau combat sans groupe de monstres, en placement. */
    RunningFight open(GameMap map, FightType type, FightPlaces places, List<Fighter> fighters,
                      CharacterId initiatorId) {
        return open(map, type, places, fighters, initiatorId, Optional.empty());
    }

    /** @param group groupe de la carte contre qui l'on se bat, qui y reviendra */
    RunningFight open(GameMap map, FightType type, FightPlaces places, List<Fighter> fighters,
                      CharacterId initiatorId, Optional<MonsterGroup> group) {
        Fight fight = new Fight(nextFightId.getAndIncrement(), map.id(), type, group, places, fighters);
        fight.useCatalog(fighterFactory);
        return new RunningFight(fight, map, new FightGrid(MapLayout.of(map)), initiatorId.value(), clock.instant());
    }

    /** Ce joueur entre dans le combat : sa carte ne le voit plus. */
    void enlist(RunningFight running, OnlinePlayer player) {
        fights.enter(player.character().id(), running);
        sentries.relieve(player.character().id());
        presence.place(player.enteringFight());
        GameNotification gone = new MapNotification.PlayerDisappeared(player.character().id());
        presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(gone));
    }

    /** Les autres joueurs de la carte voient les épées du combat. */
    void showOpening(RunningFight running) {
        spectators.showFightCount(running.map().id());
        fights.notifyMap(running, flags.flagsOf(running));
    }

    /** Le combat commence de lui-même quand le temps de placement est écoulé. */
    void awaitPlacement(RunningFight running) {
        scheduler.schedule(FightService.PLACEMENT_TIME, () -> beginWhenPlaced(running));
    }

    /** Fin du temps de placement, si le combat n'a pas déjà commencé. */
    void beginWhenPlaced(RunningFight running) {
        synchronized (running) {
            if (running.active() && running.fight().state() == Fight.State.PLACEMENT) {
                beginning.accept(running);
            }
        }
    }

    List<Integer> shuffled(List<Integer> cells) {
        List<Integer> copy = new ArrayList<>(cells);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Integer swapped = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, swapped);
        }
        return copy;
    }
}
