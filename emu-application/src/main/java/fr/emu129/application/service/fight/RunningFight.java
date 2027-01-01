package fr.emu129.application.service.fight;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.fight.challenge.FightChallenges;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;

/** Un combat en cours et ce qu'il faut garder à côté ; sert aussi de verrou. */
final class RunningFight {

    private final Fight fight;
    private final GameMap map;
    private final FightGrid grid;
    private final long initiatorId;
    private final Instant startedAt;
    private volatile boolean active = true;
    /** Jusqu'à quand les joueurs regardent encore ce qui vient de leur être envoyé. */
    private Instant shownUntil = Instant.MIN;
    /** Le tour en cours est fini, le combat est gagné : plus rien ne se joue avant que tout soit montré. */
    private boolean settling;
    private FightTeam settledWinner;
    /** Joueurs partis en plein combat, avec les tours qu'ils ont manqués depuis. */
    private final Map<Long, Integer> missedTurns = new HashMap<>();
    /** Joueurs qui ont abandonné : ils ne sont plus du combat, même s'ils y restent comme morts. */
    private final Set<Long> departed = new HashSet<>();
    private final Set<Long> expelled = new HashSet<>();
    /** Meneur et cellule des épées de chaque équipe tant que le combat est en placement ; vide sinon. */
    private long[] flags = new long[0];
    /** Bonus des étoiles du groupe attaqué, figé au début du combat. */
    private int starBonus;
    /** Challenges d'un combat contre des monstres, une fois le combat commencé. */
    private FightChallenges challenges;
    /** Challenges des succès contre un gardien de donjon. */
    private FightChallenges trials;
    /** Succès que récompense chacun de ces challenges, par numéro de challenge. */
    private Map<Integer, Integer> trialAchievements = Map.of();
    /** Joueurs qui regardent sans combattre, dans l'ordre de leur arrivée. */
    private final Set<CharacterId> spectators = new LinkedHashSet<>();
    private boolean closedToSpectators;
    private final Map<FightTeam, Set<TeamOption>> options = new EnumMap<>(FightTeam.class);
    /** Attaque d'un percepteur ; nul pour les autres combats. */
    private Siege<?> siege;
    /** Agression entre ennemis aux ailes déployées. */
    private boolean honourAtStake;
    /** Énergie que les vaincus perdent en plus de l'ordinaire. */
    private int extraEnergyLoss;
    /** Faux pour un combat dont les monstres ne rapportent ni expérience ni kamas. */
    private boolean rewarded = true;
    private boolean againstChampions;
    /** Où reviennent les vainqueurs d'un combat qui se joue ailleurs. */
    private Optional<MapPosition> wayBack = Optional.empty();

    RunningFight(Fight fight, GameMap map, FightGrid grid, long initiatorId, Instant startedAt) {
        this.fight = fight;
        this.map = map;
        this.grid = grid;
        this.initiatorId = initiatorId;
        this.startedAt = startedAt;
    }

    void leadsBackTo(MapPosition place) {
        wayBack = Optional.of(place);
    }

    Optional<MapPosition> wayBack() {
        return wayBack;
    }

    /** Les monstres attendaient sur la carte ; sinon, un habitant les a lancés sur le joueur. */
    void againstChampions() {
        againstChampions = true;
    }

    boolean isAgainstChampions() {
        return againstChampions;
    }

    void withoutReward() {
        rewarded = false;
    }

    boolean rewarded() {
        return rewarded;
    }

    Fight fight() {
        return fight;
    }

    GameMap map() {
        return map;
    }

    MapLayout layout() {
        return grid.layout();
    }

    FightGrid grid() {
        return grid;
    }

    long initiatorId() {
        return initiatorId;
    }

    Instant startedAt() {
        return startedAt;
    }

    boolean active() {
        return active;
    }

    Instant shownUntil() {
        return shownUntil;
    }

    void showsUntil(Instant end) {
        shownUntil = end;
    }

    /** Plus aucune action n'est acceptée avant le tour suivant. */
    boolean settling() {
        return settling;
    }

    void settle(boolean ended) {
        settling = ended;
    }

    /** L'équipe qui a gagné, tant que le client montre encore sa victoire. */
    Optional<FightTeam> settledWinner() {
        return Optional.ofNullable(settledWinner);
    }

    void settleFor(FightTeam winner) {
        settling = true;
        settledWinner = winner;
    }

    void deactivate() {
        active = false;
    }

    int starBonus() {
        return starBonus;
    }

    void starBonus(int bonus) {
        starBonus = bonus;
    }

    boolean honourAtStake() {
        return honourAtStake;
    }

    void honourAtStake(boolean atStake) {
        honourAtStake = atStake;
    }

    int extraEnergyLoss() {
        return extraEnergyLoss;
    }

    void extraEnergyLoss(int points) {
        extraEnergyLoss = points;
    }

    Optional<FightChallenges> challenges() {
        return Optional.ofNullable(challenges);
    }

    void challenges(FightChallenges drawn) {
        challenges = drawn;
    }

    Optional<FightChallenges> trials() {
        return Optional.ofNullable(trials);
    }

    /** @param achievements succès que récompense chaque challenge, par numéro de challenge */
    void trials(FightChallenges proposed, Map<Integer, Integer> achievements) {
        trials = proposed;
        trialAchievements = Map.copyOf(achievements);
    }

    int achievementOf(int trialNumber) {
        return trialAchievements.getOrDefault(trialNumber, 0);
    }

    Optional<Siege<?>> siege() {
        return Optional.ofNullable(siege);
    }

    void besiege(Siege<?> started) {
        siege = started;
    }

    /** Des défenseurs peuvent encore venir : le combat ne commence pas avant. */
    boolean recruiting() {
        return siege != null && siege.recruiting();
    }

    Set<CharacterId> spectators() {
        return spectators;
    }

    boolean closedToSpectators() {
        return closedToSpectators;
    }

    /** @return le combat est maintenant fermé aux spectateurs */
    boolean toggleSpectators() {
        closedToSpectators = !closedToSpectators;
        return closedToSpectators;
    }

    Set<TeamOption> optionsOf(FightTeam team) {
        return options.getOrDefault(team, Set.of());
    }

    /** @return l'option est maintenant active */
    boolean toggleOption(FightTeam team, TeamOption option) {
        Set<TeamOption> active = options.computeIfAbsent(team, key -> EnumSet.noneOf(TeamOption.class));
        return active.add(option) || !active.remove(option);
    }

    void disconnect(long fighterId) {
        missedTurns.putIfAbsent(fighterId, 0);
    }

    /** Les épées des deux équipes : le meneur et la cellule de chacune, sur la carte. */
    void plantFlags(int challengersCell, long defendersLeader, int defendersCell) {
        flags = new long[] {initiatorId, challengersCell, defendersLeader, defendersCell};
    }

    boolean flagsShown() {
        return flags.length > 0;
    }

    void removeFlags() {
        flags = new long[0];
    }

    long leaderOf(FightTeam team) {
        if (flags.length == 0) {
            return team == FightTeam.CHALLENGERS ? initiatorId : 0;
        }
        return team == FightTeam.CHALLENGERS ? flags[0] : flags[2];
    }

    int flagCellOf(FightTeam team) {
        return (int) (team == FightTeam.CHALLENGERS ? flags[1] : flags[3]);
    }

    void depart(long fighterId) {
        departed.add(fighterId);
    }

    boolean departed(long fighterId) {
        return departed.contains(fighterId);
    }

    void expel(long fighterId) {
        expelled.add(fighterId);
    }

    boolean expelled(long fighterId) {
        return expelled.contains(fighterId);
    }

    /** @return il était déconnecté */
    boolean reconnect(long fighterId) {
        return missedTurns.remove(fighterId) != null;
    }

    boolean disconnected(long fighterId) {
        return missedTurns.containsKey(fighterId);
    }

    /** @return les tours manqués, celui-ci compris */
    int missTurn(long fighterId) {
        return missedTurns.merge(fighterId, 1, Integer::sum);
    }
}
