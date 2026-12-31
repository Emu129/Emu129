package fr.emu129.domain.bot;

/**
 * Les bots servent aussi de testeurs : ce qu'ils font est noté, et ce qui cloche est relevé. Coupé tant que personne ne le
 * demande.
 *
 * @param journalSize  dernières actions gardées pour chaque bot en jeu
 * @param reporting    un ticket est ouvert pour chaque nouvelle anomalie, si le serveur connaît l'outil de suivi
 * @param dailyReports tickets ouverts par jour, au plus
 */
public record BotWatch(boolean enabled, int journalSize, boolean reporting, int dailyReports) {

    public static final int MIN_JOURNAL = 20;
    public static final int MAX_JOURNAL = 1_000;
    public static final int MAX_DAILY_REPORTS = 50;

    public static final BotWatch DEFAULT = new BotWatch(false, 100, false, 5);

    boolean isValid() {
        return journalSize >= MIN_JOURNAL && journalSize <= MAX_JOURNAL && dailyReports >= 0
                && dailyReports <= MAX_DAILY_REPORTS;
    }
}
