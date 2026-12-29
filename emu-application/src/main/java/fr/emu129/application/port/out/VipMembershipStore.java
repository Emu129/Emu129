package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.account.AccountId;

/** Les abonnements VIP des comptes, communs à tous les serveurs de jeu. */
public interface VipMembershipStore {

    /** La fin de l'abonnement, passée ou à venir ; vide si le compte n'en a jamais eu. */
    Optional<Instant> findExpiry(AccountId accountId);

    /** Les comptes dont l'abonnement court encore à cet instant. */
    Set<AccountId> findActive(Instant now);
}
