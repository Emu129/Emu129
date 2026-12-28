package fr.emu129.application.service.fight;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;

import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.siege.SiegeBattles;
import fr.emu129.application.service.siege.SiegeWatch;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapPosition;

/**
 * Attaques de ce que des joueurs viennent défendre : percepteurs, prismes. L'attaquant se place tout de suite, d'autres
 * le rejoignent par les épées ; pendant ce temps, les défenseurs s'inscrivent depuis leur fenêtre. À la fin des
 * inscriptions, ils sont amenés sur la carte et ont un court moment pour se placer.
 *
 * @param <K> numéro de ce que l'on attaque
 * @param <W> qui en est prévenu
 */
abstract class Sieges<K, W extends SiegeWatch<K>> implements SiegeBattles<K> {

    /** Temps qu'ont les défenseurs pour s'inscrire. */
    public static final Duration RECRUITMENT_TIME = FightService.PLACEMENT_TIME;
    /** Temps qu'ont ensuite les défenseurs pour se placer. */
    public static final Duration DEFENCE_PLACEMENT_TIME = Duration.ofSeconds(15);

    /** Ce dont a besoin chaque sorte de siège. */
    record Tools(RunningFights fights, FightOpenings openings, PresenceRegistry presence, MapRepository maps,
                 FighterFactory fighters, FightScheduler scheduler, Clock clock, Map<CharacterId, Siege<?>> defending) {
    }

    /**
     * Ce que l'on attaque.
     *
     * @param fighter le combattant qui le représente, sur cette cellule
     * @param ally    ce joueur est de son côté
     * @param opening ce que voient les joueurs de la carte
     */
    record Target<K>(K id, int actorId, MapPosition position, IntFunction<Fighter> fighter,
                     Predicate<OnlinePlayer> ally, int maxReservists, GameNotification opening) {
    }

    private final FightType type;
    private final Tools tools;
    private final Map<K, Siege<K>> sieges = new ConcurrentHashMap<>();
    private volatile W watch;

    /** @param tools ses inscrits sont partagés entre toutes les sortes de sièges : on ne défend qu'une chose à la fois */
    Sieges(FightType type, Tools tools) {
        this.type = Objects.requireNonNull(type, "type");
        this.tools = Objects.requireNonNull(tools, "tools");
    }

    /** listener est prévenu de ce qui arrive à ce que l'on attaque. */
    public void reportTo(W listener) {
        this.watch = Objects.requireNonNull(listener, "listener");
    }

    Optional<W> watch() {
        return Optional.ofNullable(watch);
    }

    // ------------------------------------------------------------------ inscriptions

    /** @return faux si l'un des deux ne peut pas se battre */
    final boolean launch(CharacterId attackerId, Target<K> target) {
        FightOpenings openings = tools.openings();
        PresenceRegistry presence = tools.presence();
        Optional<OnlinePlayer> attacker = presence.find(attackerId).filter(openings::free)
                .filter(player -> player.mapId() == target.position().mapId());
        Optional<GameMap> map = attacker.flatMap(player -> tools.maps().findById(player.mapId()));
        Optional<FightPlaces> places = map.flatMap(found -> openings.placesBetween(found, attacker.get().cellId(),
                target.position().cellId()));
        if (places.isEmpty() || sieges.containsKey(target.id())) {
            return false;
        }
        Fighter challenger = tools.fighters().playerFighter(attacker.get(),
                openings.shuffled(places.get().challengers()).getFirst());
        Fighter defender = target.fighter().apply(openings.shuffled(places.get().defenders()).getFirst());
        RunningFight running = openings.open(map.get(), type, places.get(), List.of(challenger, defender), attackerId);
        Siege<K> siege = new Siege<>(this, running, target.id(), target.ally(), places.get().defenders().size(),
                target.maxReservists(), tools.clock().instant().plus(RECRUITMENT_TIME));
        running.besiege(siege);
        synchronized (running) {
            sieges.put(target.id(), siege);
            presence.playersOn(map.get().id()).forEach(other -> other.connection().notify(target.opening()));
            openings.enlist(running, attacker.get());
            GameNotification gone = new MapNotification.InhabitantRemoved(target.actorId());
            presence.playersOn(map.get().id()).forEach(other -> other.connection().notify(gone));
            attacker.get().connection().notify(new FightNotification.FightJoined(FightTeam.CHALLENGERS, places.get(),
                    placementMillis(siege), type));
            attacker.get().connection().notify(new FightNotification.FightersShown(running.fight().fighters()));
            running.plantFlags(attacker.get().cellId(), defender.id(), target.position().cellId());
            openings.showOpening(running);
            report(listener -> listener.attacked(target.id()));
        }
        tools.scheduler().schedule(RECRUITMENT_TIME, () -> gather(siege));
        return true;
    }

    /** Temps de placement qui reste aux attaquants : les inscriptions, puis le placement des défenseurs. */
    final int placementMillis(Siege<K> siege) {
        return (int) siege.remainingAt(tools.clock().instant()).plus(DEFENCE_PLACEMENT_TIME).toMillis();
    }

    @Override
    public Optional<SiegeReport> siegeOf(K id) {
        return Optional.ofNullable(sieges.get(id)).map(siege -> {
            synchronized (siege.running()) {
                return new SiegeReport(siege.recruiting(), siege.remainingAt(tools.clock().instant()),
                        RECRUITMENT_TIME, siege.capacity(), siege.fighters(), siege.reservists(),
                        attackersOf(siege.running()));
            }
        });
    }

    static List<PlayerCharacter> attackersOf(RunningFight running) {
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
    public Enrolment enrol(K id, Defender defender, Optional<CharacterId> replaced) {
        Siege<K> siege = sieges.get(id);
        if (siege == null) {
            return Enrolment.REFUSED;
        }
        synchronized (siege.running()) {
            if (!siege.running().active() || !siege.recruiting()) {
                return Enrolment.REFUSED;
            }
            if (tools.presence().find(defender.id()).filter(player -> !player.fighting()
                    && player.character().energy().isAlive()).isEmpty()
                    || tools.defending().containsKey(defender.id())) {
                return Enrolment.BUSY;
            }
            replaced.filter(present -> siege.canReplace(defender, present))
                    .ifPresent(present -> withdrawFrom(siege, present));
            if (!siege.enrol(defender)) {
                return Enrolment.REFUSED;
            }
            tools.defending().put(defender.id(), siege);
            report(listener -> listener.defenderEnrolled(id, defender, siege.isReservist(defender.id())));
            return Enrolment.ENROLLED;
        }
    }

    @Override
    public void withdraw(CharacterId defenderId) {
        Siege<?> siege = tools.defending().get(defenderId);
        if (siege != null && siege.host() == this) {
            synchronized (siege.running()) {
                siege.withdrawFromHost(defenderId);
            }
        }
    }

    final void withdrawFrom(Siege<K> siege, CharacterId defenderId) {
        if (siege.withdraw(defenderId)) {
            tools.defending().remove(defenderId, siege);
            report(listener -> listener.defenderGone(siege.targetId(), defenderId));
            siege.promote().ifPresent(promoted ->
                    report(listener -> listener.defenderEnrolled(siege.targetId(), promoted, false)));
        }
    }

    /** Un combattant et un réserviste échangent leurs places. */
    final boolean exchangePlaces(K id, CharacterId fighterId, CharacterId reservistId) {
        Siege<K> siege = sieges.get(id);
        if (siege == null) {
            return false;
        }
        synchronized (siege.running()) {
            if (!siege.exchange(fighterId, reservistId)) {
                return false;
            }
            siege.enrolled().stream()
                    .filter(defender -> defender.id().equals(fighterId) || defender.id().equals(reservistId))
                    .forEach(defender -> report(listener -> listener.defenderEnrolled(id, defender,
                            siege.isReservist(defender.id()))));
            return true;
        }
    }

    // ------------------------------------------------------------------ défense

    /**
     * Fin des inscriptions : les défenseurs arrivent, et les réservistes prennent les places des absents. Sans personne,
     * la cible se bat seule, tout de suite.
     */
    private void gather(Siege<K> siege) {
        RunningFight running = siege.running();
        synchronized (running) {
            if (!running.active() || running.fight().state() != Fight.State.PLACEMENT) {
                return;
            }
            siege.endRecruitment();
            int arrived = 0;
            for (Defender defender : siege.enrolled()) {
                tools.defending().remove(defender.id(), siege);
                Optional<OnlinePlayer> player = tools.presence().find(defender.id()).filter(tools.openings()::free)
                        .filter(found -> watch().map(listener -> listener.isAvailable(defender.id())).orElse(true));
                if (arrived < siege.capacity() && player.isPresent() && bring(siege, player.get())) {
                    arrived++;
                }
            }
            report(listener -> listener.recruitmentEnded(siege.targetId()));
            if (arrived > 0) {
                tools.scheduler().schedule(DEFENCE_PLACEMENT_TIME, () -> tools.openings().beginWhenPlaced(running));
            } else {
                tools.openings().beginWhenPlaced(running);
            }
        }
    }

    private boolean bring(Siege<K> siege, OnlinePlayer player) {
        RunningFights fights = tools.fights();
        FightOpenings openings = tools.openings();
        RunningFight running = siege.running();
        Fight fight = running.fight();
        List<Integer> free = openings.shuffled(fight.freePlaces(FightTeam.DEFENDERS));
        if (free.isEmpty()) {
            return false;
        }
        Fighter newcomer = tools.fighters().playerFighter(player, free.getFirst()).inTeam(FightTeam.DEFENDERS);
        if (!fight.join(newcomer)) {
            return false;
        }
        CharacterId id = player.character().id();
        siege.cameFrom(id, player.character().position());
        fights.notifyPlayers(running, new FightNotification.FightersShown(List.of(newcomer)));
        // Il se bat déjà quand il change de carte : la nouvelle ne le voit pas arriver.
        openings.enlist(running, player);
        tools.presence().find(id).ifPresent(there -> tools.presence().place(there.standingAt(
                new MapPosition(running.map().id(), newcomer.cellId()), there.orientation())));
        fights.notifyMap(running, new FightFlagNotification.FightTeamChanged(running.leaderOf(FightTeam.DEFENDERS),
                List.of(newcomer), List.of()));
        if (player.mapId() != running.map().id()) {
            player.connection().notify(new MapNotification.TeleportedAway(id, running.map()));
        }
        player.connection().notify(new FightNotification.FightJoined(FightTeam.DEFENDERS, fight.places(),
                (int) DEFENCE_PLACEMENT_TIME.toMillis(), type));
        if (player.mapId() == running.map().id()) {
            player.connection().notify(new FightNotification.FightersShown(fight.fighters()));
        }
        return true;
    }

    // ------------------------------------------------------------------ ce que les combats lui signalent

    final void joined(Siege<K> siege, Fighter attacker) {
        characterOf(attacker).ifPresent(character ->
                report(listener -> listener.attackerJoined(siege.targetId(), character)));
    }

    final void left(Siege<K> siege, Fighter fighter) {
        CharacterId id = new CharacterId(fighter.id());
        if (fighter.team() == FightTeam.CHALLENGERS) {
            report(listener -> listener.attackerLeft(siege.targetId(), id));
        } else {
            report(listener -> listener.defenderGone(siege.targetId(), id));
        }
    }

    final void ended(Siege<K> siege, Optional<FightTeam> winner) {
        siege.endRecruitment();
        siege.enrolled().forEach(defender -> tools.defending().remove(defender.id(), siege));
        sieges.remove(siege.targetId(), siege);
        report(listener -> listener.battleEnded(siege.targetId(),
                winner.filter(team -> team == FightTeam.CHALLENGERS).isEmpty()));
    }

    /** Le numéro de ce que ce combat attaque, si c'est de cette sorte. */
    final Optional<K> targetOf(RunningFight running) {
        return sieges.values().stream().filter(siege -> siege.running() == running).map(Siege::targetId).findFirst();
    }

    /** Une erreur chez ceux qu'il prévient ne fige pas le combat. */
    final void report(Consumer<W> event) {
        watch().ifPresent(listener -> FightSteps.attempt("siege", () -> event.accept(listener)));
    }
}
