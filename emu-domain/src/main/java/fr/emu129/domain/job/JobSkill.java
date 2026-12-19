package fr.emu129.domain.job;

import java.util.Objects;

/**
 * Ce qu'un métier permet de faire d'un objet interactif : récolter une ressource ou travailler à un atelier.
 *
 * @param minLevel      niveau de métier à partir duquel la compétence est connue
 * @param minQuantity   exemplaires récoltés au moins, au niveau requis
 * @param maxQuantity   exemplaires récoltés au plus, au niveau requis
 * @param quantityGrows vrai si la récolte rapporte un exemplaire de plus tous les cinq niveaux
 * @param experience    expérience de métier gagnée à chaque récolte
 */
public record JobSkill(int skillId, int jobId, Kind kind, int minLevel, int minQuantity, int maxQuantity,
                       boolean quantityGrows, int experience) {

    /** Une récolte dure 12 secondes, un dixième de seconde de moins par niveau de métier. */
    static final int BASE_HARVEST_MILLIS = 12_000;
    static final int HARVEST_MILLIS_PER_LEVEL = 100;
    /** Une récolte rapporte un exemplaire de plus tous les cinq niveaux. */
    static final int LEVELS_PER_EXTRA_RESOURCE = 5;

    public enum Kind {
        /** Récolter une ressource (couper, faucher, pêcher…). */
        HARVEST,
        /** Fabriquer ou améliorer un objet à un atelier. */
        CRAFT
    }

    public JobSkill {
        Objects.requireNonNull(kind, "kind");
        if (minLevel < 1 || minLevel > CharacterJob.MAX_LEVEL || minQuantity > maxQuantity || experience < 0) {
            throw new IllegalArgumentException("Invalid job skill " + skillId);
        }
    }

    /** Une compétence d'atelier, connue dès le niveau 1. */
    public static JobSkill craft(int skillId, int jobId) {
        return new JobSkill(skillId, jobId, Kind.CRAFT, 1, 0, 0, false, 0);
    }

    public boolean isHarvest() {
        return kind == Kind.HARVEST;
    }

    public boolean knownAt(int level) {
        return level >= minLevel;
    }

    /** Exemplaires récoltés au moins, à ce niveau de métier. */
    public int minQuantityAt(int level) {
        return Math.max(1, minQuantity + extraResources(level));
    }

    /** Exemplaires récoltés au plus, à ce niveau de métier. */
    public int maxQuantityAt(int level) {
        return Math.max(1, maxQuantity + extraResources(level));
    }

    /** Durée d'une récolte, en millisecondes, à ce niveau de métier. */
    public int harvestMillisAt(int level) {
        return BASE_HARVEST_MILLIS - HARVEST_MILLIS_PER_LEVEL * level;
    }

    private int extraResources(int level) {
        return quantityGrows ? level / LEVELS_PER_EXTRA_RESOURCE - minLevel / LEVELS_PER_EXTRA_RESOURCE : 0;
    }
}
