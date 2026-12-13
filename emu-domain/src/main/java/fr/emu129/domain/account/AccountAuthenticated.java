package fr.emu129.domain.account;

import fr.emu129.domain.shared.DomainEvent;

/** Un compte vient de se connecter. */
public record AccountAuthenticated(AccountId accountId, Username username) implements DomainEvent {
}
