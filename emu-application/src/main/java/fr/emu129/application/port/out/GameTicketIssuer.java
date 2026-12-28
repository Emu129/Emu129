package fr.emu129.application.port.out;

import fr.emu129.domain.account.AccountId;

/** Crée le ticket que le joueur présentera au serveur de jeu. */
public interface GameTicketIssuer {

    GameTicket issue(AccountId accountId);
}
