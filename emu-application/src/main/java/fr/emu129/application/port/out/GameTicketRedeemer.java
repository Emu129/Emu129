package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/** Côté serveur de jeu : reconnaît le compte derrière un ticket créé par le serveur de connexion. */
public interface GameTicketRedeemer {

    /** Consomme le ticket : un second appel avec le même ticket renvoie vide. */
    Optional<AccountId> redeem(GameTicket ticket);
}
