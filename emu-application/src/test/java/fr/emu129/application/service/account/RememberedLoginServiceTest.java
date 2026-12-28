package fr.emu129.application.service.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryRememberedLoginStore;
import fr.emu129.application.fake.PlainPasswordHasher;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.application.port.in.account.RememberedLoginUseCase.PlayAccess;
import fr.emu129.application.port.out.LoginToken;
import fr.emu129.application.port.out.LoginTokenStore;
import fr.emu129.domain.account.AccountId;

class RememberedLoginServiceTest {

    private static final AccountId ADMIN = new AccountId(1);

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryRememberedLoginStore logins = new InMemoryRememberedLoginStore();
    private final TestClock clock = new TestClock();
    private final LoginTokenService loginTokens =
            new LoginTokenService(new MapTokenStore(), accounts, new RecordingEventPublisher(), logins, clock);
    private final RememberedLoginService service =
            new RememberedLoginService(loginTokens, logins, accounts, clock);

    @BeforeEach
    void provisionAccount() {
        new ProvisionDefaultAccountService(accounts, new PlainPasswordHasher())
                .provisionIfEmpty(new NewAccountCommand("Admin", "secret", "Admin", "Q", "A", 0));
    }

    private String remember() {
        String token = loginTokens.issueLoginToken(ADMIN).value();
        return service.remember("Admin", token).orElseThrow().key();
    }

    @Test
    void theKeyGivesANewPlayTokenEachTime() {
        String key = remember();
        PlayAccess first = service.play(key).orElseThrow();
        PlayAccess second = service.play(key).orElseThrow();
        assertThat(first.token()).isNotEqualTo(second.token());
        assertThat(loginTokens.authenticateWithToken(second.username().value(), second.token().value()))
                .isInstanceOf(AuthenticationResult.Authenticated.class);
    }

    @Test
    void aTokenKeptByTheGameNeitherGivesAKeyNorServesAsOne() {
        String token = loginTokens.issueLoginToken(ADMIN).value();
        loginTokens.keepForReconnection(ADMIN, token);
        assertThat(service.remember("Admin", token)).isEmpty();
        assertThat(service.play(token)).isEmpty();
        assertThat(service.play("game-" + token)).isEmpty();
        assertThat(loginTokens.authenticateGame("Admin", token))
                .isInstanceOf(AuthenticationResult.Authenticated.class);
    }

    @Test
    void aPlayTokenGivesOnlyOneKey() {
        String token = loginTokens.issueLoginToken(ADMIN).value();
        assertThat(service.remember("other", token)).isEmpty();
        assertThat(service.remember("admin", token)).isPresent();
        assertThat(service.remember("admin", token)).isEmpty();
        assertThat(service.remember(null, null)).isEmpty();
    }

    @Test
    void theKeyExpiresOnlyWhenItIsNotUsed() {
        String key = remember();
        clock.advance(Duration.ofDays(80));
        assertThat(service.play(key)).isPresent();
        clock.advance(Duration.ofDays(80));
        assertThat(service.play(key)).isPresent();
        clock.advance(Duration.ofDays(90));
        assertThat(service.play(key)).isEmpty();
    }

    @Test
    void aForgottenOrUnknownKeyIsRefused() {
        String key = remember();
        assertThat(service.play("unknown")).isEmpty();
        service.forget(key);
        assertThat(service.play(key)).isEmpty();
        assertThat(logins.isEmpty()).isTrue();
    }

    @Test
    void aBannedAccountLosesItsKey() {
        String key = remember();
        accounts.updateBanned(ADMIN, true);
        assertThat(service.play(key)).isEmpty();
        accounts.updateBanned(ADMIN, false);
        assertThat(service.play(key)).isEmpty();
    }

    private static final class MapTokenStore implements LoginTokenStore {

        private final Map<LoginToken, AccountId> tokens = new HashMap<>();
        private int issued;

        @Override
        public LoginToken issue(AccountId accountId) {
            LoginToken token = new LoginToken("~t" + ++issued);
            tokens.put(token, accountId);
            return token;
        }

        @Override
        public Optional<AccountId> find(LoginToken token) {
            return Optional.ofNullable(tokens.get(token));
        }

        @Override
        public void consume(LoginToken token) {
            tokens.remove(token);
        }
    }
}
