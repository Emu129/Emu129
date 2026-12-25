package fr.emu129.application.service.account;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryRememberedLoginStore;
import fr.emu129.application.fake.PlainPasswordHasher;
import fr.emu129.application.port.in.account.AccountSummary;
import fr.emu129.application.port.in.account.AccountUpdateResult;
import fr.emu129.application.port.in.account.CreateAccountResult;
import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.Progress;

class AdministerAccountsServiceTest {

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryRememberedLoginStore rememberedLogins = new InMemoryRememberedLoginStore();
    private final PlainPasswordHasher hasher = new PlainPasswordHasher();
    private final List<AccountId> disconnected = new ArrayList<>();
    private final AdministerAccountsService service =
            new AdministerAccountsService(accounts, characters, hasher, disconnected::add, rememberedLogins);

    private Account admin;

    @BeforeEach
    void provisionAdmin() {
        admin = ((CreateAccountResult.Created) service.create(
                new NewAccountCommand("admin", "admin", "Admin", "", "", 1))).account();
    }

    @Test
    void createsAnAccountWithAHashedPassword() {
        CreateAccountResult result = service.create(new NewAccountCommand("Bob", "secret", "Bobby", "Q ?", "R", 0));

        assertThat(result).isInstanceOf(CreateAccountResult.Created.class);
        Account bob = accounts.findByUsername(new Username("bob")).orElseThrow();
        assertThat(hasher.matches("secret", bob.passwordHash())).isTrue();
        assertThat(bob.nickname()).isEqualTo("Bobby");
        assertThat(bob.secretChallenge().question()).isEqualTo("Q ?");
        assertThat(bob.isGameMaster()).isFalse();
    }

    @Test
    void refusesInvalidOrDuplicateAccounts() {
        assertThat(service.create(new NewAccountCommand("bad name", "secret", "Bobby", "", "", 0)))
                .isInstanceOf(CreateAccountResult.InvalidUsername.class);
        assertThat(service.create(new NewAccountCommand("ADMIN", "secret", "Bobby", "", "", 0)))
                .isInstanceOf(CreateAccountResult.UsernameTaken.class);
        assertThat(service.create(new NewAccountCommand("bob", "abc", "Bobby", "", "", 0)))
                .isInstanceOf(CreateAccountResult.InvalidPassword.class);
        assertThat(service.create(new NewAccountCommand("bob", "secret", "1x", "", "", 0)))
                .isInstanceOf(CreateAccountResult.InvalidNickname.class);
        assertThat(service.create(new NewAccountCommand("bob", "secret", "admin", "", "", 0)))
                .isInstanceOf(CreateAccountResult.NicknameTaken.class);
        assertThat(service.create(new NewAccountCommand("bob", "secret", "Bobby", "", "", 11)))
                .isInstanceOf(CreateAccountResult.InvalidGameMasterLevel.class);
        assertThat(accounts.count()).isEqualTo(1);
    }

    @Test
    void listsAccountsWithTheirCharacterCount() {
        characters.add(new CharacterDraft(admin.id(), new CharacterName("Gardien"), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311)));

        assertThat(service.list()).extracting(AccountSummary::characterCount).containsExactly(1);
    }

    @Test
    void banningDisconnectsTheAccountButNeverOneself() {
        Account bob = created("bob");

        rememberedLogins.add(bob.id(), "hash", Instant.MAX);
        assertThat(service.setBanned(admin.id(), bob.id(), true)).isInstanceOf(AccountUpdateResult.Updated.class);
        assertThat(rememberedLogins.isEmpty()).isTrue();
        assertThat(accounts.findById(bob.id()).orElseThrow().banned()).isTrue();
        assertThat(disconnected).containsExactly(bob.id());

        assertThat(service.setBanned(admin.id(), bob.id(), false)).isInstanceOf(AccountUpdateResult.Updated.class);
        assertThat(accounts.findById(bob.id()).orElseThrow().banned()).isFalse();

        assertThat(service.setBanned(admin.id(), admin.id(), true))
                .isInstanceOf(AccountUpdateResult.NotAllowedOnSelf.class);
        assertThat(service.setBanned(admin.id(), new AccountId(99), true))
                .isInstanceOf(AccountUpdateResult.AccountNotFound.class);
    }

    @Test
    void changesGameMasterLevelsButAGameMasterKeepsTheirOwn() {
        Account bob = created("bob");

        assertThat(service.setGameMasterLevel(admin.id(), bob.id(), 1)).isInstanceOf(AccountUpdateResult.Updated.class);
        assertThat(accounts.findById(bob.id()).orElseThrow().isGameMaster()).isTrue();
        assertThat(service.setGameMasterLevel(admin.id(), admin.id(), 0))
                .isInstanceOf(AccountUpdateResult.NotAllowedOnSelf.class);
        assertThat(service.setGameMasterLevel(admin.id(), bob.id(), -1))
                .isInstanceOf(AccountUpdateResult.InvalidGameMasterLevel.class);
    }

    @Test
    void resetsAPassword() {
        Account bob = created("bob");

        rememberedLogins.add(bob.id(), "hash", Instant.MAX);
        assertThat(service.resetPassword(bob.id(), "nouveau")).isInstanceOf(AccountUpdateResult.Updated.class);
        assertThat(rememberedLogins.isEmpty()).isTrue();
        assertThat(hasher.matches("nouveau", accounts.findById(bob.id()).orElseThrow().passwordHash())).isTrue();
        assertThat(service.resetPassword(bob.id(), "")).isInstanceOf(AccountUpdateResult.InvalidPassword.class);
    }

    private Account created(String username) {
        return ((CreateAccountResult.Created) service.create(
                new NewAccountCommand(username, "secret", "Pseudo" + username, "", "", 0))).account();
    }
}
