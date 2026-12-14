package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;

/**
 * Un combat contre un groupe de monstres, du placement à la fin. Pas sûr entre threads : l'appelant le
 * protège (un seul fil à la fois par combat).
 *
 * <p>Déroulement : placement (chaque joueur choisit sa cellule parmi celles de son équipe et se déclare prêt),
 * puis les tours, dans l'ordre d'initiative en alternant les équipes ; à son tour, un combattant dépense ses PM
 * pour se déplacer. Le combat s'arrête quand une équipe n'a plus personne debout.
 */
public final class Fight {

    public enum State {
        PLACEMENT,
        ACTIVE,
        FINISHED
    }

    private final int id;
    private final int mapId;
    private final MonsterGroup group;
    private final FightPlaces places;
    private final Map<Long, Fighter> fighters = new LinkedHashMap<>();
    private State state = State.PLACEMENT;
    private List<Long> order = List.of();
    private int turnIndex = -1;
    private int turnCount;
    private int remainingMovementPoints;
    private Optional<PendingMove> pendingMove = Optional.empty();

    /**
     * @param group    groupe de monstres attaqué, rendu à la carte si les joueurs fuient
     * @param fighters combattants déjà posés sur une cellule de placement de leur équipe
     */
    public Fight(int id, int mapId, MonsterGroup group, FightPlaces places, List<Fighter> fighters) {
        this.id = id;
        this.mapId = mapId;
        this.group = Objects.requireNonNull(group, "group");
        this.places = Objects.requireNonNull(places, "places");
        fighters.forEach(fighter -> this.fighters.put(fighter.id(), fighter));
        if (this.fighters.values().stream().noneMatch(Fighter::isPlayer)
                || this.fighters.values().stream().noneMatch(fighter -> fighter.team() == FightTeam.DEFENDERS)) {
            throw new IllegalArgumentException("A fight needs a player and an opponent");
        }
    }

    public int id() {
        return id;
    }

    public int mapId() {
        return mapId;
    }

    public MonsterGroup group() {
        return group;
    }

    public FightPlaces places() {
        return places;
    }

    public State state() {
        return state;
    }

    public List<Fighter> fighters() {
        return List.copyOf(fighters.values());
    }

    public Optional<Fighter> fighter(long fighterId) {
        return Optional.ofNullable(fighters.get(fighterId));
    }

    /** Ordre de jeu, fixé au lancement du combat. */
    public List<Long> order() {
        return order;
    }

    /** Numéro du tour en cours, qui change à chaque nouveau tour : sert à ignorer un minuteur dépassé. */
    public int turnCount() {
        return turnCount;
    }

    public int remainingMovementPoints() {
        return remainingMovementPoints;
    }

    /** Pendant le placement : sur une cellule libre de son équipe. */
    public boolean changePlace(long fighterId, int cellId) {
        Fighter fighter = fighters.get(fighterId);
        if (state != State.PLACEMENT || fighter == null || fighter.ready()
                || !places.of(fighter.team()).contains(cellId) || occupant(cellId).isPresent()) {
            return false;
        }
        fighters.put(fighterId, fighter.at(cellId));
        return true;
    }

    public boolean setReady(long fighterId, boolean ready) {
        Fighter fighter = fighters.get(fighterId);
        if (state != State.PLACEMENT || fighter == null) {
            return false;
        }
        fighters.put(fighterId, fighter.withReady(ready));
        return true;
    }

    /** Tous les joueurs encore là sont prêts : le combat peut commencer sans attendre la fin du placement. */
    public boolean everyPlayerReady() {
        return fighters.values().stream().filter(Fighter::isPlayer).allMatch(Fighter::ready);
    }

    /**
     * Fin du placement. L'ordre de jeu alterne les équipes : chacune est classée par initiative, et celle dont
     * le plus rapide a la plus forte initiative commence.
     */
    public void start() {
        if (state != State.PLACEMENT) {
            throw new IllegalStateException("Fight " + id + " already started");
        }
        Comparator<Fighter> fastestFirst = Comparator.comparingInt(Fighter::initiative).reversed();
        List<Fighter> challengers = living(FightTeam.CHALLENGERS).sorted(fastestFirst).toList();
        List<Fighter> defenders = living(FightTeam.DEFENDERS).sorted(fastestFirst).toList();
        boolean challengersFirst = defenders.isEmpty() || !challengers.isEmpty()
                && challengers.getFirst().initiative() >= defenders.getFirst().initiative();
        List<Fighter> first = challengersFirst ? challengers : defenders;
        List<Fighter> second = challengersFirst ? defenders : challengers;
        List<Long> sequence = new ArrayList<>();
        for (int i = 0; i < Math.max(first.size(), second.size()); i++) {
            if (i < first.size()) {
                sequence.add(first.get(i).id());
            }
            if (i < second.size()) {
                sequence.add(second.get(i).id());
            }
        }
        order = List.copyOf(sequence);
        state = State.ACTIVE;
    }

    /**
     * Passe la main au combattant suivant encore debout, qui retrouve tous ses PM.
     *
     * @return celui dont le tour commence ; vide si personne ne peut jouer
     */
    public Optional<Fighter> beginNextTurn() {
        if (state != State.ACTIVE) {
            return Optional.empty();
        }
        pendingMove = Optional.empty();
        for (int tries = 0; tries < order.size(); tries++) {
            turnIndex = (turnIndex + 1) % order.size();
            Fighter next = fighters.get(order.get(turnIndex));
            if (next != null && next.alive()) {
                turnCount++;
                remainingMovementPoints = next.movementPoints();
                return Optional.of(next);
            }
        }
        return Optional.empty();
    }

    /** Celui qui joue en ce moment. */
    public Optional<Fighter> current() {
        if (state != State.ACTIVE || turnIndex < 0) {
            return Optional.empty();
        }
        return Optional.ofNullable(fighters.get(order.get(turnIndex))).filter(Fighter::alive);
    }

    public boolean isTurnOf(long fighterId) {
        return current().map(fighter -> fighter.id() == fighterId).orElse(false);
    }

    /**
     * Déplacement du combattant dont c'est le tour, sur un trajet déjà validé sur la carte. Chaque cellule
     * traversée coûte un PM et doit être libre.
     *
     * @return les PM dépensés ; vide si le déplacement est refusé
     */
    public OptionalInt move(long fighterId, MovementPath path, MapLayout layout) {
        Fighter fighter = fighters.get(fighterId);
        if (!isTurnOf(fighterId) || pendingMove.isPresent() || path.start() != fighter.cellId()) {
            return OptionalInt.empty();
        }
        List<Integer> cells = path.cells(layout);
        if (cells.isEmpty() || cells.size() > remainingMovementPoints
                || cells.stream().anyMatch(cell -> occupant(cell).isPresent())) {
            return OptionalInt.empty();
        }
        remainingMovementPoints -= cells.size();
        fighters.put(fighterId, fighter.at(path.destination()));
        pendingMove = Optional.of(new PendingMove(fighterId, cells.size()));
        return OptionalInt.of(cells.size());
    }

    /**
     * Le client a fini d'animer le déplacement.
     *
     * @return les PM dépensés par ce déplacement ; vide s'il n'y en avait pas en cours pour lui
     */
    public OptionalInt finishMove(long fighterId) {
        Optional<PendingMove> finished = pendingMove.filter(move -> move.fighterId() == fighterId);
        finished.ifPresent(move -> pendingMove = Optional.empty());
        return finished.map(move -> OptionalInt.of(move.cost())).orElse(OptionalInt.empty());
    }

    /** Un déplacement attend encore la confirmation du client. */
    public boolean moving() {
        return pendingMove.isPresent();
    }

    /** Toute l'équipe tombe (abandon, ou commande des maîtres du jeu). */
    public void defeat(FightTeam team) {
        fighters.replaceAll((fighterId, fighter) -> fighter.team() == team ? fighter.killed() : fighter);
    }

    /** L'équipe qui a encore quelqu'un debout quand l'autre n'a plus personne. */
    public Optional<FightTeam> winner() {
        boolean challengersStanding = living(FightTeam.CHALLENGERS).findAny().isPresent();
        boolean defendersStanding = living(FightTeam.DEFENDERS).findAny().isPresent();
        if (challengersStanding == defendersStanding) {
            return Optional.empty();
        }
        return Optional.of(challengersStanding ? FightTeam.CHALLENGERS : FightTeam.DEFENDERS);
    }

    public void finish() {
        state = State.FINISHED;
        pendingMove = Optional.empty();
    }

    private Stream<Fighter> living(FightTeam team) {
        return fighters.values().stream().filter(fighter -> fighter.team() == team && fighter.alive());
    }

    private Optional<Fighter> occupant(int cellId) {
        return fighters.values().stream().filter(fighter -> fighter.alive() && fighter.cellId() == cellId)
                .findFirst();
    }

    private record PendingMove(long fighterId, int cost) {
    }
}
