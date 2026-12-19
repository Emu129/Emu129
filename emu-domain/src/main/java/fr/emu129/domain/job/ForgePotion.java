package fr.emu129.domain.job;

/**
 * Une potion de forgemagie : les dégâts neutres d'une arme deviennent des dégâts de l'élément effectId, réduits
 * selon le niveau de la potion (1, 25 ou 50).
 */
public record ForgePotion(int templateId, int effectId, int level) {

    /** Dégâts neutres d'une arme. */
    public static final int NEUTRAL_DAMAGE_EFFECT_ID = 100;

    /** Part des dégâts gardée, en pourcentage : 50 % (niveau 1), 65 % (niveau 25), 85 % (niveau 50). */
    public int keptDamagePercent() {
        if (level >= 50) {
            return 85;
        }
        return level >= 25 ? 65 : 50;
    }

    /** Difficulté de la potion dans le calcul des chances (iCore). */
    int difficulty() {
        if (level >= 50) {
            return 350;
        }
        return level >= 25 ? 175 : 100;
    }
}
