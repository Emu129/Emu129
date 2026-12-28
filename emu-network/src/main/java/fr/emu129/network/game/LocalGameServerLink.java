package fr.emu129.network.game;

import java.util.Objects;
import java.util.function.IntSupplier;

import fr.emu129.application.port.in.character.CountCharactersUseCase;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.domain.account.AccountId;
import fr.emu129.network.account.ConnectionRegistry;

/** Le serveur de jeu répond directement au serveur de connexion : les deux sont dans le même processus. */
public final class LocalGameServerLink implements GameServerLink {

    private final IntSupplier port;
    private final CountCharactersUseCase characters;
    private final ConnectionRegistry connections;

    public LocalGameServerLink(IntSupplier port, CountCharactersUseCase characters, ConnectionRegistry connections) {
        this.port = Objects.requireNonNull(port, "port");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public int port() {
        return port.getAsInt();
    }

    @Override
    public int countCharacters(AccountId accountId) {
        return characters.countCharacters(accountId);
    }

    @Override
    public boolean disconnect(AccountId accountId) {
        return connections.disconnect(accountId);
    }
}
