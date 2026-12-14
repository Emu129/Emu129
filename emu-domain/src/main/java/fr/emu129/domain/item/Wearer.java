package fr.emu129.domain.item;

import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.character.Level;

/**
 * Le personnage qui porte les objets, vu par son inventaire : de quoi vérifier le niveau et les conditions
 * d'un objet. Les bonus de l'équipement viennent de l'inventaire lui-même.
 *
 * @param baseStats caractéristiques de base, sans équipement (PA, PM, points investis…)
 */
public record Wearer(Level level, int breedId, int genderId, long kamas, String name, Stats baseStats) {

    public Wearer {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(baseStats, "baseStats");
    }

    /** Personnage dont on ne connaît que le niveau : aucune classe, aucun sexe, aucune caractéristique. */
    public static Wearer atLevel(Level level) {
        return new Wearer(level, 0, -1, 0, "", Stats.NONE);
    }

    ConditionSubject with(Stats equipment, Set<Integer> ownedTemplateIds) {
        return new ConditionSubject(level.value(), breedId, genderId, kamas, name, baseStats,
                baseStats.plus(equipment), ownedTemplateIds);
    }
}
