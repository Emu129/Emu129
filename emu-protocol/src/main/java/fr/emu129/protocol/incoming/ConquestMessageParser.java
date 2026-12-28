package fr.emu129.protocol.incoming;

import fr.emu129.protocol.incoming.GameRequest.ConquestRequest;

/** Lit les messages de la conquête de territoire (C…). */
final class ConquestMessageParser {

    private ConquestMessageParser() {
    }

    static ClientMessage parse(String raw) {
        return switch (raw.substring(1)) {
            case "B" -> new ConquestRequest.BonusQuery();
            case "b" -> new ConquestRequest.BalanceQuery();
            case "IJ" -> new ConquestRequest.PrismWatch();
            case "IV" -> new ConquestRequest.PrismWatchEnd();
            case "FJ" -> new ConquestRequest.Defence();
            case "FV" -> new ConquestRequest.DefenceEnd();
            case "WJ" -> new ConquestRequest.WorldWatch();
            case "WV" -> new ConquestRequest.WorldWatchEnd();
            default -> raw.startsWith("CFS") ? parseExchange(raw) : new ClientMessage.Unknown(raw);
        };
    }

    private static ClientMessage parseExchange(String raw) {
        return Numbers.parseLong(raw.substring("CFS".length())).filter(id -> id > 0)
                .<ClientMessage>map(ConquestRequest.PlaceExchange::new)
                .orElseGet(() -> new ClientMessage.Malformed(raw, "player id is not a positive number"));
    }
}
