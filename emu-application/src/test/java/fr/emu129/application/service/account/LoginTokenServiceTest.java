package fr.emu129.application.service.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.PlainPasswordHasher;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.application.port.out.LoginToken;
import fr.emu129.application.port.out.LoginTokenStore;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;

class LoginTokenServiceTest {

    private static final AccountId ADMIN = new AccountId(1);

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final MapTokenStore tokens = new MapTokenStore();
    private final LoginTokenService service = new LoginTokenService(tokens, accounts, new RecordingEventPublisher());

    @BeforeEach
    void provisionAccount() {
        new ProvisionDefaultAccountService(accounts, new PlainPasswordHasher())
                .provisionIfEmpty(new NewAccountCommand("Admin", "secret", "Admin", "Q", "A", 0));
    }

    @Test
    void theTokenAuthenticatesItsOwnAccountUntilConsumed() {
        String token = service.issueLoginToken(ADMIN).value();
        assertThat(service.authenticateWithToken("ADMIN", token))
                .isInstanceOf(AuthenticationResult.Authenticated.class);
        assertThat(service.authenticateWithToken("admin", token))
                .isInstanceOf(AuthenticationResult.Authenticated.class);
        service.consumeLoginToken(token);
        assertThat(service.authenticateWithToken("admin", token))
                .isInstanceOf(AuthenticationResult.InvalidCredentials.class);
    }

    @Test
    void theTokenIsRefusedForAnotherAccountOrWhenUnknown() {
        String token = service.issueLoginToken(ADMIN).value();
        assertThat(service.authenticateWithToken("other", token))
                .isInstanceOf(AuthenticationResult.InvalidCredentials.class);
        assertThat(service.authenticateWithToken("admin", "~unknown"))
                .isInstanceOf(AuthenticationResult.InvalidCredentials.class);
        assertThat(service.authenticateWithToken("admin", "secret"))
                .isInstanceOf(AuthenticationResult.InvalidCredentials.class);
    }

    @Test
    void aBannedAccountIsRefused() {
        String token = service.issueLoginToken(ADMIN).value();
        Account admin = accounts.findById(ADMIN).orElseThrow();
        accounts.replace(new Account(admin.id(), admin.username(), admin.passwordHash(), admin.nickname(),
                admin.secretChallenge(), admin.gameMasterLevel(), true));
        assertThat(service.authenticateWithToken("admin", token)).isInstanceOf(AuthenticationResult.Banned.class);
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
