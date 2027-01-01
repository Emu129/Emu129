package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.TeamOption;

/** Les joueurs qui rejoignent un combat en placement. */
final class Reinforcements {

    private static final int MAX_BOTS = 2;
    /** Quand un joueur demande de l'aide. */
    private static final int MAX_RESCUERS = 4;
    /** Son meneur compris. */
    private static final int MAX_BOTS_IN_A_BAND = 3;

    private final PresenceRegistry presence;
    private final RunningFights fights;
    private final FightOpenings openings;
    private final FighterFactory fighterFactory;
    private final TeamOptions teamOptions;
    private final HonourSpoils honour;
    private IntSupplier monsterFightTeam = () -> Integer.MAX_VALUE;

    Reinforcements(PresenceRegistry presence, RunningFights fights, FightOpenings openings,
                   FighterFactory fighterFactory, TeamOptions teamOptions, HonourSpoils honour) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.openings = Objects.requireNonNull(openings, "openings");
        this.fighterFactory = Objects.requireNonNull(fighterFactory, "fighterFactory");
        this.teamOptions = Objects.requireNonNull(teamOptions, "teamOptions");
        this.honour = Objects.requireNonNull(honour, "honour");
    }

    void limitTeamsWith(IntSupplier players) {
        monsterFightTeam = Objects.requireNonNull(players, "players");
    }

    FightUseCase.Joining joinFight(CharacterId characterId, int fightId, long teamId) {
        Optional<OnlinePlayer> found = presence.find(characterId).filter(openings::free);
        Optional<RunningFight> target = fights.running()
                .filter(running -> running.fight().id() == fightId).findFirst();
        if (found.isEmpty() || target.isEmpty()) {
            return FightUseCase.Joining.REFUSED;
        }
        RunningFight running = target.get();
        synchronized (running) {
            Fight fight = running.fight();
            OnlinePlayer player = found.get();
            Optional<FightTeam> team = teamLedBy(running, teamId, player);
            if (!running.active() || team.isEmpty() || fight.state() != Fight.State.PLACEMENT
                    || fight.mapId() != player.mapId()
                    // Un bot exclu reviendrait aussitôt ; un joueur, lui, peut retenter sa chance.
                    || isBot(characterId.value()) && running.expelled(characterId.value())) {
                return FightUseCase.Joining.REFUSED;
            }
            if (!teamOptions.accepts(running, team.get(), characterId)) {
                return FightUseCase.Joining.TEAM_CLOSED;
            }
            if (fight.type() == FightType.PVM && playersIn(fight, team.get()) >= monsterFightTeam.getAsInt()) {
                return FightUseCase.Joining.TEAM_FULL;
            }
            if (fight.type() == FightType.AGGRESSION) {
                if (!honour.canHelp(characterId, new CharacterId(teamId))) {
                    return FightUseCase.Joining.REFUSED;
                }
            }
            List<Integer> free = openings.shuffled(fight.freePlaces(team.get()));
            if (free.isEmpty()) {
                return FightUseCase.Joining.REFUSED;
            }
            if (fight.type() == FightType.AGGRESSION || fight.type() == FightType.PRISM) {
                honour.showWings(characterId);
                player = presence.find(characterId).orElse(player);
            }
            Fighter newcomer = fighterFactory.playerFighter(player, free.getFirst(), fight.type()).inTeam(team.get());
            if (!fight.join(newcomer)) {
                return FightUseCase.Joining.REFUSED;
            }
            fights.notifyPlayers(running, new FightNotification.FightersShown(List.of(newcomer)));
            openings.enlist(running, player);
            fights.notifyMap(running, new FightFlagNotification.FightTeamChanged(teamId, List.of(newcomer), List.of()));
            player.connection().notify(new FightNotification.FightJoined(team.get(), fight.places(),
                    running.siege().map(Siege::placementMillis).orElse((int) FightService.PLACEMENT_TIME.toMillis()),
                    fight.type()));
            player.connection().notify(new FightNotification.FightersShown(fight.fighters()));
            running.siege().ifPresent(siege -> siege.attackerJoined(newcomer));
            return FightUseCase.Joining.JOINED;
        }
    }

    /** Jamais un combat fermé, réservé à un groupe, ni une scène de quête, et jamais trop de bots à la fois. */
    List<FightService.OpenFight> openToBots() {
        return fights.running().flatMap(running -> openTo(running, options -> !options.contains(TeamOption.PARTY_ONLY),
                fight -> true).stream()).filter(open -> open.room() > 0).toList();
    }

    /** Celui où ce joueur se place, même réservé à son groupe ou plein de bots : ses compagnons y ont leur place. */
    Optional<FightService.OpenFight> placementOf(CharacterId player) {
        return fights.running().flatMap(running -> openTo(running, options -> true,
                fight -> fight.fighter(player.value()).isPresent()).stream()).findFirst();
    }

    private Optional<FightService.OpenFight> openTo(RunningFight running, Predicate<Set<TeamOption>> allowed,
                                                    Predicate<Fight> wanted) {
        synchronized (running) {
            Fight fight = running.fight();
            Set<TeamOption> options = running.optionsOf(FightTeam.CHALLENGERS);
            boolean open = running.active() && fight.type() == FightType.PVM && welcomesBots(running)
                    && fight.state() == Fight.State.PLACEMENT && !options.contains(TeamOption.CLOSED)
                    && allowed.test(options) && wanted.test(fight);
            boolean helpWanted = options.contains(TeamOption.HELP_WANTED);
            return fight.fighter(running.initiatorId()).filter(leader -> open)
                    .map(leader -> new FightService.OpenFight(fight.id(), running.map().id(), leader.id(), leader.level(),
                            helpWanted, roomForBots(fight, leader, helpWanted)));
        }
    }

    /** Celui qu'un habitant a lancé reste l'affaire du joueur, sauf s'il demande de l'aide ; une scène se joue seul. */
    private static boolean welcomesBots(RunningFight running) {
        return running.fight().group().isPresent() || running.wayBack().isEmpty() && (running.isAgainstChampions()
                || running.optionsOf(FightTeam.CHALLENGERS).contains(TeamOption.HELP_WANTED) || isBot(running.initiatorId()));
    }

    /** Le combat d'un bot garde toujours une place pour un joueur. */
    private int roomForBots(Fight fight, Fighter leader, boolean helpWanted) {
        boolean ledByBot = isBot(leader.id());
        int most = ledByBot ? MAX_BOTS_IN_A_BAND : helpWanted ? MAX_RESCUERS : MAX_BOTS;
        long bots = fight.fighters().stream().filter(fighter -> isBot(fighter.id())).count();
        long places = monsterFightTeam.getAsInt() - playersIn(fight, FightTeam.CHALLENGERS) - (ledByBot ? 1 : 0);
        return (int) Math.min(most - bots, Math.min(places, fight.freePlaces(FightTeam.CHALLENGERS).size()));
    }

    private static boolean isBot(long fighterId) {
        return fighterId >= CharacterId.FIRST_BOT;
    }

    private static long playersIn(Fight fight, FightTeam team) {
        return fight.fighters().stream().filter(fighter -> fighter.team() == team && fighter.isPlayer()).count();
    }

    /**
     * L'équipe de ce meneur, si elle accepte ce joueur en renfort : celle des joueurs contre des monstres, les deux
     * d'une agression, et celle des attaquants d'un percepteur ou d'un prisme, sauf pour ceux de son côté.
     */
    private static Optional<FightTeam> teamLedBy(RunningFight running, long leaderId, OnlinePlayer player) {
        List<FightTeam> open = switch (running.fight().type()) {
            case PVM -> List.of(FightTeam.CHALLENGERS);
            case AGGRESSION -> List.of(FightTeam.CHALLENGERS, FightTeam.DEFENDERS);
            case TAX_COLLECTOR, PRISM -> running.siege().filter(siege -> siege.isDefendedBy(player)).isPresent()
                    ? List.of() : List.of(FightTeam.CHALLENGERS);
            case CHALLENGE -> List.of();
        };
        return open.stream().filter(team -> running.leaderOf(team) == leaderId).findFirst();
    }
}
