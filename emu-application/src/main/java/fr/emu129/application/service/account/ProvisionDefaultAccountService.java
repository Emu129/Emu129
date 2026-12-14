package fr.emu129.application.service.account;

import java.util.Objects;

import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.application.port.in.account.ProvisionDefaultAccountUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;

public final class ProvisionDefaultAccountService implements ProvisionDefaultAccountUseCase {

    private final AccountRepository accounts;
    private final PasswordHasher passwordHasher;

    public ProvisionDefaultAccountService(AccountRepository accounts, PasswordHasher passwordHasher) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    }

    @Override
    public synchronized boolean provisionIfEmpty(NewAccountCommand command) {
        if (accounts.count() > 0) {
            return false;
        }
        accounts.add(new AccountDraft(
                new Username(command.username()),
                passwordHasher.hash(command.plainPassword()),
                command.nickname(),
                new SecretChallenge(command.secretQuestion(), command.secretAnswer()),
                command.gameMasterLevel()));
        return true;
    }

    @Override
    public synchronized boolean applyGameMasterLevel(String username, int gameMasterLevel) {
        return accounts.findByUsername(new Username(username))
                .filter(account -> account.gameMasterLevel() != gameMasterLevel)
                .map(account -> {
                    accounts.updateGameMasterLevel(account.id(), gameMasterLevel);
                    return true;
                })
                .orElse(false);
    }
}
