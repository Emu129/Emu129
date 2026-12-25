package fr.emu129.application.service.account;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.AccountSummary;
import fr.emu129.application.port.in.account.AccountUpdateResult;
import fr.emu129.application.port.in.account.AdministerAccountsUseCase;
import fr.emu129.application.port.in.account.CreateAccountResult;
import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;

public final class AdministerAccountsService implements AdministerAccountsUseCase {

    /** Niveau de maître du jeu le plus haut qu'on peut donner depuis le site. */
    public static final int MAX_GAME_MASTER_LEVEL = 10;

    private final AccountRepository accounts;
    private final CharacterRepository characters;
    private final PasswordHasher passwordHasher;
    private final AccountDisconnector disconnector;
    private final RememberedLoginStore rememberedLogins;

    public AdministerAccountsService(AccountRepository accounts, CharacterRepository characters,
                                     PasswordHasher passwordHasher, AccountDisconnector disconnector,
                                     RememberedLoginStore rememberedLogins) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.disconnector = Objects.requireNonNull(disconnector, "disconnector");
        this.rememberedLogins = Objects.requireNonNull(rememberedLogins, "rememberedLogins");
    }

    @Override
    public List<AccountSummary> list() {
        return accounts.findAll().stream()
                .map(account -> new AccountSummary(account, characters.countByAccount(account.id())))
                .toList();
    }

    @Override
    public synchronized CreateAccountResult create(NewAccountCommand command) {
        Optional<Username> username = parseUsername(command.username());
        if (username.isEmpty()) {
            return new CreateAccountResult.InvalidUsername();
        }
        if (accounts.findByUsername(username.get()).isPresent()) {
            return new CreateAccountResult.UsernameTaken();
        }
        if (!AccountRules.isValidPassword(command.plainPassword())) {
            return new CreateAccountResult.InvalidPassword();
        }
        String nickname = command.nickname() == null ? "" : command.nickname().trim();
        if (!AccountRules.isValidNickname(nickname)) {
            return new CreateAccountResult.InvalidNickname();
        }
        if (accounts.findByNickname(nickname).isPresent()) {
            return new CreateAccountResult.NicknameTaken();
        }
        if (!isValidLevel(command.gameMasterLevel())) {
            return new CreateAccountResult.InvalidGameMasterLevel();
        }
        Account created = accounts.add(new AccountDraft(username.get(), passwordHasher.hash(command.plainPassword()),
                nickname, new SecretChallenge(AccountRules.truncateSecret(command.secretQuestion()),
                        AccountRules.truncateSecret(command.secretAnswer())),
                command.gameMasterLevel()));
        return new CreateAccountResult.Created(created);
    }

    @Override
    public AccountUpdateResult resetPassword(AccountId target, String newPassword) {
        if (accounts.findById(target).isEmpty()) {
            return new AccountUpdateResult.AccountNotFound();
        }
        if (!AccountRules.isValidPassword(newPassword)) {
            return new AccountUpdateResult.InvalidPassword();
        }
        accounts.updatePasswordHash(target, passwordHasher.hash(newPassword));
        rememberedLogins.removeAll(target);
        return new AccountUpdateResult.Updated();
    }

    @Override
    public AccountUpdateResult setBanned(AccountId actor, AccountId target, boolean banned) {
        if (accounts.findById(target).isEmpty()) {
            return new AccountUpdateResult.AccountNotFound();
        }
        if (banned && actor.equals(target)) {
            return new AccountUpdateResult.NotAllowedOnSelf();
        }
        accounts.updateBanned(target, banned);
        if (banned) {
            rememberedLogins.removeAll(target);
            disconnector.disconnect(target);
        }
        return new AccountUpdateResult.Updated();
    }

    @Override
    public AccountUpdateResult setGameMasterLevel(AccountId actor, AccountId target, int gameMasterLevel) {
        if (accounts.findById(target).isEmpty()) {
            return new AccountUpdateResult.AccountNotFound();
        }
        if (!isValidLevel(gameMasterLevel)) {
            return new AccountUpdateResult.InvalidGameMasterLevel();
        }
        if (actor.equals(target) && gameMasterLevel == 0) {
            return new AccountUpdateResult.NotAllowedOnSelf();
        }
        accounts.updateGameMasterLevel(target, gameMasterLevel);
        return new AccountUpdateResult.Updated();
    }

    private static boolean isValidLevel(int gameMasterLevel) {
        return gameMasterLevel >= 0 && gameMasterLevel <= MAX_GAME_MASTER_LEVEL;
    }

    private static Optional<Username> parseUsername(String raw) {
        try {
            return Optional.of(new Username(raw));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }
}
