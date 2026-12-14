package fr.emu129.domain.fight;

import java.util.Objects;

import fr.emu129.domain.monster.Resistances;

/**
 * Un combattant à un instant du combat.
 *
 * @param id             identifiant vu par le client : celui du personnage, négatif pour un monstre
 * @param actionPoints   PA au début de chacun de ses tours
 * @param movementPoints PM au début de chacun de ses tours
 * @param ready          prêt pendant le placement (les monstres le sont toujours)
 */
public record Fighter(long id, FightTeam team, Combatant combatant, int level, int cellId, int life, int maxLife,
                      int actionPoints, int movementPoints, int initiative, Resistances resistances, boolean ready,
                      boolean dead) {

    public Fighter {
        Objects.requireNonNull(team, "team");
        Objects.requireNonNull(combatant, "combatant");
        Objects.requireNonNull(resistances, "resistances");
        if (life < 0 || maxLife < 1 || life > maxLife) {
            throw new IllegalArgumentException("Invalid life " + life + "/" + maxLife + " of fighter " + id);
        }
    }

    public boolean isPlayer() {
        return combatant instanceof Combatant.Player;
    }

    public boolean alive() {
        return !dead;
    }

    public Fighter at(int newCellId) {
        return new Fighter(id, team, combatant, level, newCellId, life, maxLife, actionPoints, movementPoints,
                initiative, resistances, ready, dead);
    }

    public Fighter withReady(boolean newReady) {
        return new Fighter(id, team, combatant, level, cellId, life, maxLife, actionPoints, movementPoints,
                initiative, resistances, newReady, dead);
    }

    /** Hors de combat : plus de vie. */
    public Fighter killed() {
        return new Fighter(id, team, combatant, level, cellId, 0, maxLife, actionPoints, movementPoints, initiative,
                resistances, ready, true);
    }
}
