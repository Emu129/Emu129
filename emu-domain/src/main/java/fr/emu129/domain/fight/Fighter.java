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

    public boolean isPlayer() {
        return combatant instanceof Combatant.Player;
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

    /** Hors de combat : plus de vie. */
    public Fighter killed() {
        return new Fighter(id, team, combatant, level, cellId, 0, maxLife, actionPoints, movementPoints, initiative,
                resistances, stats, spells, ready, true);
    }
}
