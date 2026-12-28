package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/**
 * Connexions gardées par les Uplaunchers et par les jeux ouverts, retrouvées par l'empreinte de leur clé ou de leur
 * jeton.
 */
public interface RememberedLoginStore {

    void add(AccountId accountId, String keyHash, Instant expiresAt);

    /** Le compte de cette clé, si elle est encore valable à cet instant. */
    Optional<AccountId> find(String keyHash, Instant now);

    void extend(String keyHash, Instant expiresAt);

    void remove(String keyHash);

    void removeAll(AccountId accountId);

    void removeExpired(Instant now);
}
