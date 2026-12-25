package fr.emu129.application.service.account;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.AccountOverview;
import fr.emu129.application.port.in.account.AccountUpdateResult;
import fr.emu129.application.port.in.account.CharacterSummary;
import fr.emu129.application.port.in.account.ManageOwnAccountUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.SecretChallenge;

public final class ManageOwnAccountService implements ManageOwnAccountUseCase {

    private final AccountRepository accounts;
    private final CharacterRepository characters;
    private final PasswordHasher passwordHasher;
    private final RememberedLoginStore rememberedLogins;

    public ManageOwnAccountService(AccountRepository accounts, CharacterRepository characters,
                                   PasswordHasher passwordHasher, RememberedLoginStore rememberedLogins) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.rememberedLogins = Objects.requireNonNull(rememberedLogins, "rememberedLogins");
    }

    @Override
    public Optional<AccountOverview> overview(AccountId accountId) {
        return accounts.findById(accountId).map(account -> new AccountOverview(account,
                characters.findByAccount(accountId).stream()
                        .map(character -> new CharacterSummary(character.name().value(), character.breed().id(),
                                character.level().value()))
                        .toList()));
    }

    @Override
    public AccountUpdateResult changePassword(AccountId accountId, String currentPassword, String newPassword) {
        Optional<Account> account = accounts.findById(accountId);
        if (account.isEmpty()) {
            return new AccountUpdateResult.AccountNotFound();
        }
        if (!passwordHasher.matches(currentPassword, account.get().passwordHash())) {
            return new AccountUpdateResult.WrongPassword();
        }
        if (!AccountRules.isValidPassword(newPassword)) {
            return new AccountUpdateResult.InvalidPassword();
        }
        accounts.updatePasswordHash(accountId, passwordHasher.hash(newPassword));
        rememberedLogins.removeAll(accountId);
        return new AccountUpdateResult.Updated();
    }

    @Override
    public AccountUpdateResult changeSecretChallenge(AccountId accountId, String currentPassword, String question,
                                                     String answer) {
        Optional<Account> account = accounts.findById(accountId);
        if (account.isEmpty()) {
            return new AccountUpdateResult.AccountNotFound();
        }
        if (!passwordHasher.matches(currentPassword, account.get().passwordHash())) {
            return new AccountUpdateResult.WrongPassword();
        }
        accounts.updateSecretChallenge(accountId, new SecretChallenge(AccountRules.truncateSecret(question),
                AccountRules.truncateSecret(answer)));
        return new AccountUpdateResult.Updated();
    }
}
