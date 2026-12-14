package fr.emu129.application.port.in.social;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.PlayerCharacter;

/**
 * Un compte de la liste d'amis ou d'ennemis.
 *
 * @param online personnage en jeu de ce compte, s'il y en a un
 * @param mutual ce compte a lui aussi le joueur dans sa liste : son niveau et son état sont visibles
 */
public record Contact(String accountNickname, Optional<PlayerCharacter> online, boolean mutual) {

    public Contact {
        Objects.requireNonNull(accountNickname, "accountNickname");
        Objects.requireNonNull(online, "online");
    }
}
