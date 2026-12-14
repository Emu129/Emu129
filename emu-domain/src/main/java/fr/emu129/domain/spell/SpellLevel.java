package fr.emu129.domain.spell;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Un niveau de sort, tel que le combat le lancera.
 *
 * @param requiredLevel           niveau de personnage requis, 0 pour un sort de monstre
 * @param range                   portée et conditions sur la case visée
 * @param criticalHitRate         1 chance sur n de coup critique, 0 jamais
 * @param criticalFailureRate     1 chance sur n d'échec critique, 0 jamais
 * @param criticalFailureEndsTurn un échec critique termine le tour
 * @param limits                  nombre de lancers et délai entre deux
 * @param effects                 effets normaux, dans l'ordre du client
 * @param criticalEffects         effets du coup critique
 * @param requiredStates          états dans lesquels le lanceur doit être
 * @param forbiddenStates         états qui empêchent de le lancer
 */
public record SpellLevel(int spellId, int grade, int requiredLevel, int actionPoints, CastRange range,
                         int criticalHitRate, int criticalFailureRate, boolean criticalFailureEndsTurn,
                         CastLimits limits, List<SpellEffect> effects, List<SpellEffect> criticalEffects,
                         Set<Integer> requiredStates, Set<Integer> forbiddenStates) {

    public SpellLevel {
        Objects.requireNonNull(range, "range");
        Objects.requireNonNull(limits, "limits");
        effects = List.copyOf(effects);
        criticalEffects = List.copyOf(criticalEffects);
        requiredStates = Set.copyOf(requiredStates);
        forbiddenStates = Set.copyOf(forbiddenStates);
        if (grade < 1 || grade > Spell.MAX_LEVEL || actionPoints < 0) {
            throw new IllegalArgumentException("Invalid level " + grade + " of spell " + spellId);
        }
    }

    /**
     * Portée du sort.
     *
     * @param boostable la portée augmente avec les bonus de portée du lanceur
     * @param lineOnly  seulement en ligne droite
     * @param freeCell  seulement sur une case libre
     */
    public record CastRange(int min, int max, boolean boostable, boolean lineOnly, boolean lineOfSight,
                            boolean freeCell) {
        public CastRange {
            if (min < 0 || max < 0) {
                throw new IllegalArgumentException("Negative range");
            }
        }
    }

    /**
     * Combien de fois on peut le lancer : 0 pour sans limite.
     *
     * @param cooldown tours à attendre entre deux lancers
     */
    public record CastLimits(int perTurn, int perTarget, int cooldown) {
        public static final CastLimits NONE = new CastLimits(0, 0, 0);
    }
}
