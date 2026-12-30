package fr.emu129.domain.fight;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Un combattant à un instant du combat.
 *
 * @param id             identifiant vu par le client : celui du personnage, négatif pour un monstre
 * @param actionPoints   PA au début de chacun de ses tours
 * @param movementPoints PM au début de chacun de ses tours
 * @param stats          caractéristiques et bonus qui jouent sur les sorts
 * @param spells         sorts qu'il peut lancer, au niveau où il les connaît, par numéro de sort
 * @param ready          prêt pendant le placement (les monstres le sont toujours)
 */
public record Fighter(long id, FightTeam team, Combatant combatant, int level, int cellId, int life, int maxLife,
                      int actionPoints, int movementPoints, int initiative, Resistances resistances,
                      FighterStats stats, Map<Integer, SpellLevel> spells, boolean ready, boolean dead) {

    public Fighter {
        Objects.requireNonNull(team, "team");
        Objects.requireNonNull(combatant, "combatant");
        Objects.requireNonNull(resistances, "resistances");
        Objects.requireNonNull(stats, "stats");
        spells = Map.copyOf(spells);
        if (life < 0 || maxLife < 1 || life > maxLife) {
            throw new IllegalArgumentException("Invalid life " + life + "/" + maxLife + " of fighter " + id);
        }
    }

    /** Le double d'un joueur lui ressemble, mais personne n'est derrière : comme toute invocation, son id est négatif. */
    public boolean isPlayer() {
        return id > 0 && combatant instanceof Combatant.Player;
    }

    /** Quarts de vie perdus : 0 au-dessus des trois quarts de sa vie maximale, 3 au dernier quart. */
    public int wounds() {
        int quarter = Math.ceilDiv(4 * Math.max(0, life), Math.max(1, maxLife));
        return Math.clamp(4L - quarter, 0, 3);
    }

    public boolean alive() {
        return !dead;
    }

    public Optional<SpellLevel> spell(int spellId) {
        return Optional.ofNullable(spells.get(spellId));
    }

    public Fighter at(int newCellId) {
        return new Fighter(id, team, combatant, level, newCellId, life, maxLife, actionPoints, movementPoints,
                initiative, resistances, stats, spells, ready, dead);
    }

    public Fighter withReady(boolean newReady) {
        return new Fighter(id, team, combatant, level, cellId, life, maxLife, actionPoints, movementPoints,
                initiative, resistances, stats, spells, newReady, dead);
    }

    /** Vie ramenée entre 0 et le maximum ; à 0, il tombe. */
    public Fighter withLife(int newLife) {
        int clamped = Math.clamp(newLife, 0, maxLife);
        return new Fighter(id, team, combatant, level, cellId, clamped, maxLife, actionPoints, movementPoints,
                initiative, resistances, stats, spells, ready, dead || clamped == 0);
    }

    /** Le même, dans une autre équipe (une invocation rejoint celle de son lanceur). */
    public Fighter inTeam(FightTeam newTeam) {
        return new Fighter(id, newTeam, combatant, level, cellId, life, maxLife, actionPoints, movementPoints,
                initiative, resistances, stats, spells, ready, dead);
    }

    public Fighter withStats(FighterStats newStats) {
        return new Fighter(id, team, combatant, level, cellId, life, maxLife, actionPoints, movementPoints,
                initiative, resistances, newStats, spells, ready, dead);
    }

    public Fighter withResistances(Resistances newResistances) {
        return new Fighter(id, team, combatant, level, cellId, life, maxLife, actionPoints, movementPoints,
                initiative, newResistances, stats, spells, ready, dead);
    }

    /** PA et PM au début de ses tours ; ils peuvent passer sous 0 le temps d'un malus. */
    public Fighter withPoints(int newActionPoints, int newMovementPoints) {
        return new Fighter(id, team, combatant, level, cellId, life, maxLife, newActionPoints, newMovementPoints,
                initiative, resistances, stats, spells, ready, dead);
    }

    /**
     * Vitalité gagnée (ou perdue) : la vie et la vie maximale bougent ensemble. Une perte ne fait pas tomber :
     * il reste au moins 1 point de vie et 1 de vie maximale.
     */
    public Fighter withVitality(int amount) {
        int newMax = Math.max(1, maxLife + amount);
        int newLife = dead ? 0 : Math.clamp((long) life + amount, 1, newMax);
        return new Fighter(id, team, combatant, level, cellId, newLife, newMax, actionPoints, movementPoints,
                initiative, resistances, stats, spells, ready, dead);
    }

    /** Vie maximale réduite (érosion) ; la vie suit si elle dépasse. Il garde au moins 1 de vie maximale. */
    public Fighter eroded(int amount) {
        int newMax = Math.max(1, maxLife - Math.max(0, amount));
        return new Fighter(id, team, combatant, level, cellId, Math.min(life, newMax), newMax, actionPoints,
                movementPoints, initiative, resistances, stats, spells, ready, dead);
    }

    /** Relevé (Laisse spirituelle) sur cette cellule, avec cette vie (au moins 1, au plus son maximum). */
    public Fighter revived(int newCellId, int newLife) {
        return new Fighter(id, team, combatant, level, newCellId, Math.clamp(newLife, 1, Math.max(1, maxLife)),
                maxLife, actionPoints, movementPoints, initiative, resistances, stats, spells, ready, false);
    }

    /** Hors de combat : plus de vie. */
    public Fighter killed() {
        return new Fighter(id, team, combatant, level, cellId, 0, maxLife, actionPoints, movementPoints, initiative,
                resistances, stats, spells, ready, true);
    }
}
