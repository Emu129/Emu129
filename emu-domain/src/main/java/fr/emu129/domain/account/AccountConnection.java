package fr.emu129.domain.account;

import java.time.Instant;
import java.util.Objects;

/**
 * Une entrée en jeu d'un compte.
 *
 * @param maskedAddress adresse IP du joueur sans ce qui l'identifie : seule sa fin est gardée
 */
public record AccountConnection(Instant at, String maskedAddress) {

    public AccountConnection {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(maskedAddress, "maskedAddress");
    }
}
