package fr.emu129.protocol.incoming;

/** Lit les messages du serveur de connexion après l'identification. */
public final class LoginMessageParser {

    public ClientMessage parse(String raw) {
        if (raw.startsWith("Af")) {
            return new LoginRequest.QueueStatus();
        }
        if (raw.startsWith("Ax") || raw.startsWith("AF")) {
            return new LoginRequest.ServerCharacterCounts();
        }
        if (raw.startsWith("AX")) {
            return Numbers.parseInt(raw.substring(2))
                    .<ClientMessage>map(LoginRequest.ServerSelection::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "server id is not a number"));
        }
        return new ClientMessage.Unknown(raw);
    }
}
