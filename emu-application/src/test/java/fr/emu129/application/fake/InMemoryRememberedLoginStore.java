package fr.emu129.application.fake;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.domain.account.AccountId;

public final class InMemoryRememberedLoginStore implements RememberedLoginStore {

    private record Login(AccountId accountId, Instant expiresAt) {
    }

    private final Map<String, Login> logins = new HashMap<>();

    public boolean isEmpty() {
        return logins.isEmpty();
    }

    @Override
    public void add(AccountId accountId, String keyHash, Instant expiresAt) {
        logins.put(keyHash, new Login(accountId, expiresAt));
    }

    @Override
    public Optional<AccountId> find(String keyHash, Instant now) {
        return Optional.ofNullable(logins.get(keyHash)).filter(login -> login.expiresAt().isAfter(now))
                .map(Login::accountId);
    }

    @Override
    public void extend(String keyHash, Instant expiresAt) {
        logins.computeIfPresent(keyHash, (hash, login) -> new Login(login.accountId(), expiresAt));
    }

    @Override
    public void remove(String keyHash) {
        logins.remove(keyHash);
    }

    @Override
    public void removeAll(AccountId accountId) {
        logins.values().removeIf(login -> login.accountId().equals(accountId));
    }

    @Override
    public void removeExpired(Instant now) {
        logins.values().removeIf(login -> !login.expiresAt().isAfter(now));
    }
}
