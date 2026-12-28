package fr.emu129.application.service.fight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import fr.emu129.application.port.in.fight.WatchFightUseCase;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;

/**
 * Spectateurs des combats : ils quittent la carte aux yeux des autres, reçoivent tout ce que voient les combattants,
 * et la retrouvent en partant ou à la fin du combat, sans rien gagner ni perdre.
 *
 * <p>Comme {@link FightService}, chaque combat est protégé par son propre verrou.
 */
public final class FightSpectators implements WatchFightUseCase {

    private final PresenceRegistry presence;
    /** Les combats en cours, par combattant ; tenus par {@link FightService}. */
    private final Map<CharacterId, RunningFight> fightsByCharacter;
    private final Map<CharacterId, RunningFight> watchedFights = new ConcurrentHashMap<>();

    FightSpectators(PresenceRegistry presence, Map<CharacterId, RunningFight> fightsByCharacter) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.fightsByCharacter = Objects.requireNonNull(fightsByCharacter, "fightsByCharacter");
    }

    // ------------------------------------------------------------------ demandes

    @Override
    public WatchResult watch(CharacterId characterId, int fightId) {
        return watch(characterId, fightsByCharacter.values().stream()
                .filter(running -> running.fight().id() == fightId).findFirst());
    }

    @Override
    public WatchResult watchPlayer(CharacterId characterId, CharacterId fighterId) {
        return watch(characterId, Optional.ofNullable(fightsByCharacter.get(fighterId)));
    }

    private WatchResult watch(CharacterId characterId, Optional<RunningFight> target) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty() || target.isEmpty()) {
            return WatchResult.REFUSED;
        }
        RunningFight running = target.get();
        synchronized (running) {
            OnlinePlayer player = found.get();
            if (running.map().id() != player.mapId()) {
                return WatchResult.ELSEWHERE;
            }
            if (player.fighting() || player.movement().isPresent() || !running.active()
                    || running.closedToSpectators() || running.fight().state() != Fight.State.ACTIVE) {
                return WatchResult.REFUSED;
            }
            notifyAll(running, new FightNotification.SpectatorArrived(player.character().name().value()));
            running.spectators().add(characterId);
            watchedFights.put(characterId, running);
            presence.place(player.inFight(true));
            GameNotification gone = new MapNotification.PlayerDisappeared(characterId);
            presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(gone));
            player.connection().notify(new FightNotification.FightWatched(running.fight().type()));
            FightReplay.show(running, player.connection());
            return WatchResult.WATCHING;
        }
    }

    @Override
    public void toggleSpectators(CharacterId characterId) {
        RunningFight running = fightsByCharacter.get(characterId);
        if (running == null) {
            return;
        }
        synchronized (running) {
            if (!running.active()) {
                return;
            }
            boolean closed = running.toggleSpectators();
            if (closed) {
                dismiss(running, true);
            }
            notifyAll(running, new FightNotification.SpectatorsAllowed(!closed));
            if (running.flagsShown()) {
                presence.playersOn(running.map().id()).stream().filter(other -> !other.fighting())
                        .forEach(other -> showClosure(running, other));
            }
        }
    }

    @Override
    public List<FightSummary> fightsAround(CharacterId characterId) {
        return presence.find(characterId).map(player -> {
            List<FightSummary> summaries = new ArrayList<>();
            fightsOn(player.mapId()).forEach(running -> {
                synchronized (running) {
                    if (running.active()) {
                        summaries.add(new FightSummary(running.fight().id(),
                                running.fight().state() == Fight.State.ACTIVE ? Optional.of(running.startedAt())
                                        : Optional.empty(),
                                summaryOf(running, FightTeam.CHALLENGERS), summaryOf(running, FightTeam.DEFENDERS)));
                    }
                }
            });
            return summaries;
        }).orElseGet(List::of);
    }

    private static TeamSummary summaryOf(RunningFight running, FightTeam team) {
        return new TeamSummary(team == FightTeam.DEFENDERS && running.fight().type() == FightType.PVM,
                membersOf(running, team).size());
    }

    @Override
    public Optional<FightMembers> membersOf(CharacterId characterId, int fightId) {
        return presence.find(characterId).flatMap(player -> fightsOn(player.mapId()).stream()
                .filter(running -> running.fight().id() == fightId).findFirst()).map(running -> {
                    synchronized (running) {
                        return new FightMembers(fightId, membersOf(running, FightTeam.CHALLENGERS),
                                membersOf(running, FightTeam.DEFENDERS));
                    }
                });
    }

    private static List<Member> membersOf(RunningFight running, FightTeam team) {
        Fight fight = running.fight();
        return fight.fighters().stream()
                .filter(fighter -> fighter.team() == team && !fight.isSummon(fighter.id())
                        && !running.departed(fighter.id()))
                .map(FightSpectators::toMember).toList();
    }

    private static Member toMember(Fighter fighter) {
        return switch (fighter.combatant()) {
            case Combatant.Player player -> new Member(player.character().name().value(), OptionalInt.empty(),
                    fighter.level());
            case Combatant.Collector collector -> new Member(collector.name().encoded(), OptionalInt.empty(),
                    fighter.level());
            case Combatant.Monster monster -> new Member("", OptionalInt.of(monster.monster().id()), fighter.level());
        };
    }

    // ------------------------------------------------------------------ pour les combats

    boolean isWatching(CharacterId characterId) {
        return watchedFights.containsKey(characterId);
    }

    /** Ceux qui regardent le même combat que ce joueur, lui compris ; vide s'il n'en regarde aucun. */
    List<CharacterId> companionsOf(CharacterId characterId) {
        List<CharacterId> companions = new ArrayList<>();
        withWatchedFight(characterId, running -> companions.addAll(running.spectators()));
        return companions;
    }

    /** Le client recharge la carte du combat regardé. */
    void show(CharacterId characterId) {
        withWatchedFight(characterId, running -> presence.find(characterId)
                .ifPresent(player -> FightReplay.show(running, player.connection())));
    }

    /** Il arrête de regarder ; sans effet s'il ne regarde rien. */
    void leave(CharacterId characterId) {
        withWatchedFight(characterId, running -> sendBack(running, characterId, true));
    }

    /**
     * Tous les spectateurs retrouvent la carte. À appeler avec le verrou du combat.
     *
     * @param tell le client doit encore apprendre qu'il quitte le combat : faux après l'écran de fin, qui l'en sort
     */
    void dismiss(RunningFight running, boolean tell) {
        List.copyOf(running.spectators()).forEach(spectator -> FightSteps.attempt(
                "return of spectator " + spectator.value(), () -> sendBack(running, spectator, tell)));
    }

    /** À appeler avec le verrou du combat. */
    void notifySpectators(RunningFight running, GameNotification notification) {
        for (CharacterId spectator : running.spectators()) {
            presence.find(spectator).ifPresent(player -> player.connection().notify(notification));
        }
    }

    /** Les joueurs de la carte voient combien de combats s'y déroulent. */
    void showFightCount(int mapId) {
        GameNotification count = new FightFlagNotification.FightCountChanged(
                (int) fightsOn(mapId).stream().filter(RunningFight::active).count());
        presence.playersOn(mapId).stream().filter(other -> !other.fighting())
                .forEach(other -> other.connection().notify(count));
    }

    /** Sur les épées d'un combat fermé aux spectateurs, un cadenas. */
    void showClosure(RunningFight running, OnlinePlayer player) {
        for (FightTeam team : List.of(FightTeam.CHALLENGERS, FightTeam.DEFENDERS)) {
            player.connection().notify(new FightFlagNotification.FlagClosedToSpectators(running.leaderOf(team),
                    running.closedToSpectators()));
        }
    }

    // ------------------------------------------------------------------ outils

    private List<RunningFight> fightsOn(int mapId) {
        return fightsByCharacter.values().stream().distinct().filter(running -> running.map().id() == mapId)
                .sorted(Comparator.comparingInt(running -> running.fight().id())).toList();
    }

    private void withWatchedFight(CharacterId characterId, Consumer<RunningFight> action) {
        RunningFight running = watchedFights.get(characterId);
        if (running == null) {
            return;
        }
        synchronized (running) {
            if (running.spectators().contains(characterId)) {
                action.accept(running);
            }
        }
    }

    private void sendBack(RunningFight running, CharacterId characterId, boolean tell) {
        running.spectators().remove(characterId);
        watchedFights.remove(characterId, running);
        presence.find(characterId).ifPresent(player -> {
            if (tell) {
                player.connection().notify(new FightNotification.FightLeft());
            }
            OnlinePlayer back = player.inFight(false);
            presence.place(back);
            GameNotification appeared = new MapNotification.PlayerAppeared(back.toActor());
            presence.playersOn(back.mapId()).stream()
                    .filter(other -> !other.character().id().equals(characterId))
                    .forEach(other -> other.connection().notify(appeared));
        });
    }

    /** Combattants et spectateurs. */
    private void notifyAll(RunningFight running, GameNotification notification) {
        for (Fighter fighter : running.fight().fighters()) {
            if (fighter.isPlayer() && !running.departed(fighter.id())) {
                presence.find(new CharacterId(fighter.id()))
                        .ifPresent(player -> player.connection().notify(notification));
            }
        }
        notifySpectators(running, notification);
    }
}
