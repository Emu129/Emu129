package fr.emu129.protocol.incoming;

import java.util.Optional;
import java.util.function.LongFunction;

/** Lit les messages des maisons (h…) et des codes (K…). */
final class HouseMessageParser {

    private HouseMessageParser() {
    }

    static ClientMessage parseHouse(String raw, String body) {
        return switch (raw.charAt(1)) {
            case 'B' -> number(raw, body, GameRequest.HouseRequest.Purchase::new);
            case 'S' -> number(raw, body, GameRequest.HouseRequest.PriceChange::new);
            case 'V' -> new GameRequest.HouseRequest.SaleClose();
            case 'Q' -> number(raw, body, GameRequest.HouseRequest.KickOut::new);
            case 'G' -> parseSharing(raw, body);
            default -> new ClientMessage.Unknown(raw);
        };
    }

    private static ClientMessage parseSharing(String raw, String body) {
        return switch (body) {
            case "" -> new GameRequest.HouseRequest.ShareQuery();
            case "+" -> new GameRequest.HouseRequest.Sharing(true);
            case "-" -> new GameRequest.HouseRequest.Sharing(false);
            default -> Numbers.parseInt(body).<ClientMessage>map(GameRequest.HouseRequest.ShareRights::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "expected a sum of rights"));
        };
    }

    /** KK type|code : le type (ouvrir ou choisir un code) répète la fenêtre que le serveur a ouverte. */
    static ClientMessage parseCode(String raw, String body) {
        return switch (raw.charAt(1)) {
            case 'K' -> body.startsWith("0|") || body.startsWith("1|")
                    ? new GameRequest.HouseRequest.CodeEntry(noCode(body.substring(2)))
                    : new ClientMessage.Malformed(raw, "expected type|code");
            case 'V' -> new GameRequest.HouseRequest.CodeClose();
            default -> new ClientMessage.Unknown(raw);
        };
    }

    private static String noCode(String code) {
        return code.equals("-") ? "" : code;
    }

    private static ClientMessage number(String raw, String field, LongFunction<ClientMessage> request) {
        Optional<Long> value = Numbers.parseLong(field);
        return value.isPresent() ? request.apply(value.get()) : new ClientMessage.Malformed(raw, "expected a number");
    }
}
