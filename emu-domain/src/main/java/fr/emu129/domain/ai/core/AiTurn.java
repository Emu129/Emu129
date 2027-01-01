package fr.emu129.domain.ai.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightFormulas;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.challenge.ChallengeDiscipline;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.MovementPath;

/**
 * Le tour d'un monstre en cours : ce qu'il perçoit du combat et les gestes de base qu'il peut faire. Chaque geste
 * réussi est appliqué au combat tout de suite et noté dans {@link #steps()}.
 */
public final class AiTurn {

    private static final int PERCENT = 100;

    private final Fight fight;
    private final FightGrid grid;
    private final long selfId;
    private final RandomGenerator random;
    private final ChallengeDiscipline discipline;
    private final List<AiStep> steps = new ArrayList<>();
    private boolean endedByCast;

    public AiTurn(Fight fight, FightGrid grid, long selfId, RandomGenerator random) {
        this(fight, grid, selfId, random, ChallengeDiscipline.NONE);
    }

    /** @param discipline ce qu'il s'interdit pour ne pas faire échouer les challenges du combat */
    public AiTurn(Fight fight, FightGrid grid, long selfId, RandomGenerator random, ChallengeDiscipline discipline) {
        this.fight = Objects.requireNonNull(fight, "fight");
        this.grid = Objects.requireNonNull(grid, "grid");
        this.selfId = selfId;
        this.random = Objects.requireNonNull(random, "random");
        this.discipline = Objects.requireNonNull(discipline, "discipline");
    }

    public Fight fight() {
        return fight;
    }

    public FightGrid grid() {
        return grid;
    }

    public long selfId() {
        return selfId;
    }

    public Fighter self() {
        return fight.fighter(selfId).orElseThrow();
    }

    public List<AiStep> steps() {
        return List.copyOf(steps);
    }

    /** Plus rien à jouer : ce n'est plus son tour, le combat est fini ou un échec critique l'a arrêté. */
    public boolean over() {
        return endedByCast || !fight.isTurnOf(selfId) || fight.winner().isPresent() || !self().alive();
    }

    /** L'un de ces choix, au hasard et à chances égales. */
    public <T> T pick(List<T> options) {
        return options.get(random.nextInt(options.size()));
    }

    public int actionPoints() {
        return fight.remainingActionPoints();
    }

    public int movementPoints() {
        return fight.remainingMovementPoints();
    }

    /** Ennemis debout qu'il voit, du plus proche au plus loin. */
    public List<Fighter> enemies() {
        Fighter self = self();
        return fight.fighters().stream()
                .filter(other -> other.alive() && other.team() != self.team() && !fight.isInvisible(other.id()))
                .sorted(Comparator.comparingInt((Fighter other) -> grid.distance(self.cellId(), other.cellId()))
                        .thenComparingLong(Fighter::id))
                .toList();
    }

    /** Ceux de ces ennemis qu'il peut attaquer : tous, sauf si un challenge lui en désigne. */
    public List<Fighter> prey() {
        return discipline.prey(enemies());
    }

    /** Alliés debout, lui compris. */
    public List<Fighter> allies() {
        Fighter self = self();
        return fight.fighters().stream().filter(other -> other.alive() && other.team() == self.team()).toList();
    }

    public static int lifePercent(Fighter fighter) {
        return fighter.maxLife() <= 0 ? 0 : fighter.life() * PERCENT / fighter.maxLife();
    }

    /** Ses sorts de ce rôle, les plus chers en PA d'abord. */
    public List<SpellLevel> spells(SpellRole role) {
        return self().spells().values().stream().filter(role::matches).filter(discipline::permits)
                .sorted(Comparator.comparingInt(SpellLevel::actionPoints).reversed()
                        .thenComparingInt(SpellLevel::spellId))
                .toList();
    }

    public boolean inContact() {
        return !fight.adjacentEnemies(selfId, grid).isEmpty();
    }

    /** Au contact d'un ennemi qui mérite qu'il y reste. */
    public boolean holdsPrey() {
        return inContact() && (discipline.free() || MovementMap.touches(grid, self().cellId(), prey()));
    }

    /** Il pourrait lancer ce sort sur cette cellule s'il se tenait sur {@code fromCell}. */
    public boolean canCastFrom(int fromCell, SpellLevel spell, int targetCell) {
        return fight.castRefusalFrom(selfId, spell.spellId(), fromCell, targetCell, grid).isEmpty();
    }

    public boolean canCast(SpellLevel spell, int targetCell) {
        return canCastFrom(self().cellId(), spell, targetCell) && discipline.permits(spell, targetCell);
    }

    /** Portée du sort avec ses bonus. */
    public int reach(SpellLevel spell) {
        int bonus = spell.range().boostable() ? self().stats().range() : 0;
        return Math.max(spell.range().min(), spell.range().max() + bonus);
    }

    /**
     * Où viser avec ce sort : chaque ennemi qu'il peut attaquer, du plus proche au plus loin, et sa propre case si la
     * portée le permet.
     */
    public List<Integer> aims(SpellLevel spell) {
        List<Integer> cells = new ArrayList<>(prey().stream().map(Fighter::cellId).toList());
        if (spell.range().min() == 0) {
            cells.add(self().cellId());
        }
        return cells;
    }

    /** Il a déjà lancé ce sort depuis le début du tour. */
    public boolean alreadyCast(SpellLevel spell) {
        return steps.stream().anyMatch(step -> step instanceof AiStep.Cast cast && cast.spellId() == spell.spellId());
    }

    /** Ses attaques, même celles qu'un challenge lui interdit pour l'instant. */
    public List<SpellLevel> knownAttacks() {
        return self().spells().values().stream().filter(SpellRole.ATTACK::matches).toList();
    }

    /** Il a déjà frappé (ou essayé de frapper) quelqu'un depuis le début du tour. */
    public boolean hasAttacked() {
        return knownAttacks().stream().anyMatch(this::alreadyCast);
    }

    /** Ce combattant porte encore un effet de ce sort. */
    public boolean carries(Fighter fighter, SpellLevel spell) {
        return fight.buffs(fighter.id()).stream().anyMatch(buff -> buff.spellId() == spell.spellId());
    }

    /** Une de ses attaques peut toucher un ennemi ce tour-ci, d'où il est ou en marchant. */
    public boolean canAttackThisTurn() {
        Set<Integer> positions = CastPositions.of(this, spells(SpellRole.ATTACK), prey());
        return inContact() ? positions.contains(self().cellId())
                : movementMap().cells().stream().anyMatch(positions::contains);
    }

    /** Ce sort lui laisse de quoi frapper ensuite, ou il ne pourrait frapper personne ce tour-ci de toute façon. */
    public boolean sparesAttack(SpellLevel spell) {
        int left = actionPoints() - spell.actionPoints();
        return spells(SpellRole.ATTACK).stream().anyMatch(attack -> attack.actionPoints() <= left)
                || !canAttackThisTurn();
    }

    /** Lance le sort s'il le peut. */
    public boolean cast(SpellLevel spell, int targetCell) {
        if (over() || !canCast(spell, targetCell)) {
            return false;
        }
        SpellCasting.Outcome outcome = SpellCasting.cast(fight, grid, selfId, spell.spellId(), targetCell, random);
        if (!(outcome instanceof SpellCasting.Outcome.Cast done)) {
            return false;
        }
        steps.add(new AiStep.Cast(spell.spellId(), done));
        endedByCast = done.endsTurn();
        discipline.cast(done.level(), done.events());
        return true;
    }

    /**
     * Les cases où il peut aller ce tour-ci, avec ses PM et sans échapper au tacle. Quand un challenge dit où finir
     * son tour, seulement celles qui conviennent, s'il peut en atteindre une.
     */
    public MovementMap movementMap() {
        MovementMap map = MovementMap.of(this, discipline.spendable(movementPoints()));
        return map.cells().stream().anyMatch(discipline::mayStop) ? map.keeping(discipline::mayStop) : map;
    }

    /** Il peut finir son tour là où il est. */
    public boolean mayStopHere() {
        return discipline.mayStop(self().cellId());
    }

    public boolean mayStop(int cell) {
        return discipline.mayStop(cell);
    }

    /** Les PM qu'un challenge lui demande encore de dépenser. */
    public int owedMovementPoints() {
        return discipline.owed(movementPoints());
    }

    /**
     * Au contact d'ennemis, il faut leur échapper avant de bouger (même règle que pour les joueurs).
     *
     * @return vrai s'il peut bouger ; sinon il a perdu ses PM et c'est noté
     */
    public boolean escapeContact() {
        List<Fighter> tacklers = fight.tacklers(selfId, grid);
        if (tacklers.isEmpty()) {
            return true;
        }
        int chance = FightFormulas.escapeChance(self().stats().agility(),
                tacklers.stream().map(enemy -> enemy.stats().agility()).toList());
        if (random.nextInt(PERCENT) < chance) {
            return true;
        }
        steps.add(new AiStep.Tackled(fight.tackle(selfId)));
        return false;
    }

    /** Marche jusqu'à cette case par le chemin de la carte ; s'arrête sur un piège. */
    public boolean moveTo(MovementMap map, int destination) {
        if (over() || destination == self().cellId() || !map.reaches(destination)) {
            return false;
        }
        MovementPath path = fight.stopAtTrap(map.pathTo(destination), grid.layout());
        OptionalInt cost = fight.move(selfId, path, grid.layout());
        if (cost.isEmpty()) {
            return false;
        }
        fight.finishMove(selfId);
        steps.add(new AiStep.Move(path, cost.getAsInt()));
        SpellCasting.enterCell(fight, grid, selfId, random).ifPresent(triggered -> steps.add(new AiStep.Trap(triggered)));
        return true;
    }
}
