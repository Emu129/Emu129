package fr.emu129.network.account;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.domain.account.AccountId;
import fr.emu129.network.transport.MessageSink;

/**
 * Les connexions ouvertes de chaque compte, partagées entre le serveur de connexion et le serveur de jeu.
 * Un compte n'a qu'une connexion de chaque sorte : quand une nouvelle arrive, l'ancienne est fermée,
 * et sa fermeture déclenche la sortie de jeu habituelle (sauvegarde, combat, échange, groupe).
 * Appelée depuis les fils de Netty, donc sans verrou global.
 */
public final class AccountConnections implements AccountDisconnector {

    private static final Logger LOGGER = LoggerFactory.getLogger(AccountConnections.class);

    private final ConcurrentMap<AccountId, MessageSink> logins = new ConcurrentHashMap<>();
    private final ConcurrentMap<AccountId, MessageSink> games = new ConcurrentHashMap<>();

    /**
     * Ferme les autres connexions du compte (connexion comme jeu), sans enregistrer la nouvelle.
     * Renvoie {@code true} si au moins une connexion a été fermée.
     */
    public boolean disconnectOthers(AccountId accountId, MessageSink newcomer) {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(newcomer, "newcomer");
        boolean closedGame = closeOther(games, accountId, newcomer, "game");
        boolean closedLogin = closeOther(logins, accountId, newcomer, "login");
        return closedGame || closedLogin;
    }

    /** Ferme toutes les connexions du compte, par exemple quand il vient d'être banni depuis le site. */
    @Override
    public void disconnect(AccountId accountId) {
        Objects.requireNonNull(accountId, "accountId");
        MessageSink game = games.remove(accountId);
        MessageSink login = logins.remove(accountId);
        if (game != null) {
            LOGGER.info("Account {} disconnected from the game by an administrator", accountId.value());
            game.close();
        }
        if (login != null) {
            login.close();
        }
    }

    /** Enregistre la connexion au serveur de connexion du compte. */
    public void loggedIn(AccountId accountId, MessageSink sink) {
        replace(logins, accountId, sink, "login");
    }

    /** Enregistre la connexion au serveur de jeu du compte, et ferme la précédente s'il y en avait une. */
    public void enteredGame(AccountId accountId, MessageSink sink) {
        replace(games, accountId, sink, "game");
    }

    /** Oublie cette connexion, si c'est bien encore celle du compte. */
    public void loginClosed(AccountId accountId, MessageSink sink) {
        logins.remove(accountId, sink);
    }

    /** Oublie cette connexion, si c'est bien encore celle du compte. */
    public void gameClosed(AccountId accountId, MessageSink sink) {
        games.remove(accountId, sink);
    }

    private static void replace(ConcurrentMap<AccountId, MessageSink> connections, AccountId accountId,
                                MessageSink sink, String kind) {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(sink, "sink");
        MessageSink previous = connections.put(accountId, sink);
        if (previous != null && previous != sink) {
            LOGGER.info("Account {} opened a new {} connection from {}, closing the one from {}",
                    accountId.value(), kind, sink.remoteAddress(), previous.remoteAddress());
            previous.close();
        }
    }

    private static boolean closeOther(ConcurrentMap<AccountId, MessageSink> connections, AccountId accountId,
                                      MessageSink newcomer, String kind) {
        MessageSink existing = connections.get(accountId);
        if (existing == null || existing == newcomer || !connections.remove(accountId, existing)) {
            return false;
        }
        LOGGER.info("Account {} logging in from {}, closing its {} connection from {}",
                accountId.value(), newcomer.remoteAddress(), kind, existing.remoteAddress());
        existing.close();
        return true;
    }
}
