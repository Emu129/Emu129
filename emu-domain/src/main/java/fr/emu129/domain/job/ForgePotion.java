package fr.emu129.domain.job;

/**
 * Une potion de forgemagie : les dégâts neutres d'une arme deviennent des dégâts de l'élément effectId, réduits
 * selon le niveau de la potion (1, 25 ou 50).
 */
public record ForgePotion(int templateId, int effectId, int level) {

    /** Dégâts neutres d'une arme. */
    public static final int NEUTRAL_DAMAGE_EFFECT_ID = 100;
    /** Vol de vie neutre d'une arme : aucune potion ne le change, seule la commande des maîtres du jeu le fait. */
    public static final int NEUTRAL_LIFE_STEAL_EFFECT_ID = 95;

    /** Vol de vie du même élément : eau 96 et 91, terre 97 et 92, air 98 et 93, feu 99 et 94. */
    int lifeStealEffectId() {
        return effectId - NEUTRAL_DAMAGE_EFFECT_ID + NEUTRAL_LIFE_STEAL_EFFECT_ID;
    }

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
