package fr.emu129.application.port.in.social;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.social.ContactNote;

/**
 * Un compte de la liste d'amis ou d'ennemis.
 *
 * @param note     ce que le joueur a noté sur ce compte
 * @param online   personnage en jeu de ce compte, s'il y en a un
 * @param mutual   ce compte a lui aussi le joueur dans sa liste : son niveau et son état sont visibles
 * @param fighting ce personnage est en combat
 */
public record Contact(String accountNickname, ContactNote note, Optional<PlayerCharacter> online, boolean mutual,
                      boolean fighting) {

    public Contact {
        Objects.requireNonNull(accountNickname, "accountNickname");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(online, "online");
    }
}
