package fr.emu129.infrastructure.combat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/**
 * Un combat prêt à recevoir un seul effet de sort, sur une grande carte vide : le lanceur, un allié, son
 * invocation, un ennemi à toucher, un autre juste à côté et un dernier hors de portée des petites zones. Le sort
 * part vers les x croissants.
 */
final class SpellScene {

    static final long CASTER = 7;
    static final long ALLY = 8;
    static final long ENEMY = -1;
    static final long NEIGHBOUR = -2;
    static final long ATTACKER = -3;
    static final long SUMMON = -10;
    static final int LIFE = 60_000;
    static final int MAX_LIFE = 100_000;
    /** Force des coups d'essai portés aux cibles pour mesurer une armure ou un renvoi. */
    static final int PROBE = 1_000;
    static final int CASTER_LEVEL = 200;

    private static final int WIDTH = 30;
    private static final int CELLS = 1_977;
    private static final int CENTER = 990;
    private static final int ACTION_POINTS = 100;
    private static final int MOVEMENT_POINTS = 50;
    private static final int LONGEST_CAST = 6;
    static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 34, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(CELLS))));
    private static final MonsterTemplate MONSTER = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final FighterStats CASTER_STATS = new FighterStats(100, 200, 300, 400, 5, 10, 7, 0, 0, 0, 0, 0, 0,
            0, 60, 0);
    private static final FighterStats ALLY_STATS = new FighterStats(40, 60, 80, 100, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0);
    private static final FighterStats ENEMY_STATS = new FighterStats(20, 40, 60, 80, 0, 0, 0, 0, 0, 1, 2, 3, 4, 5, 0,
            0);
    private static final FighterStats ATTACKER_STATS = FighterStats.NONE;
    private static final Resistances ENEMY_RESISTANCES = new Resistances(10, 20, -30, 5, 15, 0, 0);

    final Fight fight;
    final SpellLevel level;
    final SpellEffect effect;
    final int targetCell;
    final ScriptedRandom random;

    /**
     * @param level  le niveau de sort, réduit à l'effet à essayer
     * @param effect cet effet, qui part à coup sûr
     */
    SpellScene(Breed breed, SpellLevel level, SpellEffect effect, ScriptedRandom random, CombatCatalog catalog) {
        this.level = level;
        this.effect = effect;
        this.random = random;
        int distance = Math.clamp(LONGEST_CAST, level.range().min(), Math.max(level.range().min(),
                level.range().max()));
        this.targetCell = shifted(CENTER, distance, 0);
        Map<Long, Integer> cells = places(distance);
        List<Fighter> fighters = new ArrayList<>();
        fighters.add(fighter(CASTER, FightTeam.CHALLENGERS, player(CASTER, breed), CENTER, CASTER_STATS,
                Resistances.NONE, 100, Map.of(level.spellId(), level)));
        fighters.add(fighter(ALLY, FightTeam.CHALLENGERS, player(ALLY, Breed.IOP), cells.get(ALLY), ALLY_STATS,
                Resistances.NONE, 90, Map.of()));
        fighters.add(enemy(ENEMY, cells.get(ENEMY), ENEMY_STATS, ENEMY_RESISTANCES));
        fighters.add(enemy(NEIGHBOUR, cells.get(NEIGHBOUR), ENEMY_STATS, ENEMY_RESISTANCES));
        fighters.add(enemy(ATTACKER, cells.get(ATTACKER), ATTACKER_STATS, Resistances.NONE));
        this.fight = new Fight(1, 1, new MonsterGroup((int) ENEMY, cells.get(ENEMY), Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(MONSTER, 2))),
                new FightPlaces(List.of(CENTER), List.of(cells.get(ENEMY))), fighters);
        fight.useCatalog(catalog);
        fight.start();
        fight.beginNextTurn();
        fight.addSummon(new Fighter(SUMMON, FightTeam.CHALLENGERS, new Combatant.Monster(MONSTER, 1), 2,
                cells.get(SUMMON), LIFE, MAX_LIFE, 10, 6, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true,
                false), ALLY, true);
        level.requiredStates().stream().filter(state -> state != Fight.CARRYING_STATE)
                .forEach(state -> addState(CASTER, state));
        if (level.requiredStates().contains(Fight.CARRYING_STATE)) {
            fight.carry(CASTER, ALLY);
        }
    }

    /**
     * Qui se tient où : sur la case visée, quelqu'un que l'effet accepte (personne si le sort veut une case libre,
     * le lanceur si le sort ne part que sur lui).
     */
    private Map<Long, Integer> places(int distance) {
        int neighbour = effect.area().shape() == 'L' ? shifted(targetCell, Math.min(3, effect.area().size()), 0)
                : shifted(targetCell, 0, 1);
        int beside = shifted(targetCell, 0, -1);
        int behind = shifted(targetCell, 0, -2);
        int away = shifted(targetCell, 0, -7);
        int attacker = shifted(targetCell, -1, 11);
        long onTarget = 0;
        if (distance > 0 && !level.range().freeCell()) {
            onTarget = effect.targets().accepts(false, false, false) ? ENEMY
                    : effect.targets().accepts(false, true, false) ? ALLY
                    : effect.targets().accepts(false, true, true) ? SUMMON : ENEMY;
        }
        int ally = pushesNeighbour() ? shifted(CENTER, 1, 0) : beside;
        return Map.of(ENEMY, onTarget == ENEMY ? targetCell : away, NEIGHBOUR, neighbour,
                ALLY, onTarget == ALLY ? targetCell : ally, SUMMON, onTarget == SUMMON ? targetCell : behind,
                ATTACKER, attacker);
    }

    /** Peur : c'est le voisin du lanceur qui part vers la case visée. */
    private boolean pushesNeighbour() {
        return effect.effectId() == 783;
    }

    private static int shifted(int cell, int dx, int dy) {
        return GRID.cellAt(GRID.x(cell) + dx, GRID.y(cell) + dy).orElseThrow();
    }

    private static Combatant player(long id, Breed breed) {
        return new Combatant.Player(new PlayerCharacter(new CharacterId(id), new AccountId(1),
                new CharacterName(id == CASTER ? "Lanceur" : "Allie"), breed, Gender.MALE, new Level(CASTER_LEVEL),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, CENTER)), Accessories.NONE);
    }

    private static Fighter enemy(long id, int cell, FighterStats stats, Resistances resistances) {
        return fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(MONSTER, 1), cell, stats, resistances,
                (int) id, Map.of());
    }

    private static Fighter fighter(long id, FightTeam team, Combatant combatant, int cell, FighterStats stats,
                                   Resistances resistances, int initiative, Map<Integer, SpellLevel> spells) {
        return new Fighter(id, team, combatant, CASTER_LEVEL, cell, LIFE, MAX_LIFE, ACTION_POINTS, MOVEMENT_POINTS,
                initiative, resistances, stats, spells, true, false);
    }

    void addState(long fighterId, int state) {
        addBuff(fighterId, 950, new Buff.Effect.State(state));
    }

    void addBuff(long fighterId, int effectId, Buff.Effect effect) {
        fight.addBuff(fighterId, new Buff(fighterId, 0, new SpellEffect(effectId, 0, 0, 0, -1, 0, "",
                AreaOfEffect.SINGLE_CELL), Buff.FOREVER, effect));
    }

    SpellCasting.Outcome cast() {
        return SpellCasting.cast(fight, GRID, CASTER, level.spellId(), targetCell, random);
    }

    Fighter fighter(long id) {
        return fight.fighter(id).orElseThrow();
    }

    int life(long id) {
        return fighter(id).life();
    }

    int distance(int from, int to) {
        return GRID.distance(from, to);
    }

    boolean free(int cell) {
        return fight.fighterAt(cell).isEmpty();
    }

    /** La cellule atteinte en avançant de {@code steps} pas dans la direction qui va de {@code from} à {@code to}. */
    int along(int from, int to, int steps) {
        int dx = Integer.signum(GRID.x(to) - GRID.x(from));
        int dy = Integer.signum(GRID.y(to) - GRID.y(from));
        return shifted(from, dx * steps, dy * steps);
    }

    /** Ceux que l'effet doit toucher, calculés à part du moteur : la forme de la zone, puis les cibles admises. */
    Set<Long> expectedTargets() {
        Set<Long> targets = new LinkedHashSet<>();
        if (effect.targets().onlyCaster()) {
            return Set.of(CASTER);
        }
        for (Fighter fighter : fight.fighters()) {
            if (covers(fighter.cellId()) && fight.fighterAt(fighter.cellId()).map(Fighter::id)
                    .filter(id -> id == fighter.id()).isPresent()
                    && effect.targets().accepts(fighter.id() == CASTER, fighter.team() == FightTeam.CHALLENGERS,
                    fighter.id() == SUMMON)) {
                targets.add(fighter.id());
            }
        }
        return targets;
    }

    boolean covers(int cell) {
        int dx = GRID.x(cell) - GRID.x(targetCell);
        int dy = GRID.y(cell) - GRID.y(targetCell);
        int size = effect.area().size();
        return switch (effect.area().shape()) {
            case 'P' -> dx == 0 && dy == 0;
            case 'C' -> Math.abs(dx) + Math.abs(dy) <= size;
            case 'X' -> (dx == 0 || dy == 0) && Math.abs(dx) + Math.abs(dy) <= size;
            case 'L' -> dy == 0 && dx >= 0 && dx <= size;
            default -> throw new IllegalStateException("Unexpected area " + effect.area());
        };
    }

    /**
     * Un coup d'essai de l'attaquant, sans aucun bonus, sur ce combattant : il passe par un piège posé sous ses
     * pieds, ce qui permet de frapper hors de son tour.
     */
    void probe(long victim, Element element) {
        int effectId = switch (element) {
            case WATER -> 96;
            case EARTH -> 97;
            case AIR -> 98;
            case FIRE -> 99;
            case NEUTRAL -> 100;
        };
        SpellEffect hit = new SpellEffect(effectId, PROBE, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL);
        SpellLevel spell = new SpellLevel(9_999, 1, 1, 1, new SpellLevel.CastRange(0, 1, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE, List.of(hit), List.of(), Set.of(), Set.of());
        int cell = fighter(victim).cellId();
        fight.addMark(new Mark(ATTACKER, FightTeam.DEFENDERS, cell, Set.of(cell), 0, 0, spell, true, 1));
        SpellCasting.enterCell(fight, GRID, victim, random);
    }

    /** L'attaquant vient au contact de ce combattant. */
    void bringAttackerNextTo(long victim) {
        int cell = fighter(victim).cellId();
        // celui d'à côté laisse la place de reculer
        fight.relocate(NEIGHBOUR, shifted(targetCell, 3, 5));
        for (int[] step : new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
            int next = shifted(cell, step[0], step[1]);
            // la place derrière la cible doit être libre aussi, pour qu'elle puisse reculer
            if (free(next) && free(shifted(cell, -step[0], -step[1]))) {
                fight.relocate(ATTACKER, next);
                return;
            }
        }
        throw new IllegalStateException("No free cell next to " + victim);
    }

    /** Quelqu'un entre dans cette cellule. */
    Optional<SpellCasting.TrapTriggered> enter(long fighterId, int cell) {
        fight.relocate(fighterId, cell);
        return SpellCasting.enterCell(fight, GRID, fighterId, random);
    }

    /** Joue les tours jusqu'au début du prochain tour de ce combattant, poisons et glyphes compris. */
    void playUntilTurnOf(long fighterId) {
        do {
            SpellCasting.endTurn(fight, GRID, fight.current().orElseThrow().id(), random);
            long next = fight.beginNextTurn().orElseThrow().id();
            SpellCasting.startTurn(fight, GRID, next, random);
        } while (!fight.isTurnOf(fighterId));
    }
}
