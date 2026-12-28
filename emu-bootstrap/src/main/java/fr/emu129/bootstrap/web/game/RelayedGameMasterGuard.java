package fr.emu129.bootstrap.web.game;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import java.util.function.Function;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Primary;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.bootstrap.web.GameMasterGuard;
import fr.emu129.bootstrap.web.RelayHeaders;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Les droits du maître du jeu quand le site passe par le serveur de connexion d'un autre processus : celui-ci garde
 * les sessions et annonce le compte connecté. Le compte est relu ici, donc un maître du jeu banni ou déchu est refusé.
 */
@Component
@Primary
@ConditionalOnExpression("${emu.game.link-port:0} > 0")
class RelayedGameMasterGuard implements GameMasterGuard {

    private final AccountRepository accounts;
    private final byte[] secret;

    RelayedGameMasterGuard(AccountRepository accounts, EmuProperties properties) {
        this.accounts = accounts;
        this.secret = properties.network().linkSecret().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public ResponseEntity<Object> guarded(HttpServletRequest request,
                                          Function<Account, ResponseEntity<Object>> action) {
        Optional<Account> account = announced(request).flatMap(accounts::findById)
                .filter(found -> !found.banned());
        if (account.isEmpty()) {
            return ApiErrors.unauthorized();
        }
        return account.get().isGameMaster() ? action.apply(account.get()) : ApiErrors.forbidden();
    }

    private Optional<AccountId> announced(HttpServletRequest request) {
        String given = request.getHeader(RelayHeaders.SECRET);
        String account = request.getHeader(RelayHeaders.ACCOUNT);
        if (given == null || account == null
                || !MessageDigest.isEqual(secret, given.getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }
        return Optional.of(new AccountId(Long.parseLong(account)));
    }
}
