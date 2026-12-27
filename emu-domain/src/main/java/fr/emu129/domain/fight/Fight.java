package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;

/**
 * Un combat contre un groupe de monstres, du placement à la fin. Pas sûr entre threads : l'appelant le
 * protège (un seul fil à la fois par combat).
 *
 * <p>Déroulement : placement (chaque joueur choisit sa cellule parmi celles de son équipe et se déclare prêt),
 * puis les tours, dans l'ordre d'initiative en alternant les équipes ; à son tour, un combattant dépense ses PM
 * pour se déplacer et ses PA pour lancer des sorts. Un déplacement s'arrête au contact d'un ennemi. Le combat
 * s'arrête quand une équipe n'a plus personne debout.
 */
public final class Fight {

    public enum State {
        PLACEMENT,
        ACTIVE,
        FINISHED
    }

    /** États du client : celui qui porte, celui qui est porté. */
    public static final int CARRYING_STATE = 3;
    public static final int CARRIED_STATE = 8;
    /** État du client « Enraciné » (Stabilisation) : ni déplacé de force, ni taclé, et il ne tacle pas. */
    public static final int ROOTED_STATE = 6;
    /** État du client « Chevauchant » : le joueur combat sur sa dragodinde. */
    public static final int RIDING_STATE = 11;
    private static final int STATE_EFFECT = 950;

    private final int id;
    private final int mapId;
    private final FightType type;
    private final Optional<MonsterGroup> group;
    private final FightPlaces places;
    private final Map<Long, Fighter> fighters = new LinkedHashMap<>();
    private State state = State.PLACEMENT;
    private List<Long> order = List.of();
    private int turnIndex = -1;
    private int turnCount;
    private int round;
    private int remainingMovementPoints;
    private int remainingActionPoints;
    private final Map<Integer, Integer> castsThisTurn = new HashMap<>();
    private final Map<Integer, Map<Long, Integer>> castsOnTargets = new HashMap<>();
    /** Tours à attendre avant de relancer un sort, par combattant puis par sort. */
    private final Map<Long, Map<Integer, Integer>> cooldowns = new HashMap<>();
    private Optional<PendingMove> pendingMove = Optional.empty();
    /** PA dépensés en sorts par celui qui joue, depuis le début de son tour. */
    private int actionPointsUsed;
    /** Effets de sort qui durent, par combattant qui les porte, dans l'ordre où ils ont été posés. */
    private final Map<Long, List<Buff>> buffs = new HashMap<>();
    /** Effets partis depuis le dernier appel (fin de durée, mort de leur lanceur), sur des porteurs debout. */
    private final List<EndedBuff> endedBuffs = new ArrayList<>();
    /** Combattants qui passeront leur prochain tour. */
    private final Set<Long> skippingTurn = new HashSet<>();
    /** Invoqués, avec qui les a invoqués. */
    private final Map<Long, Long> summoners = new HashMap<>();
    /** Invocations statiques : elles ne jouent pas. */
    private final Set<Long> staticSummons = new HashSet<>();
    /** Pièges et glyphes au sol. */
    private final List<Mark> marks = new ArrayList<>();
    private final List<Mark> expiredMarks = new ArrayList<>();
    private CombatCatalog catalog = CombatCatalog.NONE;
    /** Qui porte qui (Pandawa) : le porté reste sur la case de son porteur. */
    private final Map<Long, Long> carried = new HashMap<>();
    /** La cellule de chacun au début du combat (Raulebaque). */
    private final Map<Long, Integer> startCells = new LinkedHashMap<>();
    /** Ceux qui sont tombés, du premier au dernier, qu'une Laisse spirituelle peut relever. */
    private final List<Long> fallenOrder = new ArrayList<>();

    /**
     * @param group    groupe de monstres attaqué, rendu à la carte si les joueurs fuient
     * @param fighters combattants déjà posés sur une cellule de placement de leur équipe
     */
    public Fight(int id, int mapId, MonsterGroup group, FightPlaces places, List<Fighter> fighters) {
        this(id, mapId, FightType.PVM, Optional.of(group), places, fighters);
    }

    /**
     * @param group groupe de monstres d'un combat contre des monstres ; vide entre joueurs
     */
    public Fight(int id, int mapId, FightType type, Optional<MonsterGroup> group, FightPlaces places,
                 List<Fighter> fighters) {
        this.id = id;
        this.mapId = mapId;
        this.type = Objects.requireNonNull(type, "type");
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

    public FightType type() {
        return type;
    }

    /** Le groupe de monstres attaqué ; vide pour un combat entre joueurs. */
    public Optional<MonsterGroup> group() {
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

    public int remainingActionPoints() {
        return remainingActionPoints;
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

    /** Les cellules de placement de l'équipe où personne ne se tient encore. */
    public List<Integer> freePlaces(FightTeam team) {
        return places.of(team).stream().filter(cell -> occupant(cell).isEmpty()).toList();
    }

    /**
     * Un joueur rejoint le combat pendant le placement, déjà posé sur une cellule libre de son équipe.
     *
     * @return faux si le placement est fini, la cellule prise ou le joueur déjà là
     */
    public boolean join(Fighter newcomer) {
        if (state != State.PLACEMENT || !newcomer.isPlayer() || fighters.containsKey(newcomer.id())
                || !freePlaces(newcomer.team()).contains(newcomer.cellId())) {
            return false;
        }
        fighters.put(newcomer.id(), newcomer);
        return true;
    }

    /**
     * Un joueur quitte le combat pendant le placement ; il faut qu'il reste un autre joueur.
     *
     * @return faux s'il n'y est pas, si le placement est fini ou s'il est le dernier joueur
     */
    public boolean withdraw(long fighterId) {
        Fighter fighter = fighters.get(fighterId);
        if (state != State.PLACEMENT || fighter == null || !fighter.isPlayer()
                || fighters.values().stream().filter(Fighter::isPlayer).count() < 2) {
            return false;
        }
        fighters.remove(fighterId);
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
        fighters.values().forEach(fighter -> startCells.put(fighter.id(), fighter.cellId()));
        // Qui est monté le reste tout le combat
        fighters.values().stream()
                .filter(fighter -> fighter.combatant() instanceof Combatant.Player player && player.riding())
                .forEach(fighter -> addState(fighter.id(), RIDING_STATE));
    }

    /** Ce combattant est un joueur sur sa dragodinde. */
    public boolean isRiding(long fighterId) {
        return states(fighterId).contains(RIDING_STATE);
    }

    /** L'état qu'a un joueur monté dès le début du combat, et qu'aucun sort ne lui retire. */
    public static boolean isRidingState(Buff buff) {
        return buff.effect() instanceof Buff.Effect.State state && state.stateId() == RIDING_STATE
                && buff.spellId() == 0;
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
        if (turnIndex >= 0) {
            expireBuffsOf(order.get(turnIndex));
            expireMarksOf(order.get(turnIndex));
        }
        for (int tries = 0; tries < order.size(); tries++) {
            turnIndex = (turnIndex + 1) % order.size();
            if (turnIndex == 0) {
                round++;
            }
            Fighter next = fighters.get(order.get(turnIndex));
            if (next != null && next.alive()) {
                turnCount++;
                remainingMovementPoints = Math.max(0, next.movementPoints());
                remainingActionPoints = Math.max(0, next.actionPoints());
                actionPointsUsed = 0;
                castsThisTurn.clear();
                castsOnTargets.clear();
                Map<Integer, Integer> waits = cooldowns.getOrDefault(next.id(), new HashMap<>());
                waits.replaceAll((spellId, turns) -> turns - 1);
                waits.values().removeIf(turns -> turns <= 0);
                return Optional.of(next);
            }
        }
        return Optional.empty();
    }

    /** Tour de table en cours : 1 au premier, puis un de plus chaque fois que l'ordre de jeu recommence. */
    public int round() {
        return round;
    }

    /** Celui qui joue en ce moment. */
    public Optional<Fighter> current() {
        if (state != State.ACTIVE || turnIndex < 0) {
            return Optional.empty();
        }
        return Optional.ofNullable(fighters.get(order.get(turnIndex))).filter(Fighter::alive);
    }

    /** PA dépensés en sorts par celui qui joue, depuis le début de son tour. */
    public int actionPointsUsed() {
        return actionPointsUsed;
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
        if (!isTurnOf(fighterId) || pendingMove.isPresent() || path.start() != fighter.cellId()
                || carried.containsValue(fighterId)) {
            return OptionalInt.empty();
        }
        List<Integer> cells = path.cells(layout);
        if (cells.isEmpty() || cells.size() > remainingMovementPoints
                || cells.stream().anyMatch(cell -> occupant(cell).isPresent())) {
            return OptionalInt.empty();
        }
        remainingMovementPoints -= cells.size();
        fighters.put(fighterId, fighter.at(path.destination()));
        bringCarried(fighterId, path.destination());
        pendingMove = Optional.of(new PendingMove(fighterId, cells.size()));
        return OptionalInt.of(cells.size());
    }

    /**
     * Le trajet coupé à la première cellule qui touche un ennemi debout : on ne passe pas à côté d'un
     * adversaire sans s'arrêter.
     */
    public MovementPath stopAtContact(long fighterId, MovementPath path, MapLayout layout) {
        Fighter fighter = fighters.get(fighterId);
        if (fighter == null) {
            return path;
        }
        FightGrid grid = new FightGrid(layout);
        for (int cell : path.cells(layout)) {
            if (cell != path.destination() && enemyNear(fighter, cell, grid)) {
                return path.stoppedAt(cell, layout).orElse(path);
            }
        }
        return path;
    }

    private boolean enemyNear(Fighter fighter, int cellId, FightGrid grid) {
        return fighters.values().stream().anyMatch(other -> other.alive() && other.team() != fighter.team()
                && grid.adjacent(other.cellId(), cellId));
    }

    /**
     * Les ennemis qui peuvent tacler ce combattant : ceux qui le touchent, sauf s'il est enraciné (Stabilisation) ;
     * un ennemi enraciné ne tacle pas non plus.
     */
    public List<Fighter> tacklers(long fighterId, FightGrid grid) {
        if (states(fighterId).contains(ROOTED_STATE)) {
            return List.of();
        }
        return adjacentEnemies(fighterId, grid).stream()
                .filter(enemy -> !states(enemy.id()).contains(ROOTED_STATE)).toList();
    }

    /**
     * Rien ne le déplace de force (poussée, attirance, échange de places, porter) : il est enraciné, ou c'est une
     * invocation qui ne joue pas (l'Arbre du Sadida).
     */
    public boolean isRooted(long fighterId) {
        return states(fighterId).contains(ROOTED_STATE) || staticSummons.contains(fighterId);
    }

    /** Les ennemis debout au contact de ce combattant. */
    public List<Fighter> adjacentEnemies(long fighterId, FightGrid grid) {
        Fighter fighter = fighters.get(fighterId);
        if (fighter == null) {
            return List.of();
        }
        return fighters.values().stream().filter(other -> other.alive() && other.team() != fighter.team()
                && grid.adjacent(other.cellId(), fighter.cellId())).toList();
    }

    /**
     * Taclé : le combattant dont c'est le tour ne peut plus bouger ce tour-ci.
     *
     * @return les PM perdus
     */
    public int tackle(long fighterId) {
        if (!isTurnOf(fighterId)) {
            return 0;
        }
        int lost = remainingMovementPoints;
        remainingMovementPoints = 0;
        return lost;
    }

    // ------------------------------------------------------------------ sorts

    /**
     * Pourquoi le combattant dont c'est le tour ne peut pas lancer ce sort sur cette cellule.
     *
     * @return vide s'il le peut
     */
    public Optional<CastRefusal> castRefusal(long casterId, int spellId, int targetCell, FightGrid grid) {
        Fighter caster = fighters.get(casterId);
        return castRefusalFrom(casterId, spellId, caster == null ? targetCell : caster.cellId(), targetCell, grid);
    }

    /**
     * Comme {@link #castRefusal}, mais comme si le lanceur se tenait déjà sur {@code fromCell} : l'IA s'en sert
     * pour choisir où aller avant de lancer. La case qu'il quitterait ne coupe plus la ligne de vue.
     *
     * @return vide s'il le pourrait depuis cette case
     */
    public Optional<CastRefusal> castRefusalFrom(long casterId, int spellId, int fromCell, int targetCell,
                                                 FightGrid grid) {
        Fighter caster = fighters.get(casterId);
        if (caster == null || !isTurnOf(casterId)) {
            return Optional.of(CastRefusal.NOT_YOUR_TURN);
        }
        if (pendingMove.isPresent()) {
            return Optional.of(CastRefusal.BUSY);
        }
        Optional<SpellLevel> known = caster.spell(spellId);
        if (known.isEmpty()) {
            return Optional.of(CastRefusal.UNKNOWN_SPELL);
        }
        return levelRefusal(caster, known.get(), fromCell, targetCell, grid);
    }

    /**
     * Pourquoi ce combattant ne peut pas frapper cette case avec son arme (ou à mains nues), décrite comme un
     * niveau de sort par {@link Weapon#asSpellLevel}.
     *
     * @return vide s'il le peut
     */
    public Optional<CastRefusal> closeCombatRefusal(long casterId, SpellLevel weapon, int targetCell,
                                                    FightGrid grid) {
        Fighter caster = fighters.get(casterId);
        if (caster == null || !isTurnOf(casterId)) {
            return Optional.of(CastRefusal.NOT_YOUR_TURN);
        }
        if (pendingMove.isPresent()) {
            return Optional.of(CastRefusal.BUSY);
        }
        return levelRefusal(caster, weapon, caster.cellId(), targetCell, grid);
    }

    private Optional<CastRefusal> levelRefusal(Fighter caster, SpellLevel level, int fromCell, int targetCell,
                                               FightGrid grid) {
        long casterId = caster.id();
        Set<Integer> states = states(casterId);
        if (!states.containsAll(level.requiredStates()) || level.forbiddenStates().stream().anyMatch(states::contains)) {
            return Optional.of(CastRefusal.STATE);
        }
        if (level.actionPoints() > remainingActionPoints) {
            return Optional.of(CastRefusal.NOT_ENOUGH_ACTION_POINTS);
        }
        if (!grid.walkable(targetCell)) {
            return Optional.of(CastRefusal.INVALID_CELL);
        }
        return rangeRefusal(caster, fromCell, level, targetCell, grid)
                .or(() -> limitRefusal(caster, level, targetCell));
    }

    private Optional<CastRefusal> rangeRefusal(Fighter caster, int fromCell, SpellLevel level, int targetCell,
                                               FightGrid grid) {
        SpellLevel.CastRange range = level.range();
        int max = Math.max(range.min(), range.max() + (range.boostable() ? caster.stats().range() : 0));
        int distance = grid.distance(fromCell, targetCell);
        if (distance < range.min() || distance > max) {
            return Optional.of(CastRefusal.OUT_OF_RANGE);
        }
        if (range.lineOnly() && !grid.inLine(fromCell, targetCell)) {
            return Optional.of(CastRefusal.NOT_IN_LINE);
        }
        if (range.freeCell() && occupant(targetCell).isPresent()) {
            return Optional.of(CastRefusal.CELL_NOT_FREE);
        }
        if (range.lineOfSight() && !grid.lineOfSight(fromCell, targetCell, sightBlockers(caster, fromCell))) {
            return Optional.of(CastRefusal.NO_LINE_OF_SIGHT);
        }
        return Optional.empty();
    }

    /** Les combattants qui coupent la vue ; le lanceur n'en fait plus partie s'il lance d'ailleurs. */
    private Set<Integer> sightBlockers(Fighter caster, int fromCell) {
        Set<Integer> occupied = occupiedCells();
        if (fromCell != caster.cellId()) {
            occupied.remove(caster.cellId());
        }
        return occupied;
    }

    private Optional<CastRefusal> limitRefusal(Fighter caster, SpellLevel level, int targetCell) {
        int spellId = level.spellId();
        if (cooldowns.getOrDefault(caster.id(), Map.of()).containsKey(spellId)) {
            return Optional.of(CastRefusal.COOLDOWN);
        }
        SpellLevel.CastLimits limits = level.limits();
        if (limits.perTurn() > 0 && castsThisTurn.getOrDefault(spellId, 0) >= limits.perTurn()) {
            return Optional.of(CastRefusal.TOO_MANY_CASTS);
        }
        Optional<Fighter> target = occupant(targetCell);
        if (limits.perTarget() > 0 && target.isPresent() && castsOnTargets.getOrDefault(spellId, Map.of())
                .getOrDefault(target.get().id(), 0) >= limits.perTarget()) {
            return Optional.of(CastRefusal.TOO_MANY_ON_TARGET);
        }
        return Optional.empty();
    }

    /**
     * Ce combattant, dont le tour s'achève, avait ce sort à sa disposition et ne l'a pas lancé : il le connaît,
     * le délai de relance est passé, il avait assez de PA au début du tour et, pour une invocation, il lui
     * restait de la place.
     */
    public boolean couldHaveCast(long casterId, int spellId) {
        Fighter caster = fighters.get(casterId);
        if (caster == null || !isTurnOf(casterId)) {
            return false;
        }
        Optional<SpellLevel> known = caster.spell(spellId);
        if (known.isEmpty() || castsThisTurn.containsKey(spellId)
                || cooldowns.getOrDefault(casterId, Map.of()).containsKey(spellId)) {
            return false;
        }
        SpellLevel level = known.get();
        Set<Integer> states = states(casterId);
        return states.containsAll(level.requiredStates())
                && level.forbiddenStates().stream().noneMatch(states::contains)
                && level.actionPoints() <= remainingActionPoints + actionPointsUsed
                && (!summonsPlayingCreature(level) || canSummon(casterId));
    }

    private static boolean summonsPlayingCreature(SpellLevel level) {
        return level.effects().stream().map(effect -> SpellCasting.EffectKind.of(effect.effectId()))
                .flatMap(Optional::stream)
                .anyMatch(kind -> kind instanceof SpellCasting.EffectKind.Summon summon && summon.playing());
    }

    /** Le sort part (même en échec critique) : PA dépensés, lancer compté, délai de relance posé. */
    public void recordCast(long casterId, SpellLevel level, int targetCell) {
        if (!isTurnOf(casterId)) {
            throw new IllegalStateException("Not the turn of " + casterId);
        }
        remainingActionPoints -= level.actionPoints();
        actionPointsUsed += level.actionPoints();
        castsThisTurn.merge(level.spellId(), 1, Integer::sum);
        occupant(targetCell).ifPresent(target -> castsOnTargets
                .computeIfAbsent(level.spellId(), spellId -> new HashMap<>()).merge(target.id(), 1, Integer::sum));
        if (level.limits().cooldown() > 0) {
            cooldowns.computeIfAbsent(casterId, id -> new HashMap<>()).put(level.spellId(), level.limits().cooldown());
        }
    }

    /**
     * Retire de la vie ; à 0, le combattant tombe.
     *
     * @return la vie réellement perdue
     */
    public int damage(long targetId, int amount) {
        Fighter target = fighters.get(targetId);
        if (target == null || target.dead() || amount <= 0) {
            return 0;
        }
        Fighter hurt = target.withLife(target.life() - amount);
        fighters.put(targetId, hurt);
        if (hurt.dead()) {
            dropCarriedOf(targetId);
            fallen(targetId);
        }
        return target.life() - hurt.life();
    }

    /**
     * Rend de la vie, sans dépasser le maximum.
     *
     * @return la vie réellement rendue
     */
    public int heal(long targetId, int amount) {
        Fighter target = fighters.get(targetId);
        if (target == null || target.dead() || amount <= 0) {
            return 0;
        }
        Fighter healed = target.withLife(target.life() + amount);
        fighters.put(targetId, healed);
        return healed.life() - target.life();
    }

    /** Déplacé par un sort (poussée, téléportation…), sans dépenser de PM. */
    public void relocate(long fighterId, int cellId) {
        Fighter fighter = fighters.get(fighterId);
        if (fighter != null) {
            fighters.put(fighterId, fighter.at(cellId));
            bringCarried(fighterId, cellId);
            carried.values().remove(fighterId);
        }
    }

    // ------------------------------------------------------------------ porter et jeter

    /**
     * Le porteur soulève la cible : elle vient sur sa case et le suit.
     *
     * @return faux si l'un des deux porte déjà ou est déjà porté
     */
    public boolean carry(long carrierId, long carriedId) {
        Fighter carrier = fighters.get(carrierId);
        Fighter target = fighters.get(carriedId);
        if (carrier == null || target == null || carrier.dead() || target.dead() || carrierId == carriedId
                || carried.containsKey(carrierId) || carried.containsKey(carriedId)
                || carried.containsValue(carrierId) || carried.containsValue(carriedId)) {
            return false;
        }
        carried.put(carrierId, carriedId);
        fighters.put(carriedId, target.at(carrier.cellId()));
        addState(carrierId, CARRYING_STATE);
        addState(carriedId, CARRIED_STATE);
        return true;
    }

    public Optional<Long> carriedBy(long carrierId) {
        return Optional.ofNullable(carried.get(carrierId));
    }

    /** Le porté atterrit sur cette case ; plus personne ne porte personne. */
    public void throwCarried(long carrierId, int cellId) {
        Long target = carried.remove(carrierId);
        if (target == null) {
            return;
        }
        fighters.put(target, fighters.get(target).at(cellId));
        removeState(carrierId, CARRYING_STATE);
        removeState(target, CARRIED_STATE);
    }

    private void addState(long fighterId, int stateId) {
        buffs.computeIfAbsent(fighterId, id -> new ArrayList<>()).add(new Buff(fighterId, 0,
                new SpellEffect(STATE_EFFECT, 0, 0, stateId, -1, 0, "", AreaOfEffect.SINGLE_CELL), Buff.FOREVER,
                new Buff.Effect.State(stateId)));
    }

    private void bringCarried(long carrierId, int cellId) {
        Long target = carried.get(carrierId);
        if (target != null) {
            fighters.put(target, fighters.get(target).at(cellId));
        }
    }

    /** Quand l'un des deux tombe, le porté reste où il est. */
    private void dropCarriedOf(long fighterId) {
        carried.entrySet().removeIf(entry -> {
            boolean broken = entry.getKey() == fighterId || entry.getValue() == fighterId;
            if (broken) {
                removeState(entry.getKey(), CARRYING_STATE);
                removeState(entry.getValue(), CARRIED_STATE);
            }
            return broken;
        });
    }

    // ------------------------------------------------------------------ invisibilité, érosion

    public boolean isInvisible(long fighterId) {
        return buffs.getOrDefault(fighterId, List.of()).stream()
                .anyMatch(buff -> buff.effect() instanceof Buff.Effect.Invisible);
    }

    /** @return il était invisible */
    public boolean reveal(long fighterId) {
        return buffs.getOrDefault(fighterId, new ArrayList<>())
                .removeIf(buff -> buff.effect() instanceof Buff.Effect.Invisible);
    }

    /** Vie maximale perdue pour le reste du combat. */
    public void erode(long fighterId, int amount) {
        Fighter fighter = fighters.get(fighterId);
        if (fighter != null && amount > 0) {
            fighters.put(fighterId, fighter.eroded(amount));
        }
    }

    /** Où le combat va chercher sorts de pièges et monstres invoqués. */
    public void useCatalog(CombatCatalog newCatalog) {
        catalog = Objects.requireNonNull(newCatalog, "catalog");
    }

    public CombatCatalog catalog() {
        return catalog;
    }

    // ------------------------------------------------------------------ invocations

    public boolean isSummon(long fighterId) {
        return summoners.containsKey(fighterId);
    }

    /** Celui qui a invoqué ce combattant ; vide si ce n'est pas une invocation. */
    public Optional<Long> summonerOf(long fighterId) {
        return Optional.ofNullable(summoners.get(fighterId));
    }

    /** Une invocation ne joue pas son tour (invocation statique). */
    public boolean playsTurns(long fighterId) {
        return !staticSummons.contains(fighterId);
    }

    /** Identifiant libre pour un nouvel invoqué : sous tous les autres. */
    public long nextSummonId() {
        return Math.min(-1, fighters.keySet().stream().mapToLong(Long::longValue).min().orElse(0) - 1);
    }

    /**
     * Il peut encore invoquer une créature qui joue : une, plus ses bonus d'invocations.
     */
    public boolean canSummon(long casterId) {
        long alive = summoners.entrySet().stream().filter(entry -> entry.getValue() == casterId)
                .filter(entry -> !staticSummons.contains(entry.getKey()))
                .filter(entry -> fighters.get(entry.getKey()).alive()).count();
        return alive < 1 + bonus(casterId, Statistic.SUMMONS);
    }

    /** L'invoqué entre dans le combat et joue juste après celui qui l'a invoqué. */
    public void addSummon(Fighter summon, long summonerId, boolean playing) {
        if (fighters.containsKey(summon.id()) || !fighters.containsKey(summonerId)) {
            throw new IllegalArgumentException("Cannot summon " + summon.id() + " for " + summonerId);
        }
        fighters.put(summon.id(), summon);
        summoners.put(summon.id(), summonerId);
        if (!playing) {
            staticSummons.add(summon.id());
        }
        List<Long> sequence = new ArrayList<>(order);
        int position = sequence.indexOf(summonerId) + 1;
        sequence.add(position, summon.id());
        if (position <= turnIndex) {
            turnIndex++;
        }
        order = List.copyOf(sequence);
    }

    /**
     * Ceux qui tombent avec lui : ses invocations encore debout, et les leurs.
     *
     * @return les invoqués qui tombent
     */
    public List<Long> dropSummonsOf(long summonerId) {
        List<Long> dropped = new ArrayList<>();
        summoners.forEach((summonId, owner) -> {
            if (owner == summonerId && fighters.get(summonId).alive()) {
                dropped.add(summonId);
            }
        });
        dropped.forEach(summonId -> {
            fighters.put(summonId, fighters.get(summonId).killed());
            fallen(summonId);
        });
        new ArrayList<>(dropped).forEach(summonId -> dropped.addAll(dropSummonsOf(summonId)));
        return dropped;
    }

    // ------------------------------------------------------------------ pièges et glyphes

    public List<Mark> marks() {
        return List.copyOf(marks);
    }

    public void addMark(Mark mark) {
        marks.add(Objects.requireNonNull(mark, "mark"));
    }

    public void removeMark(Mark mark) {
        marks.remove(mark);
    }

    /** Le piège dans lequel ce combattant vient d'entrer. */
    public Optional<Mark> trapAt(int cellId) {
        return marks.stream().filter(mark -> mark.trap() && mark.cells().contains(cellId)).findFirst();
    }

    /** Les glyphes qui couvrent cette cellule. */
    public List<Mark> glyphsAt(int cellId) {
        return marks.stream().filter(mark -> !mark.trap() && mark.cells().contains(cellId)).toList();
    }

    /** Le trajet coupé à la première cellule piégée : on s'y arrête. */
    public MovementPath stopAtTrap(MovementPath path, MapLayout layout) {
        for (int cell : path.cells(layout)) {
            if (cell != path.destination() && trapAt(cell).isPresent()) {
                return path.stoppedAt(cell, layout).orElse(path);
            }
        }
        return path;
    }

    /** Les glyphes arrivés au bout depuis le dernier appel, à retirer de l'écran. */
    public List<Mark> takeExpiredMarks() {
        List<Mark> taken = List.copyOf(expiredMarks);
        expiredMarks.clear();
        return taken;
    }

    private void expireMarksOf(long casterId) {
        List<Mark> kept = new ArrayList<>();
        for (Mark mark : marks) {
            Mark next = mark.casterId() == casterId ? mark.elapsed() : mark;
            if (next.expired()) {
                expiredMarks.add(mark);
            } else {
                kept.add(next);
            }
        }
        marks.clear();
        marks.addAll(kept);
    }

    /** Hors de combat d'un coup, quelle que soit sa vie. */
    public void kill(long targetId) {
        Fighter target = fighters.get(targetId);
        if (target != null && target.alive()) {
            fighters.put(targetId, target.killed());
            dropCarriedOf(targetId);
            fallen(targetId);
        }
    }

    // ------------------------------------------------------------------ Raulebaque et Laisse spirituelle

    /** La cellule de chacun au début du combat ; les invocations n'en ont pas. */
    public Map<Long, Integer> startCells() {
        return Map.copyOf(startCells);
    }

    /** Le dernier tombé de cette équipe (hors invocations) qui peut encore être relevé. */
    public Optional<Fighter> lastFallen(FightTeam team) {
        for (int i = fallenOrder.size() - 1; i >= 0; i--) {
            Fighter fighter = fighters.get(fallenOrder.get(i));
            if (fighter != null && fighter.dead() && fighter.team() == team) {
                return Optional.of(fighter);
            }
        }
        return Optional.empty();
    }

    /** Il a quitté le combat (fuite, abandon) : aucune Laisse spirituelle ne le relèvera. */
    public void forbidRevival(long fighterId) {
        fallenOrder.remove(Long.valueOf(fighterId));
    }

    /**
     * Relève un combattant tombé sur une cellule libre, avec cette vie ; il rejoue à sa place dans l'ordre de jeu.
     *
     * @return faux s'il n'est pas tombé ou si la cellule est prise
     */
    public boolean revive(long fighterId, int cellId, int life) {
        Fighter fighter = fighters.get(fighterId);
        if (fighter == null || fighter.alive() || occupant(cellId).isPresent()) {
            return false;
        }
        fighters.put(fighterId, fighter.revived(cellId, life));
        fallenOrder.remove(Long.valueOf(fighterId));
        return true;
    }

    // ------------------------------------------------------------------ effets qui durent

    /** Les effets qui durent sur ce combattant. */
    public List<Buff> buffs(long fighterId) {
        return List.copyOf(buffs.getOrDefault(fighterId, List.of()));
    }

    /** Ce que son apprivoisement en cours ajoute, en pour cent, à ses chances de capture ; vide s'il n'apprivoise pas. */
    public OptionalInt taming(long fighterId) {
        return buffs(fighterId).stream().map(Buff::effect).filter(Buff.Effect.Taming.class::isInstance)
                .mapToInt(effect -> ((Buff.Effect.Taming) effect).percent()).max();
    }

    /** Ce que sa capture d'âmes en cours ajoute, en pour cent, aux chances de sa pierre ; vide s'il ne capture pas. */
    public OptionalInt soulCapture(long fighterId) {
        return buffs(fighterId).stream().map(Buff::effect).filter(Buff.Effect.SoulCapture.class::isInstance)
                .mapToInt(effect -> ((Buff.Effect.SoulCapture) effect).percent()).max();
    }

    /**
     * Ce que le combat compte d'après les effets (invocations, échecs critiques, dommages et réductions physiques ou
     * magiques) : ses effets en cours plus ce que donne son équipement.
     */
    public int bonus(long fighterId, Statistic statistic) {
        return buffTotal(fighterId, statistic) + gear(fighterId).bonus(statistic);
    }

    /** Ce que son équipement apporte en combat ; rien pour un monstre. */
    public Gear gear(long fighterId) {
        Fighter fighter = fighters.get(fighterId);
        return fighter != null && fighter.combatant() instanceof Combatant.Player player ? player.gear() : Gear.NONE;
    }

    /** Somme des bonus et malus de ses effets sur cette valeur. */
    public int buffTotal(long fighterId, Statistic statistic) {
        return buffs.getOrDefault(fighterId, List.of()).stream().map(Buff::effect)
                .filter(effect -> effect instanceof Buff.Effect.Modifier modifier && modifier.statistic() == statistic)
                .mapToInt(effect -> ((Buff.Effect.Modifier) effect).amount()).sum();
    }

    /**
     * Les effets partis depuis le dernier appel, au bout de leur durée ou à la mort de leur lanceur, sur des
     * combattants encore debout : à retirer de l'écran (états, invisibilité, apparence, PA et PM).
     */
    public List<EndedBuff> takeEndedBuffs() {
        List<EndedBuff> taken = List.copyOf(endedBuffs);
        endedBuffs.clear();
        return taken;
    }

    /**
     * Un effet parti.
     *
     * @param fighterId  qui le portait
     * @param casterFell il est parti parce que son lanceur est tombé, avant la fin de sa durée
     */
    public record EndedBuff(long fighterId, Buff buff, boolean casterFell) {
        public EndedBuff {
            Objects.requireNonNull(buff, "buff");
        }
    }

    /** Les états dans lesquels est ce combattant. */
    public Set<Integer> states(long fighterId) {
        return buffs.getOrDefault(fighterId, List.of()).stream().map(Buff::effect)
                .filter(Buff.Effect.State.class::isInstance).map(effect -> ((Buff.Effect.State) effect).stateId())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Pose un effet qui dure. Un bonus ou un malus compte tout de suite : sur celui qui joue, ses PA ou PM
     * restants bougent aussi.
     */
    public void addBuff(long targetId, Buff buff) {
        Fighter target = fighters.get(targetId);
        if (target == null || target.dead() || buff.expired()) {
            return;
        }
        if (buff.effect() instanceof Buff.Effect.Modifier modifier) {
            modify(targetId, modifier.statistic(), modifier.amount());
        }
        buffs.computeIfAbsent(targetId, id -> new ArrayList<>()).add(buff);
    }

    /**
     * Désenvoûtement : retire tous les effets qui durent sur ce combattant.
     *
     * @return les effets retirés
     */
    public List<Buff> removeBuffs(long targetId) {
        List<Buff> carried = buffs.remove(targetId);
        if (carried == null) {
            return List.of();
        }
        // Désenvoûter ne fait pas descendre de sa monture
        List<Buff> removed = new ArrayList<>();
        for (Buff buff : carried) {
            if (isRidingState(buff)) {
                buffs.computeIfAbsent(targetId, id -> new ArrayList<>()).add(buff);
            } else {
                removed.add(buff);
            }
        }
        removed.forEach(buff -> revert(targetId, buff));
        return List.copyOf(removed);
    }

    /** @return le combattant était dans cet état */
    public boolean removeState(long targetId, int stateId) {
        List<Buff> carried = buffs.getOrDefault(targetId, new ArrayList<>());
        return carried.removeIf(buff -> buff.effect() instanceof Buff.Effect.State state && state.stateId() == stateId);
    }

    /** Ce combattant passera son prochain tour. */
    public void skipNextTurn(long fighterId) {
        if (fighters.containsKey(fighterId)) {
            skippingTurn.add(fighterId);
        }
    }

    /**
     * À appeler au début de son tour.
     *
     * @return il devait passer ce tour (une seule fois)
     */
    public boolean takeSkippedTurn(long fighterId) {
        return skippingTurn.remove(fighterId);
    }

    /** Fin du tour de ce combattant : ses effets perdent un tour, ceux qui arrivent à 0 s'en vont. */
    private void expireBuffsOf(long fighterId) {
        List<Buff> carried = buffs.get(fighterId);
        if (carried == null) {
            return;
        }
        List<Buff> kept = new ArrayList<>();
        for (Buff buff : carried) {
            Buff elapsed = buff.elapsed();
            if (elapsed.expired()) {
                revert(fighterId, buff);
                ended(fighterId, buff, false);
            } else {
                kept.add(elapsed);
            }
        }
        buffs.put(fighterId, kept);
    }

    /**
     * Il vient de tomber : ses propres effets s'arrêtent, et ceux qu'il avait posés sur les autres aussi, comme en
     * 1.29 (un sacrifice, un vol de PA ou un poison cessent avec leur lanceur).
     */
    private void fallen(long fighterId) {
        fallenOrder.remove(Long.valueOf(fighterId));
        if (!summoners.containsKey(fighterId)) {
            fallenOrder.add(fighterId);
        }
        buffs.remove(fighterId);
        endedBuffs.removeIf(ended -> ended.fighterId() == fighterId);
        buffs.forEach((carrierId, carried) -> carried.removeIf(buff -> {
            boolean cast = buff.casterId() == fighterId;
            if (cast) {
                revert(carrierId, buff);
                ended(carrierId, buff, true);
            }
            return cast;
        }));
    }

    private void ended(long carrierId, Buff buff, boolean casterFell) {
        if (fighters.get(carrierId) != null && fighters.get(carrierId).alive()) {
            endedBuffs.add(new EndedBuff(carrierId, buff, casterFell));
        }
    }

    private void revert(long fighterId, Buff buff) {
        if (buff.effect() instanceof Buff.Effect.Modifier modifier) {
            modify(fighterId, modifier.statistic(), -modifier.amount());
        }
    }

    private void modify(long fighterId, Statistic statistic, int amount) {
        Fighter fighter = fighters.get(fighterId);
        if (fighter == null) {
            return;
        }
        fighters.put(fighterId, statistic.apply(fighter, amount));
        if (isTurnOf(fighterId)) {
            if (statistic == Statistic.ACTION_POINTS) {
                remainingActionPoints = Math.max(0, remainingActionPoints + amount);
            } else if (statistic == Statistic.MOVEMENT_POINTS) {
                remainingMovementPoints = Math.max(0, remainingMovementPoints + amount);
            }
        }
    }

    /** Le combattant debout sur cette cellule. */
    public Optional<Fighter> fighterAt(int cellId) {
        return occupant(cellId);
    }

    /** Cellules où se tient un combattant debout. */
    public Set<Integer> occupiedCells() {
        return fighters.values().stream().filter(Fighter::alive).map(Fighter::cellId)
                .collect(Collectors.toCollection(HashSet::new));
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

    /**
     * L'équipe qui a encore quelqu'un debout quand l'autre n'a plus personne. Un percepteur tombé fait perdre son
     * équipe, même s'il lui reste des défenseurs.
     */
    public Optional<FightTeam> winner() {
        if (fighters.values().stream().anyMatch(fighter ->
                fighter.combatant() instanceof Combatant.Collector && fighter.dead())) {
            return Optional.of(FightTeam.CHALLENGERS);
        }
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

    /** Les combattants debout de cette équipe, sans les invocations (elles ne gagnent pas un combat). */
    private Stream<Fighter> living(FightTeam team) {
        return fighters.values().stream().filter(fighter -> fighter.team() == team && fighter.alive()
                && !summoners.containsKey(fighter.id()));
    }

    /** Le combattant debout sur la case ; un porté est caché par son porteur. */
    private Optional<Fighter> occupant(int cellId) {
        return fighters.values().stream().filter(fighter -> fighter.alive() && fighter.cellId() == cellId)
                .filter(fighter -> !carried.containsValue(fighter.id()))
                .findFirst();
    }

    private record PendingMove(long fighterId, int cost) {
    }
}
