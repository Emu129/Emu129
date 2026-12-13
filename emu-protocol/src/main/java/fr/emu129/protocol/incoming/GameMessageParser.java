package fr.emu129.protocol.incoming;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** Lit les messages du serveur de jeu. */
public final class GameMessageParser {

    private static final List<String> ACKNOWLEDGED_PREFIXES = List.of("Ai", "Ag", "Ak");
    private static final int CREATION_FIELDS = 6;

    public ClientMessage parse(String raw) {
        if (raw.equals("ping") || raw.equals("qping")) {
            return new GameRequest.Ping(raw.startsWith("q"));
        }
        if (raw.length() < 2) {
            return new ClientMessage.Unknown(raw);
        }
        String prefix = raw.substring(0, 2);
        String body = raw.substring(2);
        if (ACKNOWLEDGED_PREFIXES.contains(prefix)) {
            return new GameRequest.Acknowledged(prefix);
        }
        return switch (prefix) {
            case "AT" -> body.isBlank()
                    ? new ClientMessage.Malformed(raw, "empty ticket")
                    : new GameRequest.Ticket(body.trim());
            case "AV" -> new GameRequest.Region();
            case "Af" -> new GameRequest.QueueStatus();
            case "AL" -> new GameRequest.CharacterList();
            case "AP" -> new GameRequest.RandomName();
            case "AA" -> parseCreation(raw, body);
            case "AD" -> parseDeletion(raw, body);
            case "GC" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.GameContextCreation::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "context type is not a number"));
            case "GI" -> new GameRequest.MapInformation();
            case "BM" -> parseChatMessage(raw, body);
            case "AS" -> Numbers.parseLong(body)
                    .<ClientMessage>map(GameRequest.CharacterSelection::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "character id is not a number"));
            default -> new ClientMessage.Unknown(raw);
        };
    }

    /** AA nom|classe|genre|couleur1|couleur2|couleur3 */
    private static ClientMessage parseCreation(String raw, String body) {
        String[] fields = body.split("\\|", -1);
        if (fields.length < CREATION_FIELDS) {
            return new ClientMessage.Malformed(raw, "expected " + CREATION_FIELDS + " fields");
        }
        int[] numbers = new int[CREATION_FIELDS - 1];
        for (int i = 1; i < CREATION_FIELDS; i++) {
            OptionalInt number = Numbers.parseIntStrict(fields[i]);
            if (number.isEmpty()) {
                return new ClientMessage.Malformed(raw, "field " + i + " is not a number");
            }
            numbers[i - 1] = number.getAsInt();
        }
        return new GameRequest.CharacterCreation(fields[0], numbers[0], numbers[1], numbers[2], numbers[3], numbers[4]);
    }

    /** AD id|réponse */
    private static ClientMessage parseDeletion(String raw, String body) {
        String[] fields = body.split("\\|", 2);
        Optional<Long> id = Numbers.parseLong(fields[0]);
        if (id.isEmpty()) {
            return new ClientMessage.Malformed(raw, "character id is not a number");
        }
        return new GameRequest.CharacterDeletion(id.get(), fields.length > 1 ? fields[1] : "");
    }

    /** BM canal|texte|objets ; le texte peut lui-même contenir des « | ». */
    private static ClientMessage parseChatMessage(String raw, String body) {
        int firstSeparator = body.indexOf('|');
        if (firstSeparator < 1) {
            return new ClientMessage.Malformed(raw, "missing chat channel");
        }
        String channel = body.substring(0, firstSeparator);
        String rest = body.substring(firstSeparator + 1);
        int lastSeparator = rest.lastIndexOf('|');
        return lastSeparator < 0
                ? new GameRequest.ChatMessage(channel, rest, "")
                : new GameRequest.ChatMessage(channel, rest.substring(0, lastSeparator),
                        rest.substring(lastSeparator + 1));
    }
}
