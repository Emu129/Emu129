package fr.emu129.application.port.out;

/** Ticket à usage unique qui fait passer un compte du serveur de connexion au serveur de jeu. */
public record GameTicket(String value) {

    public GameTicket {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Ticket value is required");
        }
    }
}
