package fr.emu129.domain.bot;

/**
 * Comment les bots grandissent sur ce serveur.
 *
 * @param fromStart         les nouveaux débutent au niveau le plus bas, au lieu d'un niveau au hasard
 * @param experiencePercent ce qu'ils gardent de l'expérience d'un combat, en pour cent de celle d'un joueur
 * @param geared            ils reçoivent l'équipement de leur niveau ; sinon ils ne portent que ce qu'ils ont obtenu en jeu
 */
public record BotGrowth(boolean fromStart, int experiencePercent, boolean geared) {

    public static final int MIN_PERCENT = 1;
    public static final int MAX_PERCENT = 1_000;

    public static final BotGrowth DEFAULT = new BotGrowth(true, 100, false);

    boolean isValid() {
        return experiencePercent >= MIN_PERCENT && experiencePercent <= MAX_PERCENT;
    }
}
