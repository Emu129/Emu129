package fr.emu129.application.port.in.character;

import java.util.Objects;

import fr.emu129.domain.account.AccountId;

/** Demande brute venue du client : le nom, la classe et le genre sont validés par le cas d'usage. */
public record CreateCharacterCommand(
        AccountId accountId,
        String name,
        int breedId,
        int genderId,
        int primaryColor,
        int secondaryColor,
        int tertiaryColor) {

    public CreateCharacterCommand {
        Objects.requireNonNull(accountId, "accountId");
    }
}
