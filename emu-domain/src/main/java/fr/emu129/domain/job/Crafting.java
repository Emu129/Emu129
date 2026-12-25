package fr.emu129.domain.job;

/** Règles des ateliers selon le niveau de métier (valeurs d'iCore 0.2.7). */
public final class Crafting {

    /** Rune de signature : posée avec les ingrédients, elle inscrit le nom de l'artisan sur l'objet. */
    public static final int SIGNATURE_RUNE = 7508;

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

    /**
     * Chance de réussir une recette de tant d'ingrédients, en pourcentage : sûre s'il reste au moins deux cases
     * vides, sinon celle d'une recette qui remplit toutes les cases.
     */
    public static int successChance(int level, int ingredients) {
        return ingredients <= slots(level) - 2 ? 100 : fullSlotsChance(level);
    }

    /**
     * Expérience de métier d'une recette réussie, selon son nombre d'ingrédients et le niveau (table d'iCore) :
     * une recette n'en rapporte plus quand elle est trop simple pour le niveau, et aucune au niveau 100.
     */
    public static int experience(int level, int ingredients) {
        if (level >= CharacterJob.MAX_LEVEL) {
            return 0;
        }
        return switch (ingredients) {
            case 1 -> level < 10 ? 1 : 0;
            case 2 -> level < 60 ? 10 : 0;
            case 3 -> level >= 10 && level < 80 ? 25 : 0;
            case 4 -> level >= 20 ? 50 : 0;
            case 5 -> level >= 40 ? 100 : 0;
            case 6 -> level >= 60 ? 250 : 0;
            case 7 -> level >= 80 ? 500 : 0;
            default -> 0;
        };
    }
}
