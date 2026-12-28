package fr.emu129.domain.chat;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import fr.emu129.domain.world.MapPosition;

/**
 * Ce que fait une commande du tchat réglée en base : une ou plusieurs actions séparées par des points-virgules, chacune
 * écrite {@code NOM paramètres}, par exemple {@code TELEPORT 10114 239; MESSAGE Bons achats !}.
 */
public sealed interface CommandAction {

    /** {@code TELEPORT <carte> <cellule>}. */
    record Teleport(MapPosition destination) implements CommandAction {

        public Teleport {
            Objects.requireNonNull(destination, "destination");
        }
    }

    /** {@code MESSAGE <texte>} : une ligne du tchat, vue du seul joueur. */
    record Message(String text) implements CommandAction {

        public Message {
            if (text.isBlank()) {
                throw new IllegalArgumentException("A MESSAGE action needs a text");
            }
        }
    }

    /** @throws IllegalArgumentException si une action est inconnue ou mal écrite */
    static List<CommandAction> parseAll(String script) {
        return Arrays.stream(script.split(";"))
                .map(String::strip)
                .filter(action -> !action.isEmpty())
                .map(CommandAction::parse)
                .toList();
    }

    private static CommandAction parse(String action) {
        String[] words = action.split("\\s+", 2);
        String parameters = words.length == 1 ? "" : words[1];
        return switch (words[0].toUpperCase(Locale.ROOT)) {
            case "TELEPORT" -> new Teleport(position(action, parameters));
            case "MESSAGE" -> new Message(parameters);
            default -> throw new IllegalArgumentException("Unknown action: " + action);
        };
    }

    private static MapPosition position(String action, String parameters) {
        String[] numbers = parameters.split("\\s+");
        if (numbers.length != 2) {
            throw new IllegalArgumentException("Expected TELEPORT <map> <cell>: " + action);
        }
        return new MapPosition(Integer.parseInt(numbers[0]), Integer.parseInt(numbers[1]));
    }
}
