package fr.emu129.domain.alignment;

import java.util.List;

/**
 * Honneur en jeu dans une agression entre ennemis aux ailes déployées. Il dépend des niveaux et des grades moyens des
 * deux équipes : battre plus fort que soi rapporte plus, et une équipe qui dépasse l'autre de plus de vingt niveaux ne
 * gagne rien, comme le client en prévient avant d'agresser.
 */
public final class HonourStakes {

    private static final int BASE_GAIN = 100;
    private static final int LEVEL_GAP = 20;
    private static final int GAIN_PER_GRADE = 3;
    private static final int GAIN_PER_LOSER = 15;
    private static final int LOSS_PERCENT = 5;
    private static final int MIN_LOSS = 50;

    private final int levelGap;
    private final int gradeGap;
    private final int losers;

    public HonourStakes(List<Contender> winners, List<Contender> losers) {
        levelGap = averageLevel(winners) - averageLevel(losers);
        gradeGap = averageGrade(winners) - averageGrade(losers);
        this.losers = losers.size();
    }

    /** Honneur de chaque vainqueur. */
    public int gain() {
        if (isUnfair()) {
            return 0;
        }
        return Math.max(0, BASE_GAIN - Math.max(-LEVEL_GAP, levelGap) - GAIN_PER_GRADE * gradeGap
                + GAIN_PER_LOSER * losers);
    }

    /** Ce que perd un vaincu qui avait cet honneur : une part de celui-ci, sans descendre sous zéro. */
    public int loss(int honour) {
        return isUnfair() ? 0 : Math.min(honour, Math.max(MIN_LOSS, honour * LOSS_PERCENT / 100));
    }

    private boolean isUnfair() {
        return levelGap > LEVEL_GAP;
    }

    private static int averageLevel(List<Contender> team) {
        return (int) team.stream().mapToInt(Contender::level).average().orElse(0);
    }

    private static int averageGrade(List<Contender> team) {
        return (int) team.stream().mapToInt(Contender::grade).average().orElse(0);
    }

    /** Un joueur de l'une des équipes. */
    public record Contender(int level, int grade) {
    }
}
