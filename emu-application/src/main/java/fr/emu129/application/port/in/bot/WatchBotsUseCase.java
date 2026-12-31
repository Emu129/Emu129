package fr.emu129.application.port.in.bot;

import java.util.List;

import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotAnomaly;

/** Relire ce que les bots ont fait et ce qu'ils ont relevé. */
public interface WatchBotsUseCase {

    /** De la plus récente à la plus ancienne. */
    List<BotAnomaly> anomalies();

    /** Les oublie toutes ; celles qui reviennent seront notées à nouveau. */
    void forgetAnomalies();

    /** Les dernières actions de ce bot, la plus ancienne d'abord ; vide s'il n'est pas en jeu. */
    List<BotAction> journalOf(String botName);

    /** Le serveur sait à qui signaler les anomalies. */
    boolean canReport();
}
