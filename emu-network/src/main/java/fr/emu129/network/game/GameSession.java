package fr.emu129.network.game;

import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.character.CreateCharacterCommand;
import fr.emu129.application.port.in.character.CreateCharacterResult;
import fr.emu129.application.port.in.character.DeleteCharacterCommand;
import fr.emu129.application.port.in.character.DeleteCharacterResult;
import fr.emu129.application.port.in.character.SelectedCharacter;
import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.network.account.ConnectionRegistry;
import fr.emu129.network.transport.ConnectionSession;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.network.transport.PacketSecrets;
import fr.emu129.protocol.incoming.ClientMessage;
import fr.emu129.protocol.incoming.GameMessageParser;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.GameResponse.CharacterCreationFailed.Reason;
import fr.emu129.protocol.outgoing.GameResponse;

/**
 * Une connexion au serveur de jeu. Tant que le ticket n'est pas validé, seul AT est accepté ;
 * ensuite le joueur gère ses personnages jusqu'à en sélectionner un, puis {@link InGameHandler}
 * prend le relais pour tout ce qui se passe en jeu.
 */
public final class GameSession implements ConnectionSession {

    private static final Logger LOGGER = LoggerFactory.getLogger(GameSession.class);
    private static final int REGION_EUROPE = 0;

    private enum State { AWAITING_TICKET, CHOOSING_CHARACTER, CHARACTER_SELECTED }

    private final MessageSink sink;
    private final GameSettings settings;
    private final GameUseCases useCases;
    private final ConnectionRegistry connections;
    private final GameMessageParser parser = new GameMessageParser();

    private State state = State.AWAITING_TICKET;
    private Account account;
    private InGameHandler inGame;

    public GameSession(MessageSink sink, GameSettings settings, GameUseCases useCases,
                       ConnectionRegistry connections) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public void onConnected() {
        sink.send(new GameResponse.Hello());
    }

    @Override
    public void onMessage(String rawMessage) {
        ClientMessage message = parser.parse(rawMessage);
        if (state == State.AWAITING_TICKET) {
            handleBeforeTicket(message);
        } else {
            handle(message);
        }
    }

    private void handleBeforeTicket(ClientMessage message) {
        if (!(message instanceof GameRequest.Ticket ticket)) {
            LOGGER.warn("{} sent {} before its ticket, closing", sink.remoteAddress(), message);
            sink.close();
            return;
        }
        Optional<Account> redeemed = useCases.redeemGameTicket().redeemTicket(new GameTicket(ticket.value()));
        if (redeemed.isEmpty()) {
            LOGGER.warn("Ticket from {} refused: unknown, already used or too old", sink.remoteAddress());
            sink.sendAndClose(new GameResponse.TicketRejected());
            return;
        }
        account = redeemed.get();
        state = State.CHOOSING_CHARACTER;
        // Normalement déjà fait à la connexion ; ferme quand même une éventuelle autre session de jeu du compte.
        connections.opened(account.id(), sink);
        LOGGER.info("Account {} arrived from {}", account.username().value(), sink.remoteAddress());
        sink.send(new GameResponse.TicketAccepted());
    }

    @Override
    public Optional<String> player() {
        return Optional.ofNullable(account).map(known -> inGame == null ? known.username().value()
                : known.username().value() + " (" + inGame.characterName() + ")");
    }

    @Override
    public void onDisconnected() {
        if (inGame != null) {
            inGame.leave();
        }
        if (account != null) {
            connections.closed(account.id(), sink);
        }
    }

    private void handle(ClientMessage message) {
        if (inGame != null && message instanceof GameRequest request && inGame.handle(request)) {
            return;
        }
        if (inGame != null && message instanceof ClientMessage.Unknown unknown && inGame.handleExtension(unknown.raw())) {
            return;
        }
        switch (message) {
            case GameRequest.Region region -> sink.send(new GameResponse.Region(REGION_EUROPE));
            case GameRequest.Acknowledged acknowledged -> LOGGER.trace("Acknowledged {}", acknowledged.prefix());
            case GameRequest.QueueStatus queue -> sink.send(new GameResponse.QueuePosition(1));
            case GameRequest.CharacterList list -> {
                // Avant la liste : le client affiche alors l'écran qui montre l'abonnement.
                sink.send(new GameResponse.VipMembership(
                        useCases.vipMemberships().membershipOf(account.id()).remainingMillis()));
                sendCharacterList();
            }
            case GameRequest.RandomName random ->
                    sink.send(new GameResponse.RandomName(useCases.suggestCharacterName().suggestName().value()));
            case GameRequest.CharacterCreation creation -> createCharacter(creation);
            case GameRequest.CharacterDeletion deletion -> deleteCharacter(deletion);
            case GameRequest.CharacterSelection selection -> selectCharacter(selection);
            case GameRequest.Ping ping -> sink.send(new GameResponse.Pong(ping.quick()));
            case GameRequest.Ticket ticket -> LOGGER.warn("Ticket received twice from {}", sink.remoteAddress());
            case ClientMessage.Malformed malformed ->
                    LOGGER.warn("Malformed game message '{}': {}", PacketSecrets.maskReceived(malformed.raw()),
                            malformed.reason());
            default -> LOGGER.debug("Unhandled game message (next step): {}", message);
        }
    }

    private void sendCharacterList() {
        sink.send(new GameResponse.CharacterList(settings.subscriptionMillis(), settings.serverId(),
                useCases.listCharacters().listCharacters(account.id()).stream()
                        .map(overview -> CharacterSummaryMapper.toSummary(overview.character(),
                                overview.accessories(), overview.merchant()))
                        .toList()));
    }

    private void createCharacter(GameRequest.CharacterCreation request) {
        CreateCharacterResult result = useCases.createCharacter().createCharacter(new CreateCharacterCommand(
                account.id(), request.name(), request.breedId(), request.genderId(),
                request.primaryColor(), request.secondaryColor(), request.tertiaryColor()));
        switch (result) {
            case CreateCharacterResult.Created created -> {
                LOGGER.info("Character {} created", created.character().name().value());
                sink.send(new GameResponse.CharacterCreated());
                sendCharacterList();
            }
            case CreateCharacterResult.InvalidName invalid -> refuseCreation(Reason.NAME_REJECTED);
            case CreateCharacterResult.NameAlreadyTaken taken -> refuseCreation(Reason.NAME_REJECTED);
            case CreateCharacterResult.AccountFull full -> refuseCreation(Reason.ACCOUNT_FULL);
            case CreateCharacterResult.InvalidAppearance invalid -> refuseCreation(Reason.OTHER);
            case CreateCharacterResult.Vetoed vetoed -> {
                LOGGER.info("Character creation vetoed: {}", vetoed.reason());
                refuseCreation(Reason.OTHER);
            }
        }
    }

    private void refuseCreation(Reason reason) {
        sink.send(new GameResponse.CharacterCreationFailed(reason));
    }

    private void deleteCharacter(GameRequest.CharacterDeletion request) {
        DeleteCharacterResult result = useCases.deleteCharacter().deleteCharacter(
                new DeleteCharacterCommand(account, new CharacterId(Math.max(1, request.characterId())),
                        request.secretAnswer()));
        if (result instanceof DeleteCharacterResult.Deleted) {
            sendCharacterList();
        } else {
            sink.send(new GameResponse.CharacterDeletionFailed());
        }
    }

    private void selectCharacter(GameRequest.CharacterSelection request) {
        Optional<SelectedCharacter> selected = request.characterId() > 0
                ? useCases.selectCharacter().selectCharacter(account.id(), new CharacterId(request.characterId()))
                : Optional.empty();
        if (selected.isEmpty()) {
            sink.send(new GameResponse.CharacterSelectionFailed());
            return;
        }
        if (inGame != null) {
            LOGGER.warn("{} selected a second character, ignored", sink.remoteAddress());
            return;
        }
        PlayerCharacter character = selected.get().character();
        state = State.CHARACTER_SELECTED;
        LOGGER.info("Character {} selected (map {}, cell {})", character.name().value(),
                character.position().mapId(), character.position().cellId());
        sink.send(new GameResponse.CharacterSelected(
                CharacterSummaryMapper.toSummary(character, selected.get().inventory().accessories()),
                selected.get().inventory().items().stream().map(InGameMapper::toItem).toList()));
        inGame = new InGameHandler(sink, settings, useCases, account, selected.get());
        inGame.welcome();
    }
}
