package fr.emu129.application.port.in.account;

import java.util.Objects;

import fr.emu129.domain.account.Account;

/** Un compte vu par l'administration, avec son nombre de personnages. */
public record AccountSummary(Account account, int characterCount) {

    public AccountSummary {
        Objects.requireNonNull(account, "account");
    }
}
