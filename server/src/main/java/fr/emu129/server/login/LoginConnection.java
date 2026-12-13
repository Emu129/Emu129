package fr.emu129.server.login;

import java.util.Optional;
import java.util.function.IntSupplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;

import fr.emu129.core.account.Account;
import fr.emu129.core.account.AccountRepository;
import fr.emu129.core.character.CharacterRepository;
import fr.emu129.server.auth.GameTicketRegistry;
import fr.emu129.server.config.EmuProperties;
import fr.emu129.server.net.ClientSession;
import fr.emu129.server.net.PacketRouter;
import fr.emu129.server.protocol.AddressCodec;
import fr.emu129.server.protocol.Keys;
import fr.emu129.server.protocol.PasswordScrambler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;

/**
 * Une connexion au serveur de connexion. Les trois premiers messages sont positionnels
 * (version, compte, mot de passe) ; ensuite les messages sont aiguillés par préfixe.
 */
class LoginConnection extends SimpleChannelInboundHandler<String> {

    private static final Logger log = LoggerFactory.getLogger(LoginConnection.class);

    private enum State { VERSION, USERNAME, PASSWORD, AUTHENTICATED }

    private final EmuProperties props;
    private final AccountRepository accounts;
    private final CharacterRepository characters;
    private final PasswordEncoder encoder;
    private final GameTicketRegistry tickets;
    private final IntSupplier gamePort;
    private final PacketRouter<ClientSession> router = new PacketRouter<>();

    private ClientSession session;
    private State state = State.VERSION;
    private String key;
    private String username;
    private Account account;

    LoginConnection(EmuProperties props, AccountRepository accounts, CharacterRepository characters,
                    PasswordEncoder encoder, GameTicketRegistry tickets, IntSupplier gamePort) {
        this.props = props;
        this.accounts = accounts;
        this.characters = characters;
        this.encoder = encoder;
        this.tickets = tickets;
        this.gamePort = gamePort;
        router.on("Af", (s, body) -> onQueue(s))
                .on("Ax", (s, body) -> onServerList(s))
                .on("AX", this::onServerSelected)
                .on("AF", (s, body) -> onServerList(s));
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        session = new ClientSession(ctx.channel(), "connexion");
        key = Keys.randomLetters(32);
        session.send("HC" + key);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String packet) {
        session.logReceived(packet);
        switch (state) {
            case VERSION -> onVersion(packet);
            case USERNAME -> {
                username = packet.trim();
                state = State.PASSWORD;
            }
            case PASSWORD -> onPassword(packet);
            case AUTHENTICATED -> {
                if (!router.dispatch(session, packet)) {
                    log.debug("Message de connexion non géré : {}", packet);
                }
            }
        }
    }

    private void onVersion(String version) {
        if (!props.clientVersion().equals(version)) {
            session.sendAndClose("AlEv" + props.clientVersion());
            return;
        }
        state = State.USERNAME;
    }

    private void onPassword(String scrambled) {
        String password;
        try {
            password = PasswordScrambler.unscramble(scrambled, key);
        } catch (IllegalArgumentException e) {
            session.sendAndClose("AlEf");
            return;
        }
        Optional<Account> found = accounts.findByUsername(username)
                .filter(a -> encoder.matches(password, a.passwordHash()));
        if (found.isEmpty()) {
            session.sendAndClose("AlEf");
            return;
        }
        if (found.get().banned()) {
            session.sendAndClose("AlEb");
            return;
        }
        account = found.get();
        state = State.AUTHENTICATED;
        log.info("Compte {} connecté", account.username());

        session.send("Ad" + account.nickname());
        session.send("Ac0");
        // AH id;état;remplissage;accessible  (état 1 = en ligne)
        session.send("AH" + props.login().serverId() + ";1;110;1");
        session.send("AlK" + (account.gmLevel() > 0 ? 1 : 0));
        session.send("AQ" + account.secretQuestion().replace(" ", "+"));
    }

    /** File d'attente : en solo, on est toujours premier. */
    private void onQueue(ClientSession s) {
        s.send("Af1|1|0|1|1");
    }

    /** Durée d'abonnement puis nombre de personnages par serveur. */
    private void onServerList(ClientSession s) {
        int count = characters.countByAccount(account.id());
        StringBuilder packet = new StringBuilder("AxK").append(props.subscriptionMillis());
        if (count > 0) {
            packet.append('|').append(props.login().serverId()).append(',').append(count);
        }
        s.send(packet.toString());
    }

    private void onServerSelected(ClientSession s, String body) {
        if (!body.equals(String.valueOf(props.login().serverId()))) {
            log.debug("Serveur inconnu demandé : {}", body);
            return;
        }
        String ticket = tickets.issue(account.id());
        String host = props.publicAddress();
        int port = gamePort.getAsInt();
        if (props.login().encryptedAddress()) {
            s.send("AXK" + AddressCodec.encodeIp(host) + AddressCodec.encodePort(port) + ticket);
        } else {
            s.send("AYK" + host + ":" + port + ";" + ticket);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("Erreur sur une connexion au serveur de connexion : {}", cause.toString());
        ctx.close();
    }
}
