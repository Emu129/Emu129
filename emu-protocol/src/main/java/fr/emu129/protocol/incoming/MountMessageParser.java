package fr.emu129.protocol.incoming;

import java.util.Optional;
import java.util.Set;
import java.util.function.LongFunction;

/** Lit les messages des dragodindes (Rd, Rn, Rr, Rx, Rf, Rc, Rp), de la
 * vente des enclos (Rb, Rs, Rv, Ro) et de l'étable (Efm, Efr, Eff, Efc, EfF). */
final class MountMessageParser {

    private static final Set<String> PREFIXES = Set.of("Rd", "Rn", "Rr", "Rx", "Rf", "Rp", "Rc", "Rb", "Rs", "Rv",
            "Ro", "Ef");

    private MountMessageParser() {
    }

    static boolean handles(String prefix) {
        return PREFIXES.contains(prefix);
    }

    static ClientMessage parse(String raw, String prefix, String body) {
        return switch (prefix) {
            case "Rd" -> Numbers.parseLong(body.split("\\|", -1)[0])
                    .<ClientMessage>map(GameRequest.MountRequest.Description::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "mount id is not a number"));
            case "Rn" -> new GameRequest.MountRequest.Rename(body);
            case "Rr" -> new GameRequest.MountRequest.Ride();
            case "Rx" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.MountRequest.ExperienceShare::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "percent is not a number"));
            case "Rf" -> new GameRequest.MountRequest.Free();
            case "Rc" -> new GameRequest.MountRequest.Castrate();
            case "Rp" -> Numbers.parseLong(body)
                    .<ClientMessage>map(GameRequest.MountRequest.ParkedDescription::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "actor id is not a number"));
            case "Rb" -> parsePrice(raw, body, GameRequest.MountRequest.ParkPurchase::new);
            case "Rs" -> parsePrice(raw, body, GameRequest.MountRequest.ParkPriceChange::new);
            case "Rv" -> new GameRequest.MountRequest.ParkSaleClose();
            case "Ro" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.MountRequest.LaidObjectRemoval::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "cell is not a number"));
            case "Ef" -> parseStorage(raw, body);
            default -> new ClientMessage.Unknown(raw);
        };
    }

    private static ClientMessage parsePrice(String raw, String body, LongFunction<ClientMessage> request) {
        Optional<Long> price = Numbers.parseLong(body);
        return price.isPresent() ? request.apply(price.get())
                : new ClientMessage.Malformed(raw, "price is not a number");
    }

    /** Efm départ|arrivée|id, Efr lieu|id|nom, Eff lieu|id, Efc lieu|id ou EfF lieu|id|nourriture|quantité. */
    private static ClientMessage parseStorage(String raw, String body) {
        String[] fields = body.isEmpty() ? new String[0] : body.substring(1).split("\\|", 3);
        if (fields.length < 2) {
            return new ClientMessage.Malformed(raw, "expected a place and a mount id");
        }
        Optional<Integer> place = Numbers.parseInt(fields[0]);
        Optional<Long> mountId = Numbers.parseLong(fields[fields.length == 3 && body.charAt(0) == 'm' ? 2 : 1]);
        Optional<Integer> target = Numbers.parseInt(fields[1]);
        if (place.isEmpty() || mountId.isEmpty()) {
            return new ClientMessage.Malformed(raw, "place or mount id is not a number");
        }
        return switch (body.charAt(0)) {
            case 'm' -> target.filter(to -> fields.length == 3)
                    .<ClientMessage>map(to -> new GameRequest.MountRequest.Move(place.get(), to, mountId.get()))
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "expected two places and a mount id"));
            case 'r' -> new GameRequest.MountRequest.RenameIn(place.get(), mountId.get(),
                    fields.length == 3 ? fields[2] : "");
            case 'f' -> new GameRequest.MountRequest.FreeIn(place.get(), mountId.get());
            case 'c' -> new GameRequest.MountRequest.CastrateIn(place.get(), mountId.get());
            case 'F' -> parseFeeding(raw, place.get(), mountId.get(), fields.length == 3 ? fields[2] : "");
            default -> new ClientMessage.Unknown(raw);
        };
    }

    /** nourriture[|quantité] : une seule si la quantité manque. */
    private static ClientMessage parseFeeding(String raw, int place, long mountId, String meal) {
        String[] fields = meal.split("\\|", 2);
        Optional<Long> foodId = Numbers.parseLong(fields[0]);
        Optional<Integer> quantity = fields.length == 2 ? Numbers.parseInt(fields[1]) : Optional.of(1);
        if (foodId.isEmpty() || quantity.isEmpty()) {
            return new ClientMessage.Malformed(raw, "food or quantity is not a number");
        }
        return new GameRequest.MountRequest.FeedIn(place, mountId, foodId.get(), quantity.get());
    }
}
