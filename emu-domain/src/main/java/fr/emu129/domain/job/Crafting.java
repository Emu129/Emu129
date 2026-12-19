package fr.emu129.domain.job;

/** Règles des ateliers selon le niveau de métier (valeurs d'iCore 0.2.7). */
public final class Crafting {

    private Crafting() {
    }

    /** Cases de la fenêtre de fabrication : 2 avant le niveau 10, puis 3 plus une tous les 20 niveaux, 9 au 100. */
    public static int slots(int level) {
        if (level < 10) {
            return 2;
        }
        if (level >= CharacterJob.MAX_LEVEL) {
            return 9;
        }
        return level / 20 + 3;
    }

    /**
     * Chance de réussir une recette qui remplit toutes les cases, en pourcentage : 50 % avant le niveau 10, puis
     * 54 % et 5 % de plus par dizaine. Une recette qui laisse au moins deux cases vides réussit toujours.
     */
    public static int fullSlotsChance(int level) {
        if (level < 10) {
            return 50;
        }
        return Math.min(100, 54 + (level / 10 - 1) * 5);
    }
}
