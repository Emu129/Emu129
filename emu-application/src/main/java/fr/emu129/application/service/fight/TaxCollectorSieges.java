package fr.emu129.application.service.fight;

import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.guild.TaxCollectorBattles;
import fr.emu129.application.service.guild.TaxCollectorProfile;
import fr.emu129.application.service.guild.TaxCollectorWatch;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.world.GameMap;

/**
 * Attaques de percepteurs. L'attaquant se place tout de suite, d'autres le rejoignent par les épées ; pendant ce temps,
 * les membres de la guilde s'inscrivent depuis leur fenêtre. À la fin des inscriptions, ils sont amenés sur la carte et
 * ont un court moment pour se placer.
 */
public final class TaxCollectorSieges implements TaxCollectorBattles {

    /** Temps qu'ont les membres de la guilde pour s'inscrire. */
    public static final Duration RECRUITMENT_TIME = FightService.PLACEMENT_TIME;
    /** Temps qu'ont ensuite les défenseurs pour se placer. */
    public static final Duration DEFENCE_PLACEMENT_TIME = Duration.ofSeconds(15);

    private final FightService fights;
    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final FighterFactory fighters;
    private final FightScheduler scheduler;
    private final Clock clock;
    private final Map<TaxCollectorId, RunningFight> sieges = new ConcurrentHashMap<>();
    /** Défenseurs inscrits, et le percepteur que chacun attend de défendre. */
    private final Map<CharacterId, TaxCollectorId> defending = new ConcurrentHashMap<>();
    private volatile TaxCollectorWatch watch;

    TaxCollectorSieges(FightService fights, PresenceRegistry presence, MapRepository maps, FighterFactory fighters,
                       FightScheduler scheduler, Clock clock) {
        this.fights = fights;
        this.presence = presence;
        this.maps = maps;
        this.fighters = fighters;
        this.scheduler = scheduler;
        this.clock = clock;
    }

    /** Les percepteurs sont prévenus de ce qui leur arrive, et récoltent sur les combats de leur carte. */
    public void reportTo(TaxCollectorWatch listener) {
        this.watch = Objects.requireNonNull(listener, "listener");
    }

    Optional<TaxCollectorWatch> watch() {
        return Optional.ofNullable(watch);
    }

    // ------------------------------------------------------------------ inscriptions

    @Override
    public boolean attack(CharacterId attackerId, TaxCollectorProfile target) {
        TaxCollector collector = target.collector();
        Optional<OnlinePlayer> attacker = presence.find(attackerId).filter(fights::free)
                .filter(player -> player.mapId() == collector.position().mapId());
        Optional<GameMap> map = attacker.flatMap(player -> maps.findById(player.mapId()));
        Optional<FightPlaces> places = map.flatMap(found -> fights.placesBetween(found, attacker.get().cellId(),
                collector.position().cellId()));
        if (places.isEmpty() || sieges.containsKey(collector.id())) {
            return false;
        }
        Fighter challenger = fighters.playerFighter(attacker.get(),
                fights.shuffled(places.get().challengers()).getFirst());
        Fighter defender = fighters.collectorFighter(target, fights.shuffled(places.get().defenders()).getFirst());
        RunningFight running = fights.open(map.get(), FightType.TAX_COLLECTOR, places.get(),
                List.of(challenger, defender), attackerId);
        running.besiege(new Siege(target, places.get().defenders().size(), clock.instant().plus(RECRUITMENT_TIME)));
        synchronized (running) {
            sieges.put(collector.id(), running);
            GameNotification aggressed = new GameNotification.TaxCollectorAggressed(attackerId, collector.id());
            presence.playersOn(map.get().id()).forEach(other -> other.connection().notify(aggressed));
            fights.enlist(running, attacker.get());
            GameNotification collectorGone = new GameNotification.InhabitantRemoved(collector.id().actorId());
            presence.playersOn(map.get().id()).forEach(other -> other.connection().notify(collectorGone));
            attacker.get().connection().notify(new GameNotification.FightJoined(FightTeam.CHALLENGERS, places.get(),
                    placementMillis(running), FightType.TAX_COLLECTOR));
            attacker.get().connection().notify(new GameNotification.FightersShown(running.fight().fighters()));
            running.plantFlags(attacker.get().cellId(), defender.id(), collector.position().cellId());
            fights.showOpening(running);
            report(listener -> listener.attacked(collector.id()));
        }
        scheduler.schedule(RECRUITMENT_TIME, () -> gather(running));
        return true;
    }

    /** Temps de placement qui reste aux attaquants : les inscriptions, puis le placement des défenseurs. */
    int placementMillis(RunningFight running) {
        return (int) running.siege().orElseThrow().remainingAt(clock.instant()).plus(DEFENCE_PLACEMENT_TIME)
                .toMillis();
    }

    @Override
    public Optional<SiegeReport> siegeOf(TaxCollectorId id) {
        return Optional.ofNullable(sieges.get(id)).map(running -> {
            synchronized (running) {
                Siege siege = running.siege().orElseThrow();
                return new SiegeReport(siege.recruiting(), siege.remainingAt(clock.instant()),
                        RECRUITMENT_TIME, siege.capacity(), siege.enrolled(), attackersOf(running));
            }
        });
    }

    private static List<PlayerCharacter> attackersOf(RunningFight running) {
        return running.fight().fighters().stream()
                .filter(fighter -> fighter.team() == FightTeam.CHALLENGERS
                        && !running.fight().isSummon(fighter.id()) && !running.departed(fighter.id()))
                .flatMap(fighter -> characterOf(fighter).stream()).toList();
    }

    private static Optional<PlayerCharacter> characterOf(Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Player player ? Optional.of(player.character())
                : Optional.empty();
    }

    @Override
    public Enrolment enrol(TaxCollectorId id, Defender defender, Optional<CharacterId> replaced) {
        RunningFight running = sieges.get(id);
        if (running == null) {
            return Enrolment.REFUSED;
        }
        synchronized (running) {
            Siege siege = running.siege().orElseThrow();
            if (!running.active() || !siege.recruiting()) {
                return Enrolment.REFUSED;
            }
            if (presence.find(defender.id()).filter(player -> !player.fighting()
                    && player.character().energy().isAlive()).isEmpty() || defending.containsKey(defender.id())) {
                return Enrolment.BUSY;
            }
            replaced.filter(present -> siege.canReplace(defender, present))
                    .ifPresent(present -> withdrawFrom(siege, present));
            if (!siege.enrol(defender)) {
                return Enrolment.REFUSED;
            }
            defending.put(defender.id(), id);
            report(listener -> listener.defenderEnrolled(id, defender));
            return Enrolment.ENROLLED;
        }
    }

    @Override
    public void withdraw(CharacterId defenderId) {
        RunningFight running = Optional.ofNullable(defending.get(defenderId)).map(sieges::get).orElse(null);
        if (running != null) {
            synchronized (running) {
                withdrawFrom(running.siege().orElseThrow(), defenderId);
            }
        }
    }

    private void withdrawFrom(Siege siege, CharacterId defenderId) {
        if (siege.withdraw(defenderId)) {
            defending.remove(defenderId);
            report(listener -> listener.defenderGone(siege.targetId(), defenderId));
        }
    }

    // ------------------------------------------------------------------ défense

    /** Fin des inscriptions : les défenseurs arrivent. Sans personne, le percepteur se bat seul, tout de suite. */
    private void gather(RunningFight running) {
        synchronized (running) {
            if (!running.active() || running.fight().state() != Fight.State.PLACEMENT) {
                return;
            }
            Siege siege = running.siege().orElseThrow();
            siege.endRecruitment();
            boolean defended = false;
            for (Defender defender : siege.enrolled()) {
                defending.remove(defender.id());
                Optional<OnlinePlayer> player = presence.find(defender.id()).filter(fights::free)
                        .filter(found -> watch().map(listener -> listener.isAvailable(defender.id())).orElse(true));
                defended |= player.isPresent() && bring(running, siege, player.get());
            }
            report(listener -> listener.recruitmentEnded(siege.targetId()));
            if (defended) {
                scheduler.schedule(DEFENCE_PLACEMENT_TIME, () -> fights.beginWhenPlaced(running));
            } else {
                fights.beginWhenPlaced(running);
            }
        }
    }

    private boolean bring(RunningFight running, Siege siege, OnlinePlayer player) {
        Fight fight = running.fight();
        List<Integer> free = fights.shuffled(fight.freePlaces(FightTeam.DEFENDERS));
        if (free.isEmpty()) {
            return false;
        }
        Fighter newcomer = fighters.playerFighter(player, free.getFirst()).inTeam(FightTeam.DEFENDERS);
        if (!fight.join(newcomer)) {
            return false;
        }
        CharacterId id = player.character().id();
        siege.cameFrom(id, player.character().position());
        fights.notifyPlayers(running, new GameNotification.FightersShown(List.of(newcomer)));
        // Il se bat déjà quand il change de carte : la nouvelle ne le voit pas arriver.
        fights.enlist(running, player);
        presence.find(id).ifPresent(there -> presence.place(there.standingAt(
                new MapPosition(running.map().id(), newcomer.cellId()), there.orientation())));
        fights.notifyMap(running, new GameNotification.FightTeamChanged(running.leaderOf(FightTeam.DEFENDERS),
                List.of(newcomer), List.of()));
        if (player.mapId() != running.map().id()) {
            player.connection().notify(new GameNotification.TeleportedAway(id, running.map()));
        }
        player.connection().notify(new GameNotification.FightJoined(FightTeam.DEFENDERS, fight.places(),
                (int) DEFENCE_PLACEMENT_TIME.toMillis(), FightType.TAX_COLLECTOR));
        if (player.mapId() == running.map().id()) {
            player.connection().notify(new GameNotification.FightersShown(fight.fighters()));
        }
        return true;
    }

    // ------------------------------------------------------------------ ce que les combats lui signalent

    void joined(RunningFight running, Fighter attacker) {
        running.siege().ifPresent(siege -> characterOf(attacker).ifPresent(character ->
                report(listener -> listener.attackerJoined(siege.targetId(), character))));
    }

    void left(RunningFight running, Fighter fighter) {
        running.siege().ifPresent(siege -> {
            CharacterId id = new CharacterId(fighter.id());
            if (fighter.team() == FightTeam.CHALLENGERS) {
                report(listener -> listener.attackerLeft(siege.targetId(), id));
            } else {
                report(listener -> listener.defenderGone(siege.targetId(), id));
            }
        });
    }

    /** Les attaquants ont gagné : ils prennent ce que le percepteur avait récolté. */
    Map<Long, FightRewards.Reward> plunder(RunningFight running) {
        List<CharacterId> attackers = attackersOf(running).stream().map(PlayerCharacter::id).toList();
        Map<Long, FightRewards.Reward> rewards = new HashMap<>();
        running.siege().ifPresent(siege -> report(listener ->
                listener.plunder(siege.targetId(), attackers).forEach((id, reward) ->
                        rewards.put(id.value(), reward))));
        return rewards;
    }

    void ended(RunningFight running, Optional<FightTeam> winner) {
        running.siege().ifPresent(siege -> {
            siege.endRecruitment();
            siege.enrolled().forEach(defender -> defending.remove(defender.id(), siege.targetId()));
            sieges.remove(siege.targetId(), running);
            report(listener -> listener.battleEnded(siege.targetId(),
                    winner.filter(team -> team == FightTeam.CHALLENGERS).isEmpty()));
        });
    }

    /** Une erreur chez les percepteurs ne fige pas le combat. */
    private void report(Consumer<TaxCollectorWatch> event) {
        watch().ifPresent(listener -> FightSteps.attempt("tax collector", () -> event.accept(listener)));
    }
}
