package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;

/** Le solde d'ogrines des comptes et son historique, communs à tous les serveurs de jeu. */
public interface OgrineLedger {

    /** Le solde du compte ; 0 s'il n'a jamais eu d'ogrines. */
    long balance(AccountId accountId);

    /**
     * Change le solde et l'écrit dans l'historique. À appeler dans une {@link UnitOfWork} des comptes, avec ce que
     * les ogrines paient.
     *
     * @return faux si le solde passerait sous zéro : rien n'est alors changé
     */
    boolean record(AccountId accountId, OgrineMovement movement);

    /** Les derniers mouvements du compte, le plus récent d'abord. */
    List<OgrineMovement> latest(AccountId accountId, int limit);
}
