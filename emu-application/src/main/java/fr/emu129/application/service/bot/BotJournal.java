package fr.emu129.application.service.bot;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import fr.emu129.domain.bot.BotAction;

/** Les dernières actions d'un bot en jeu. Ses combats y écrivent aussi, depuis leurs propres fils. */
final class BotJournal {

    private final String botName;
    private final Deque<BotAction> actions = new ArrayDeque<>();

    BotJournal(String botName) {
        this.botName = botName;
    }

    String botName() {
        return botName;
    }

    /** @param size au-delà, les plus anciennes sont oubliées */
    synchronized void add(BotAction action, int size) {
        actions.addLast(action);
        while (actions.size() > size) {
            actions.removeFirst();
        }
    }

    synchronized List<BotAction> actions() {
        return List.copyOf(actions);
    }
}
