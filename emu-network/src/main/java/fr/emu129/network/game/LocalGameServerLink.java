package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.character.SummarizeCharactersUseCase;
import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.application.port.out.GameAdmission;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameTicketIssuer;
import fr.emu129.domain.account.AccountId;
import fr.emu129.network.account.ConnectionRegistry;
import fr.emu129.network.transport.TcpServer;

/** Ce que répond un serveur de jeu dans son propre processus. */
public final class LocalGameServerLink implements GameServerLink {

    private final TcpServer server;
    private final GameTicketIssuer tickets;
    private final SummarizeCharactersUseCase characters;
    private final ConnectionRegistry connections;

    public LocalGameServerLink(TcpServer server, GameTicketIssuer tickets, SummarizeCharactersUseCase characters,
                               ConnectionRegistry connections) {
        this.server = Objects.requireNonNull(server, "server");
        this.tickets = Objects.requireNonNull(tickets, "tickets");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public boolean online() {
        return server.isRunning();
    }

    @Override
    public Optional<GameAdmission> admit(AccountId accountId) {
        return online() ? Optional.of(new GameAdmission(server.boundPort(), tickets.issue(accountId)))
                : Optional.empty();
    }

    @Override
    public List<CharacterSummary> characters(AccountId accountId) {
        return characters.summarizeCharacters(accountId);
    }

    @Override
    public boolean disconnect(AccountId accountId) {
        return connections.disconnect(accountId);
    }
}
