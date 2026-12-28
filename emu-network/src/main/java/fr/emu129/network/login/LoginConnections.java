package fr.emu129.network.login;

import java.util.Objects;

import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.application.port.out.GameServers;
import fr.emu129.domain.account.AccountId;
import fr.emu129.network.account.ConnectionRegistry;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.LoginResponse;

/**
 * Vu du serveur de connexion : un compte ne joue que d'un endroit à la fois. Il ferme lui-même ses propres
 * connexions, et demande aux serveurs de jeu de fermer les leurs.
 */
public final class LoginConnections implements AccountDisconnector {

    private final ConnectionRegistry logins = new ConnectionRegistry("login");
    private final GameServers gameServers;
    /** Le dernier état des serveurs que voient tous ceux qui sont devant la liste. */
    private LoginResponse.ServerList shown;

    public LoginConnections(GameServers gameServers) {
        this.gameServers = Objects.requireNonNull(gameServers, "gameServers");
    }

    /**
     * Ferme les autres connexions du compte (connexion comme jeu), sans enregistrer la nouvelle.
     * Renvoie {@code true} si au moins une connexion a été fermée.
     */
    boolean disconnectOthers(AccountId accountId, MessageSink newcomer) {
        boolean closedGame = gameServers.disconnectWhereOnline(accountId);
        boolean closedLogin = logins.disconnectOther(accountId, newcomer);
        return closedGame || closedLogin;
    }

    /** Ferme toutes les connexions du compte, par exemple quand il vient d'être banni depuis le site. */
    @Override
    public void disconnect(AccountId accountId) {
        gameServers.disconnect(accountId);
        logins.disconnect(accountId);
    }

    void opened(AccountId accountId, MessageSink sink) {
        logins.opened(accountId, sink);
    }

    /** Envoie la liste à ce joueur, et aux autres si elle a changé depuis la leur. */
    synchronized void showServers(LoginResponse.ServerList servers, MessageSink newcomer) {
        if (!servers.equals(shown)) {
            logins.broadcastToOthers(servers, newcomer);
            shown = servers;
        }
        newcomer.send(servers);
    }

    /** Envoie la liste à tous ceux qui choisissent leur serveur, si elle a changé. */
    synchronized void refreshServers(LoginResponse.ServerList servers) {
        if (!servers.equals(shown)) {
            logins.broadcast(servers);
            shown = servers;
        }
    }

    void closed(AccountId accountId, MessageSink sink) {
        logins.closed(accountId, sink);
    }
}
