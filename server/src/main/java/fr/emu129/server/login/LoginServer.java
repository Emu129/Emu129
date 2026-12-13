package fr.emu129.server.login;

import java.util.function.Supplier;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import fr.emu129.core.account.AccountRepository;
import fr.emu129.core.character.CharacterRepository;
import fr.emu129.server.auth.GameTicketRegistry;
import fr.emu129.server.config.EmuProperties;
import fr.emu129.server.game.GameServer;
import fr.emu129.server.net.TcpServer;
import io.netty.channel.ChannelHandler;

/** Serveur de connexion : version, identifiants, choix du serveur, ticket vers le serveur de jeu. */
@Component
public class LoginServer extends TcpServer {

    private final EmuProperties props;
    private final AccountRepository accounts;
    private final CharacterRepository characters;
    private final PasswordEncoder encoder;
    private final GameTicketRegistry tickets;
    private final GameServer gameServer;

    public LoginServer(EmuProperties props, AccountRepository accounts, CharacterRepository characters,
                       PasswordEncoder encoder, GameTicketRegistry tickets, GameServer gameServer) {
        super("connexion", props.bindAddress(), props.login().port());
        this.props = props;
        this.accounts = accounts;
        this.characters = characters;
        this.encoder = encoder;
        this.tickets = tickets;
        this.gameServer = gameServer;
    }

    @Override
    protected Supplier<ChannelHandler> connectionHandler() {
        return () -> new LoginConnection(props, accounts, characters, encoder, tickets, gameServer::boundPort);
    }

    /** Le serveur de jeu doit être ouvert avant qu'on y envoie des joueurs. */
    @Override
    public int getPhase() {
        return gameServer.getPhase() + 1;
    }
}
