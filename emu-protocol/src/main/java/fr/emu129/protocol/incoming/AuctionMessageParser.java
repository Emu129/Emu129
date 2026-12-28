package fr.emu129.protocol.incoming;

import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.IntFunction;

/** Lit les messages de la fenêtre d'achat des hôtels de vente (EH). */
final class AuctionMessageParser {

    private static final int PURCHASE_FIELDS = 3;

    private AuctionMessageParser() {
    }

    static ClientMessage parse(String raw, String body) {
        if (body.isEmpty()) {
            return new ClientMessage.Unknown(raw);
        }
        String fields = body.substring(1);
        return switch (body.charAt(0)) {
            case 'T' -> number(raw, fields, GameRequest.AuctionRequest.BrowseType::new);
            case 'l' -> number(raw, fields, GameRequest.AuctionRequest.BrowseTemplate::new);
            case 'P' -> number(raw, fields, GameRequest.AuctionRequest.AveragePrice::new);
            case 'S' -> numbers(raw, fields, GameRequest.AuctionRequest.Search::new);
            case 'B' -> parsePurchase(raw, fields);
            default -> new ClientMessage.Unknown(raw);
        };
    }

    private static ClientMessage number(String raw, String field, IntFunction<ClientMessage> request) {
        return Numbers.parseInt(field).map(request::apply)
                .orElseGet(() -> new ClientMessage.Malformed(raw, "id is not a number"));
    }

    private static ClientMessage numbers(String raw, String body,
                                         BiFunction<Integer, Integer, ClientMessage> request) {
        String[] fields = body.split("\\|");
        if (fields.length < 2) {
            return new ClientMessage.Malformed(raw, "expected type|template");
        }
        Optional<Integer> first = Numbers.parseInt(fields[0]);
        Optional<Integer> second = Numbers.parseInt(fields[1]);
        return first.isPresent() && second.isPresent() ? request.apply(first.get(), second.get())
                : new ClientMessage.Malformed(raw, "expected type|template");
    }

    /** EHB ligne|taille du lot|prix. */
    private static ClientMessage parsePurchase(String raw, String body) {
        String[] fields = body.split("\\|");
        if (fields.length < PURCHASE_FIELDS) {
            return new ClientMessage.Malformed(raw, "expected line|lot|price");
        }
        Optional<Integer> line = Numbers.parseInt(fields[0]);
        Optional<Integer> lot = Numbers.parseInt(fields[1]);
        Optional<Long> price = Numbers.parseLong(fields[2]);
        return line.isPresent() && lot.isPresent() && price.isPresent()
                ? new GameRequest.AuctionRequest.Purchase(line.get(), lot.get(), price.get())
                : new ClientMessage.Malformed(raw, "line, lot and price must be numbers");
    }
}
