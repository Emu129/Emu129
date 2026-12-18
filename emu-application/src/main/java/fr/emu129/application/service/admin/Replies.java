package fr.emu129.application.service.admin;

import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;

/** Petits outils partagés par les commandes de la console. */
final class Replies {

    private Replies() {
    }

    static ConsoleReply error(String text) {
        return ConsoleReply.of(ConsoleLine.error(text));
    }

    static ConsoleReply success(String text) {
        return ConsoleReply.of(ConsoleLine.success(text));
    }

    static Optional<Integer> number(String text) {
        try {
            return Optional.of(Integer.parseInt(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
