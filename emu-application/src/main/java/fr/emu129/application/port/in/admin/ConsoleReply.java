package fr.emu129.application.port.in.admin;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.game.TeleportResult;

/**
 * @param teleported renseigné quand la commande a changé le maître du jeu de carte : son client doit la charger
 */
public record ConsoleReply(List<ConsoleLine> lines, Optional<TeleportResult.Teleported> teleported) {

    public ConsoleReply {
        lines = List.copyOf(lines);
        Objects.requireNonNull(teleported, "teleported");
    }

    public static ConsoleReply of(ConsoleLine... lines) {
        return new ConsoleReply(List.of(lines), Optional.empty());
    }

    public record ConsoleLine(Level level, String text) {

        public ConsoleLine {
            Objects.requireNonNull(level, "level");
            Objects.requireNonNull(text, "text");
        }

        public static ConsoleLine info(String text) {
            return new ConsoleLine(Level.INFO, text);
        }

        public static ConsoleLine error(String text) {
            return new ConsoleLine(Level.ERROR, text);
        }

        public static ConsoleLine success(String text) {
            return new ConsoleLine(Level.SUCCESS, text);
        }
    }

    public enum Level {
        INFO,
        ERROR,
        SUCCESS
    }
}
