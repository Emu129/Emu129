package fr.emu129.domain.bot;

import java.util.Objects;

/**
 * Comment les bots se conduisent avec les joueurs et leur économie.
 *
 * @param helpPercent    chances, pour chaque bot de la carte, de rejoindre le combat d'un joueur de son niveau
 * @param selling        ils mettent leur butin en vente à l'hôtel de vente
 * @param buying         ils y achètent ce qui leur sert
 * @param dailyPurchases achats par jour, pour tous les bots de ce serveur
 * @param talk           ce qu'ils disent
 * @param stalls         ce que valent leurs étals de marchand
 */
public record BotHabits(int helpPercent, boolean selling, boolean buying, int dailyPurchases, BotTalk talk,
                        BotStallMode stalls) {

    public static final int MAX_DAILY_PURCHASES = 5_000;
    private static final int WHOLE = 100;

    public static final BotHabits DEFAULT = new BotHabits(50, true, true, 200);

    public BotHabits {
        Objects.requireNonNull(talk, "talk");
        Objects.requireNonNull(stalls, "stalls");
    }

    public BotHabits(int helpPercent, boolean selling, boolean buying, int dailyPurchases) {
        this(helpPercent, selling, buying, dailyPurchases, BotTalk.DEFAULT, BotStallMode.SHOWCASE);
    }

    public BotHabits helping(int percent) {
        return new BotHabits(percent, selling, buying, dailyPurchases, talk, stalls);
    }

    public BotHabits trading(boolean sells, boolean buys, int purchases) {
        return new BotHabits(helpPercent, sells, buys, purchases, talk, stalls);
    }

    public BotHabits talking(BotTalk words) {
        return new BotHabits(helpPercent, selling, buying, dailyPurchases, words, stalls);
    }

    public BotHabits keeping(BotStallMode mode) {
        return new BotHabits(helpPercent, selling, buying, dailyPurchases, talk, mode);
    }

    boolean hasValidHelp() {
        return helpPercent >= 0 && helpPercent <= WHOLE;
    }

    boolean hasValidTrade() {
        return dailyPurchases >= 0 && dailyPurchases <= MAX_DAILY_PURCHASES;
    }
}
