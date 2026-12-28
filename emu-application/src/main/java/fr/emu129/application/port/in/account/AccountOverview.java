package fr.emu129.application.port.in.account;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.domain.account.Account;

/** Ce que le joueur voit de son compte sur le site. */
public record AccountOverview(Account account, List<CharacterSummary> characters) {

    public AccountOverview {
        Objects.requireNonNull(account, "account");
        characters = List.copyOf(characters);
    }
}
