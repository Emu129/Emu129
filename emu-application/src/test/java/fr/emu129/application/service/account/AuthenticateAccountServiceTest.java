package fr.emu129.application.service.account;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.PlainPasswordHasher;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;

class AuthenticateAccountServiceTest {

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final PlainPasswordHasher hasher = new PlainPasswordHasher();
    private final AuthenticateAccountService service =
            new AuthenticateAccountService(accounts, hasher, new RecordingEventPublisher());

    @BeforeEach
    void provisionAccount() {
        new ProvisionDefaultAccountService(accounts, hasher)
                .provisionIfEmpty(new NewAccountCommand("Admin", "secret", "Admin", "Q", "A", 0));
    }

    @Test
    void acceptsCorrectCredentialsCaseInsensitively() {
        assertThat(service.authenticate("ADMIN", "secret")).isInstanceOf(AuthenticationResult.Authenticated.class);
    }

    @Test
    void rejectsWrongPasswordOrUnknownOrMalformedUser() {
        assertThat(service.authenticate("admin", "nope")).isInstanceOf(AuthenticationResult.InvalidCredentials.class);
        assertThat(service.authenticate("ghost", "secret")).isInstanceOf(AuthenticationResult.InvalidCredentials.class);
        assertThat(service.authenticate("bad name!", "secret")).isInstanceOf(AuthenticationResult.InvalidCredentials.class);
    }

    @Test
    void bannedAccountIsRefused() {
        Account admin = accounts.findById(new AccountId(1)).orElseThrow();
        accounts.replace(new Account(admin.id(), admin.username(), admin.passwordHash(), admin.nickname(),
                admin.secretChallenge(), admin.gameMasterLevel(), true));
        assertThat(service.authenticate("admin", "secret")).isInstanceOf(AuthenticationResult.Banned.class);
    }

    @Test
    void provisioningHappensOnlyOnce() {
        assertThat(new ProvisionDefaultAccountService(accounts, hasher)
                .provisionIfEmpty(new NewAccountCommand("other", "x", "Other", "", "", 0))).isFalse();
        assertThat(accounts.count()).isEqualTo(1);
    }
}
