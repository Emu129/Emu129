package fr.emu129.server.game;

import java.util.Optional;
import java.util.OptionalLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.core.account.Account;
import fr.emu129.core.account.AccountRepository;
import fr.emu129.core.character.CharacterService;
import fr.emu129.core.character.CreationResult;
import fr.emu129.core.character.GameCharacter;
import fr.emu129.server.auth.GameTicketRegistry;
import fr.emu129.server.config.EmuProperties;
import fr.emu129.server.net.PacketRouter;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;

/** Une connexion au serveur de jeu. Seul AT (ticket) est accepté tant que le compte n'est pas identifié. */
class GameConnection extends SimpleChannelInboundHandler<String> {

    private static final Logger log = LoggerFactory.getLogger(GameConnection.class);

    private final EmuProperties props;
    private final AccountRepository accounts;
    private final CharacterService characters;
    private final GameTicketRegistry tickets;
    private final NameGenerator names;
    private final PacketRouter<GameSession> router = new PacketRouter<>();

    private GameSession session;

    GameConnection(EmuProperties props, AccountRepository accounts, CharacterService characters,
                   GameTicketRegistry tickets, NameGenerator names) {
        this.props = props;
        this.accounts = accounts;
        this.characters = characters;
        this.tickets = tickets;
        this.names = names;
        router.on("AV", (s, b) -> s.send("AV0"))
                .on("Ai", (s, b) -> { })                 // identifiant de la machine cliente : ignoré
                .on("Ag", (s, b) -> { })                 // cadeaux à la connexion : aucun
                .on("Ak", (s, b) -> { })                 // clé de chiffrement : non utilisée (ATK0)
                .on("Af", (s, b) -> s.send("Af1|1|0|1|1"))
                .on("AL", (s, b) -> sendCharacterList(s))
                .on("AP", (s, b) -> s.send("APK" + names.next()))
                .on("AA", this::onCreate)
                .on("AD", this::onDelete)
                .on("AS", this::onSelect)
                .on("ping", (s, b) -> s.send("pong"))
                .on("qping", (s, b) -> s.send("qpong"));
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        session = new GameSession(ctx.channel());
        session.send("HG");
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String packet) {
        session.logReceived(packet);
        if (!session.isAuthenticated()) {
            if (packet.startsWith("AT")) {
                onTicket(packet.substring(2));
            } else {
                session.close();
            }
            return;
        }
        if (!router.dispatch(session, packet)) {
            log.debug("Message de jeu non géré (étape suivante) : {}", packet);
        }
    }

    private void onTicket(String ticket) {
        OptionalLong accountId = tickets.consume(ticket.trim());
        Optional<Account> account = accountId.isPresent() ? accounts.findById(accountId.getAsLong()) : Optional.empty();
        if (account.isEmpty()) {
            session.sendAndClose("ATE");
            return;
        }
        session.account(account.get());
        session.send("ATK0");
    }

    private void sendCharacterList(GameSession s) {
        s.send(CharacterPackets.list(props.subscriptionMillis(), props.login().serverId(),
                characters.list(s.account().id())));
    }

    /** AA nom|classe|sexe|couleur1|couleur2|couleur3 (couleurs en décimal, -1 si aucune). */
    private void onCreate(GameSession s, String body) {
        String[] parts = body.split("\\|");
        if (parts.length < 6) {
            s.send("AAEF");
            return;
        }
        CreationResult result;
        try {
            result = characters.create(s.account().id(), parts[0], Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]), Integer.parseInt(parts[3]), Integer.parseInt(parts[4]),
                    Integer.parseInt(parts[5]));
        } catch (NumberFormatException e) {
            s.send("AAEF");
            return;
        }
        switch (result) {
            case CreationResult.Created created -> {
                log.info("Personnage créé : {} ({})", created.character().name(),
                        created.character().breed().displayName());
                s.send("AAK");
                sendCharacterList(s);
            }
            case CreationResult.NameTaken taken -> s.send("AAEa");
            case CreationResult.InvalidName invalid -> s.send("AAEa");
            case CreationResult.AccountFull full -> s.send("AAEf");
            case CreationResult.Refused refused -> {
                log.info("Création refusée : {}", refused.reason());
                s.send("AAEF");
            }
        }
    }

    /** AD id|réponseSecrète */
    private void onDelete(GameSession s, String body) {
        String[] parts = body.split("\\|", 2);
        try {
            long id = Long.parseLong(parts[0]);
            String answer = parts.length > 1 ? parts[1] : "";
            if (characters.delete(s.account().id(), id, answer, s.account().secretAnswer())) {
                sendCharacterList(s);
                return;
            }
        } catch (NumberFormatException ignored) {
            // traité comme un refus
        }
        s.send("ADE");
    }

    private void onSelect(GameSession s, String body) {
        Optional<GameCharacter> selected;
        try {
            selected = characters.select(s.account().id(), Long.parseLong(body.trim()));
        } catch (NumberFormatException e) {
            selected = Optional.empty();
        }
        if (selected.isEmpty()) {
            s.send("ASE");
            return;
        }
        s.character(selected.get());
        log.info("Personnage sélectionné : {} (carte {}, cellule {})", selected.get().name(),
                selected.get().mapId(), selected.get().cellId());
        s.send(CharacterPackets.selected(selected.get()));
        // Étape 2 : caractéristiques, sorts, canaux, puis entrée sur la carte (GC).
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("Erreur sur une connexion au serveur de jeu : {}", cause.toString());
        ctx.close();
    }
}
