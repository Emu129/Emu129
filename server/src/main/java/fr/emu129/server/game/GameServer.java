package fr.emu129.server.game;

import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import fr.emu129.core.account.AccountRepository;
import fr.emu129.core.character.CharacterService;
import fr.emu129.server.auth.GameTicketRegistry;
import fr.emu129.server.config.EmuProperties;
import fr.emu129.server.net.TcpServer;
import io.netty.channel.ChannelHandler;

/** Serveur de jeu : à cette étape, gestion des personnages jusqu'à la sélection. */
@Component
public class GameServer extends TcpServer {

    private final EmuProperties props;
    private final AccountRepository accounts;
    private final CharacterService characters;
    private final GameTicketRegistry tickets;
    private final NameGenerator names;

    public GameServer(EmuProperties props, AccountRepository accounts, CharacterService characters,
                      GameTicketRegistry tickets, NameGenerator names) {
        super("jeu", props.bindAddress(), props.game().port());
        this.props = props;
        this.accounts = accounts;
        this.characters = characters;
        this.tickets = tickets;
        this.names = names;
    }

    @Override
    protected Supplier<ChannelHandler> connectionHandler() {
        return () -> new GameConnection(props, accounts, characters, tickets, names);
    }
}
