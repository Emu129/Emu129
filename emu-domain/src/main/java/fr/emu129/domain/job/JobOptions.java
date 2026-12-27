package fr.emu129.domain.job;

/**
 * Conditions d'un artisan, affichées dans la liste des artisans.
 *
 * @param conditions masque du client : 1 payant, 2 gratuit en cas d'échec, 4 ne fournit aucune ressource
 * @param minSlots   nombre d'ingrédients en dessous duquel il ne se déplace pas
 */
public record JobOptions(int conditions, int minSlots) {

    public static final int MIN_SLOTS = 2;
    public static final int MAX_SLOTS = 8;
    /** Gratuit, et prêt à faire les recettes les plus simples. */
    public static final JobOptions DEFAULT = new JobOptions(0, MIN_SLOTS);

    private static final int ALL_CONDITIONS = 7;

    public JobOptions {
        if (!areValid(conditions, minSlots)) {
            throw new IllegalArgumentException("Invalid job options " + conditions + ", " + minSlots);
        }
    }

    public static boolean areValid(int conditions, int minSlots) {
        return conditions >= 0 && conditions <= ALL_CONDITIONS && minSlots >= MIN_SLOTS && minSlots <= MAX_SLOTS;
    }
}
