package fr.emu129.application.service.account;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.in.account.RememberedLoginUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.domain.account.Account;

public final class RememberedLoginService implements RememberedLoginUseCase {

    static final Duration IDLE_TIMEOUT = Duration.ofDays(90);

    private static final int KEY_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final LoginTokenUseCase loginTokens;
    private final RememberedLoginStore logins;
    private final AccountRepository accounts;
    private final Clock clock;

    public RememberedLoginService(LoginTokenUseCase loginTokens, RememberedLoginStore logins,
                                  AccountRepository accounts, Clock clock) {
        this.loginTokens = Objects.requireNonNull(loginTokens, "loginTokens");
        this.logins = Objects.requireNonNull(logins, "logins");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<RememberedLogin> remember(String username, String loginToken) {
        if (!(loginTokens.authenticateWithToken(username, loginToken)
                instanceof AuthenticationResult.Authenticated authenticated)) {
            return Optional.empty();
        }
        loginTokens.consumeLoginToken(loginToken);
        Instant now = clock.instant();
        logins.removeExpired(now);
        String key = randomKey();
        logins.add(authenticated.account().id(), hash(key), now.plus(IDLE_TIMEOUT));
        return Optional.of(new RememberedLogin(authenticated.account().username(), key));
    }

    @Override
    public Optional<PlayAccess> play(String key) {
        String hash = hash(key);
        Instant now = clock.instant();
        Optional<Account> account = logins.find(hash, now).flatMap(accounts::findById);
        if (account.isEmpty() || account.get().banned()) {
            logins.remove(hash);
            return Optional.empty();
        }
        logins.extend(hash, now.plus(IDLE_TIMEOUT));
        return Optional.of(new PlayAccess(account.get().username(),
                loginTokens.issueLoginToken(account.get().id())));
    }

    @Override
    public void forget(String key) {
        logins.remove(hash(key));
    }

    private String randomKey() {
        byte[] bytes = new byte[KEY_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // SHA-256 suffit : la clé est tirée au hasard sur 256 bits, on ne peut pas la deviner comme un mot de passe
    private static String hash(String key) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
