package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/** Sessions du site, retrouvées par l'empreinte de leur jeton. */
public interface WebSessionStore {

    record StoredSession(AccountId accountId, Instant expiresAt) {
    }

    void add(AccountId accountId, String tokenHash, Instant expiresAt);

    /** La session de ce jeton, si elle est encore valable à cet instant. */
    Optional<StoredSession> find(String tokenHash, Instant now);

    void extend(String tokenHash, Instant expiresAt);

    void remove(String tokenHash);

    /** Ferme toutes les sessions du compte, sauf celle de cette empreinte (vide : toutes). */
    void removeAllExcept(AccountId accountId, String keptTokenHash);

    void removeExpired(Instant now);
}
