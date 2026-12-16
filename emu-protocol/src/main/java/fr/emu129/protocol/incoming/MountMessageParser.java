package fr.emu129.protocol.incoming;

import java.util.Set;

/** Lit les messages des dragodindes (Rd, Rn, Rr, Rx, Rf) et de l'étable (Er). */
final class MountMessageParser {

    private static final Set<String> PREFIXES = Set.of("Rd", "Rn", "Rr", "Rx", "Rf", "Er");
    private static final String PARK_MOVES = "Ccgp";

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
            case "Er" -> parseParkMove(raw, body);
            default -> new ClientMessage.Unknown(raw);
        };
    }

    /** Er action id, par exemple ErC12 ou Erg3. */
    private static ClientMessage parseParkMove(String raw, String body) {
        if (body.length() < 2 || PARK_MOVES.indexOf(body.charAt(0)) < 0) {
            return new ClientMessage.Malformed(raw, "expected C, c, g or p then an id");
        }
        return Numbers.parseLong(body.substring(1))
                .<ClientMessage>map(id -> new GameRequest.MountRequest.ParkMove(body.charAt(0), id))
                .orElseGet(() -> new ClientMessage.Malformed(raw, "id is not a number"));
    }
}
