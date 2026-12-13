package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.account.AccountId;

public interface GameTicketStore {

    GameTicket issue(AccountId accountId);

    /** Consomme le ticket : un second appel avec le même ticket renvoie vide. */
    Optional<AccountId> redeem(GameTicket ticket);
}
