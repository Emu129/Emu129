package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;

public final class InMemoryAccountRepository implements AccountRepository {

    private final List<Account> accounts = new ArrayList<>();

    @Override
    public Optional<Account> findByUsername(Username username) {
        return accounts.stream().filter(account -> account.username().equals(username)).findFirst();
    }

    @Override
    public Optional<Account> findById(AccountId id) {
        return accounts.stream().filter(account -> account.id().equals(id)).findFirst();
    }

    @Override
    public Optional<Account> findByNickname(String nickname) {
        return accounts.stream().filter(account -> account.nickname().equalsIgnoreCase(nickname)).findFirst();
    }

    @Override
    public long count() {
        return accounts.size();
    }

    @Override
    public Account add(AccountDraft draft) {
        Account account = draft.withId(new AccountId(accounts.size() + 1L));
        accounts.add(account);
        return account;
    }

    @Override
    public void updateGameMasterLevel(AccountId id, int gameMasterLevel) {
        findById(id).ifPresent(account -> replace(new Account(account.id(), account.username(),
                account.passwordHash(), account.nickname(), account.secretChallenge(), gameMasterLevel,
                account.banned())));
    }

    @Override
    public List<Account> findAll() {
        return List.copyOf(accounts);
    }

    @Override
    public void updatePasswordHash(AccountId id, PasswordHash passwordHash) {
        findById(id).ifPresent(account -> replace(new Account(account.id(), account.username(), passwordHash,
                account.nickname(), account.secretChallenge(), account.gameMasterLevel(), account.banned())));
    }

    @Override
    public void updateSecretChallenge(AccountId id, SecretChallenge secretChallenge) {
        findById(id).ifPresent(account -> replace(new Account(account.id(), account.username(),
                account.passwordHash(), account.nickname(), secretChallenge, account.gameMasterLevel(),
                account.banned())));
    }

    @Override
    public void updateBanned(AccountId id, boolean banned) {
        findById(id).ifPresent(account -> replace(new Account(account.id(), account.username(),
                account.passwordHash(), account.nickname(), account.secretChallenge(), account.gameMasterLevel(),
                banned)));
    }

    public void replace(Account account) {
        accounts.replaceAll(existing -> existing.id().equals(account.id()) ? account : existing);
    }
}
