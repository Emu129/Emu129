package fr.emu129.application.port.in.account.ogrine;

import fr.emu129.domain.account.AccountId;

/** Le solde d'ogrines d'un compte et son historique. */
public interface OgrineAccountUseCase {

    OgrineAccount accountOf(AccountId accountId);
}
