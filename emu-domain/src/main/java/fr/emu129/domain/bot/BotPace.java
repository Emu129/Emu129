package fr.emu129.domain.bot;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;

/** À quel rythme joue un bot, toute sa vie : c'est ce qui sépare peu à peu leurs niveaux. */
public enum BotPace {

    ASSIDUOUS("Acharné", 4, 150),
    REGULAR("Régulier", 2, 100),
    CASUAL("Occasionnel", 1, 60);

    private static final int OUT_OF = 10;
    private static final int ASSIDUOUS_ONES = 2;
    private static final int REGULAR_ONES = 5;
    private static final int WHOLE = 100;

    private final String label;
    private final int eagerness;
    private final int stayPercent;

    BotPace(String label, int eagerness, int stayPercent) {
        this.label = Objects.requireNonNull(label, "label");
        this.eagerness = eagerness;
        this.stayPercent = stayPercent;
    }

    /** Il tient à son numéro, reçu à la suite : sur dix, deux acharnés, cinq réguliers, trois occasionnels. */
    public static BotPace of(CharacterId bot) {
        long rank = bot.value() % OUT_OF;
        if (rank < ASSIDUOUS_ONES) {
            return ASSIDUOUS;
        }
        return rank < ASSIDUOUS_ONES + REGULAR_ONES ? REGULAR : CASUAL;
    }

    public String label() {
        return label;
    }

    /** L'envie de revenir après une absence : le plus impatient passe d'abord. */
    public long impatienceAfter(long secondsAway) {
        return secondsAway * eagerness;
    }

    public int stayOf(int minutes) {
        return minutes * stayPercent / WHOLE;
    }
}
