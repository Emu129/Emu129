package fr.emu129.domain.fight;

import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.spell.SpellLevel;

/**
 * Un piège ou un glyphe posé sur le sol. Un piège se déclenche (et disparaît) quand un combattant entre dans sa
 * zone ; un glyphe frappe ceux qui y commencent leur tour, tant qu'il dure.
 *
 * @param cellId         cellule centrale
 * @param cells          cellules couvertes
 * @param size           taille de la zone, pour l'afficher au client
 * @param color          couleur de la zone au client
 * @param spell          sort lancé par le piège ou le glyphe sur ceux qu'il touche
 * @param remainingTurns tours du lanceur avant que le glyphe ne s'en aille (un piège reste jusqu'à son
 *                       déclenchement)
 */
public record Mark(long casterId, FightTeam team, int cellId, Set<Integer> cells, int size, int color,
                   SpellLevel spell, boolean trap, int remainingTurns) {

    public Mark {
        Objects.requireNonNull(team, "team");
        Objects.requireNonNull(spell, "spell");
        cells = Set.copyOf(cells);
    }

    Mark elapsed() {
        return trap ? this : new Mark(casterId, team, cellId, cells, size, color, spell, false, remainingTurns - 1);
    }

    boolean expired() {
        return !trap && remainingTurns <= 0;
    }
}
