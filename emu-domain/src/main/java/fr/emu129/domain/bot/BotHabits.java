package fr.emu129.domain.bot;

import java.util.Objects;

/**
 * Comment les bots se conduisent avec les joueurs et leur économie.
 *
 * @param helpPercent    chances, pour chaque bot de la carte, de rejoindre le combat d'un joueur de son niveau
 * @param groupPercent  chances, pour un bot qui se bat, de suivre une bande et de rejoindre le combat d'un autre bot
 * @param followers      combien de bots au plus suivent un joueur qui les appelle ; à zéro, ils n'écoutent personne
 * @param selling        ils mettent leur butin en vente à l'hôtel de vente
 * @param buying         ils y achètent ce qui leur sert
 * @param dailyPurchases achats par jour, pour tous les bots de ce serveur
 * @param talk           ce qu'ils disent
 * @param stalls         ce que valent leurs étals de marchand
 * @param towerPercent   part des bots en jeu qui se battent dans la tour de la saison, s'il y en a une
 */
public record BotHabits(int helpPercent, int groupPercent, int followers, boolean selling, boolean buying,
                        int dailyPurchases, BotTalk talk, BotStallMode stalls, int towerPercent) {

    /** Avec le joueur, une équipe complète. */
    public static final int MAX_FOLLOWERS = 7;
    public static final int MAX_DAILY_PURCHASES = 5_000;
    private static final int WHOLE = 100;
    private static final int USUAL_GROUPS = 60;
    private static final int USUAL_FOLLOWERS = 3;
    private static final int USUAL_CLIMBERS = 25;

    public static final BotHabits DEFAULT = new BotHabits(50, true, true, 200);

    public BotHabits {
        Objects.requireNonNull(talk, "talk");
        Objects.requireNonNull(stalls, "stalls");
    }

    public BotHabits(int helpPercent, boolean selling, boolean buying, int dailyPurchases) {
        this(helpPercent, USUAL_GROUPS, USUAL_FOLLOWERS, selling, buying, dailyPurchases, BotTalk.DEFAULT,
                BotStallMode.SHOWCASE, USUAL_CLIMBERS);
    }

    public BotHabits helping(int percent) {
        return new BotHabits(percent, groupPercent, followers, selling, buying, dailyPurchases, talk, stalls, towerPercent);
    }

    public BotHabits grouping(int percent) {
        return new BotHabits(helpPercent, percent, followers, selling, buying, dailyPurchases, talk, stalls, towerPercent);
    }

    public BotHabits escorting(int bots) {
        return new BotHabits(helpPercent, groupPercent, bots, selling, buying, dailyPurchases, talk, stalls, towerPercent);
    }

    public BotHabits trading(boolean sells, boolean buys, int purchases) {
        return new BotHabits(helpPercent, groupPercent, followers, sells, buys, purchases, talk, stalls, towerPercent);
    }

    public BotHabits talking(BotTalk words) {
        return new BotHabits(helpPercent, groupPercent, followers, selling, buying, dailyPurchases, words, stalls, towerPercent);
    }

    public BotHabits keeping(BotStallMode mode) {
        return new BotHabits(helpPercent, groupPercent, followers, selling, buying, dailyPurchases, talk, mode, towerPercent);
    }

    public BotHabits climbing(int percent) {
        return new BotHabits(helpPercent, groupPercent, followers, selling, buying, dailyPurchases, talk, stalls, percent);
    }

    boolean hasValidHelp() {
        return helpPercent >= 0 && helpPercent <= WHOLE && groupPercent >= 0 && groupPercent <= WHOLE
                && followers >= 0 && followers <= MAX_FOLLOWERS && towerPercent >= 0 && towerPercent <= WHOLE;
    }

    boolean hasValidTrade() {
        return dailyPurchases >= 0 && dailyPurchases <= MAX_DAILY_PURCHASES;
    }
}
