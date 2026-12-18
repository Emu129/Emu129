package fr.emu129.application.port.in.chat;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.game.TeleportResult;

/**
 * Réponse à une commande du tchat.
 *
 * @param teleported renseigné quand la commande a changé le joueur de carte : son client doit la charger
 */
public record ChatCommandReply(List<Line> lines, Optional<TeleportResult.Teleported> teleported) {

    public ChatCommandReply {
        lines = List.copyOf(lines);
        Objects.requireNonNull(teleported, "teleported");
    }

    public static ChatCommandReply of(Line... lines) {
        return new ChatCommandReply(List.of(lines), Optional.empty());
    }

    /** @param target où la ligne s'affiche */
    public record Line(Target target, String text) {

        public Line {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(text, "text");
        }

        public static Line chat(String text) {
            return new Line(Target.CHAT, text);
        }

        public static Line console(String text) {
            return new Line(Target.CONSOLE, text);
        }
    }

    public enum Target {
        /** Message du serveur dans le tchat. */
        CHAT,
        /** Ligne de la console des maîtres du jeu ; le client l'ouvre s'il ne l'a pas déjà ouverte. */
        CONSOLE
    }
}
