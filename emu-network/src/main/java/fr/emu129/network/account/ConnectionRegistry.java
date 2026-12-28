package fr.emu129.network.account;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.domain.account.AccountId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ServerMessage;

/**
 * La connexion ouverte de chaque compte à un serveur (connexion ou jeu). Chaque serveur a son propre registre.
 * Un compte n'y a qu'une connexion : quand une nouvelle arrive, l'ancienne est fermée, et sa fermeture déclenche
 * la sortie habituelle. Appelé depuis les fils de Netty, donc sans verrou global.
 */
public final class ConnectionRegistry {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConnectionRegistry.class);

    private final String serverName;
    private final ConcurrentMap<AccountId, MessageSink> connections = new ConcurrentHashMap<>();

    /** @param serverName nom du serveur dans les journaux */
    public ConnectionRegistry(String serverName) {
        this.serverName = Objects.requireNonNull(serverName, "serverName");
    }

    /** Enregistre la connexion du compte, et ferme la précédente s'il y en avait une. */
    public void opened(AccountId accountId, MessageSink sink) {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(sink, "sink");
        MessageSink previous = connections.put(accountId, sink);
        if (previous != null && previous != sink) {
            LOGGER.info("Account {} opened a new {} connection from {}, closing the one from {}",
                    accountId.value(), serverName, sink.remoteAddress(), previous.remoteAddress());
            previous.close();
        }
    }

    /** Envoie ce message à tous les comptes connectés. */
    public void broadcast(ServerMessage message) {
        connections.values().forEach(sink -> sink.send(message));
    }

    /** La même chose, sauf à cette connexion. */
    public void broadcastToOthers(ServerMessage message, MessageSink except) {
        connections.values().stream().filter(sink -> sink != except).forEach(sink -> sink.send(message));
    }

    /** Oublie cette connexion, si c'est bien encore celle du compte. */
    public void closed(AccountId accountId, MessageSink sink) {
        connections.remove(accountId, sink);
    }

    /** Ferme la connexion du compte. Renvoie {@code true} s'il en avait une. */
    public boolean disconnect(AccountId accountId) {
        Objects.requireNonNull(accountId, "accountId");
        return close(accountId, connections.get(accountId));
    }

    /** Ferme la connexion du compte, sauf si c'est celle-ci. Renvoie {@code true} si une autre a été fermée. */
    public boolean disconnectOther(AccountId accountId, MessageSink newcomer) {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(newcomer, "newcomer");
        MessageSink existing = connections.get(accountId);
        return existing != newcomer && close(accountId, existing);
    }

    private boolean close(AccountId accountId, MessageSink existing) {
        if (existing == null || !connections.remove(accountId, existing)) {
            return false;
        }
        LOGGER.info("Closing the {} connection of account {} from {}", serverName, accountId.value(),
                existing.remoteAddress());
        existing.close();
        return true;
    }
}
