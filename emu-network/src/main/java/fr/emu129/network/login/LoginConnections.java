package fr.emu129.network.login;

import java.util.Objects;

import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.domain.account.AccountId;
import fr.emu129.network.account.ConnectionRegistry;
import fr.emu129.network.transport.MessageSink;

/**
 * Vu du serveur de connexion : un compte ne joue que d'un endroit à la fois. Il ferme lui-même ses propres
 * connexions, et demande au serveur de jeu de fermer la sienne.
 */
public final class LoginConnections implements AccountDisconnector {

    private final ConnectionRegistry logins = new ConnectionRegistry("login");
    private final GameServerLink gameServer;

    public LoginConnections(GameServerLink gameServer) {
        this.gameServer = Objects.requireNonNull(gameServer, "gameServer");
    }

    /**
     * Ferme les autres connexions du compte (connexion comme jeu), sans enregistrer la nouvelle.
     * Renvoie {@code true} si au moins une connexion a été fermée.
     */
    boolean disconnectOthers(AccountId accountId, MessageSink newcomer) {
        boolean closedGame = gameServer.online() && gameServer.disconnect(accountId);
        boolean closedLogin = logins.disconnectOther(accountId, newcomer);
        return closedGame || closedLogin;
    }

    /** Ferme toutes les connexions du compte, par exemple quand il vient d'être banni depuis le site. */
    @Override
    public void disconnect(AccountId accountId) {
        gameServer.disconnect(accountId);
        logins.disconnect(accountId);
    }

    void opened(AccountId accountId, MessageSink sink) {
        logins.opened(accountId, sink);
    }

    void closed(AccountId accountId, MessageSink sink) {
        logins.closed(accountId, sink);
    }
}
