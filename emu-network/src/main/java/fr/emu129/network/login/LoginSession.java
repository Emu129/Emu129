package fr.emu129.network.login;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.out.GameAdmission;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameServers;
import fr.emu129.application.port.out.LoginToken;
import fr.emu129.domain.account.Account;
import fr.emu129.network.transport.ConnectionSession;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.network.transport.PacketSecrets;
import fr.emu129.protocol.codec.ConnectionKey;
import fr.emu129.protocol.codec.PasswordCipher;
import fr.emu129.protocol.incoming.ClientMessage;
import fr.emu129.protocol.incoming.LoginMessageParser;
import fr.emu129.protocol.incoming.LoginRequest;
import fr.emu129.protocol.outgoing.LoginResponse;

/**
 * Une connexion au serveur de connexion. Les trois premiers messages sont positionnels
 * (version, compte, mot de passe chiffré) ; une fois identifié, le client choisit son serveur. Le client
 * navigateur peut envoyer, à la place du mot de passe, un jeton de connexion obtenu par la session du site.
 */
public final class LoginSession implements ConnectionSession {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginSession.class);
    private static final int COMMUNITY_FRENCH = 0;

    private enum State { AWAITING_VERSION, AWAITING_USERNAME, AWAITING_PASSWORD, AUTHENTICATED }

    private final MessageSink sink;
    private final LoginSettings settings;
    private final LoginUseCases useCases;
    private final GameServers gameServers;
    private final RandomGenerator random;
    private final LoginConnections connections;
    private final LoginMessageParser parser = new LoginMessageParser();

    private State state = State.AWAITING_VERSION;
    private ConnectionKey key;
    private String username;
    private Account account;

    public LoginSession(MessageSink sink, LoginSettings settings, LoginUseCases useCases,
                        GameServers gameServers, RandomGenerator random, LoginConnections connections) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.gameServers = Objects.requireNonNull(gameServers, "gameServers");
        this.random = Objects.requireNonNull(random, "random");
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public void onConnected() {
        key = ConnectionKey.generate(random);
        sink.send(new LoginResponse.ConnectionKey(key.value()));
    }

    @Override
    public void onMessage(String rawMessage) {
        switch (state) {
            case AWAITING_VERSION -> checkVersion(rawMessage);
            case AWAITING_USERNAME -> {
                username = rawMessage.trim();
                state = State.AWAITING_PASSWORD;
            }
            case AWAITING_PASSWORD -> authenticate(rawMessage);
            case AUTHENTICATED -> handle(parser.parse(rawMessage));
            default -> throw new IllegalStateException("Unexpected state " + state);
        }
    }

    private void checkVersion(String version) {
        if (!settings.clientVersions().accepts(version)) {
            sink.sendAndClose(new LoginResponse.VersionRequired(settings.clientVersions().expected()));
            return;
        }
        state = State.AWAITING_USERNAME;
    }

    private void authenticate(String encryptedPassword) {
        String password;
        try {
            password = PasswordCipher.decrypt(encryptedPassword, key);
        } catch (IllegalArgumentException malformed) {
            sink.sendAndClose(new LoginResponse.InvalidCredentials());
            return;
        }
        boolean withToken = LoginToken.looksLike(password);
        AuthenticationResult result = withToken
                ? useCases.loginTokens().authenticateGame(username, password)
                : new AuthenticationResult.InvalidCredentials();
        if (result instanceof AuthenticationResult.InvalidCredentials) {
            // pas un jeton valable : peut-être un vrai mot de passe qui commence comme un jeton
            withToken = false;
            result = useCases.authenticateAccount().authenticate(username, password);
        }
        switch (result) {
            case AuthenticationResult.Authenticated authenticated -> {
                // Comme en 1.29 : une connexion depuis un autre poste coupe la précédente, puis le client
                // affiche « Tu viens de déconnecter un personnage utilisant déjà ce compte. » et se reconnecte.
                if (connections.disconnectOthers(authenticated.account().id(), sink)) {
                    // le jeton reste valable : le client le renvoie en se reconnectant
                    sink.sendAndClose(new LoginResponse.PreviousConnectionClosed());
                    return;
                }
                if (withToken) {
                    useCases.loginTokens().keepForReconnection(authenticated.account().id(), password);
                }
                welcome(authenticated.account());
            }
            case AuthenticationResult.InvalidCredentials invalid ->
                    sink.sendAndClose(new LoginResponse.InvalidCredentials());
            case AuthenticationResult.Banned banned -> sink.sendAndClose(new LoginResponse.AccountBanned());
        }
    }

    private void welcome(Account authenticated) {
        account = authenticated;
        state = State.AUTHENTICATED;
        connections.opened(account.id(), sink);
        LOGGER.info("Account {} logged in from {}", account.username().value(), sink.remoteAddress());
        sink.send(new LoginResponse.Nickname(account.nickname()));
        sink.send(new LoginResponse.Community(COMMUNITY_FRENCH));
        connections.showServers(ServerListing.of(gameServers), sink);
        sink.send(new LoginResponse.AdminRights(account.isGameMaster()));
        sink.send(new LoginResponse.SecretQuestion(account.secretChallenge().question()));
    }

    @Override
    public void onDisconnected() {
        if (account != null) {
            connections.closed(account.id(), sink);
        }
    }

    @Override
    public Optional<String> player() {
        return Optional.ofNullable(account).map(known -> known.username().value());
    }

    private void handle(ClientMessage message) {
        switch (message) {
            case LoginRequest.QueueStatus queue -> sink.send(new LoginResponse.QueuePosition(1, 1, 0, true, 1));
            case LoginRequest.ServerCharacterCounts counts -> {
                // Avant la liste : le client affiche alors l'écran qui montre l'abonnement.
                sink.send(new LoginResponse.VipMembership(
                        useCases.vipMemberships().membershipOf(account.id()).remainingMillis()));
                sink.send(new LoginResponse.ServerCharacterCounts(settings.subscriptionMillis(), characterCounts()));
            }
            case LoginRequest.ServerSelection selection -> selectServer(selection.serverId());
            case ClientMessage.Malformed malformed ->
                    LOGGER.warn("Malformed login message '{}': {}", PacketSecrets.maskReceived(malformed.raw()),
                            malformed.reason());
            default -> LOGGER.debug("Unhandled login message: {}", message);
        }
    }

    private void selectServer(int serverId) {
        Optional<GameServerLink> chosen = gameServers.find(serverId);
        if (chosen.isEmpty()) {
            LOGGER.warn("Unknown server {} requested", serverId);
            return;
        }
        Optional<GameAdmission> admission = chosen.get().admit(account.id());
        if (admission.isPresent()) {
            LOGGER.info("Account {} is sent to server {}", account.username().value(), serverId);
        } else {
            LOGGER.warn("Account {} cannot enter server {}: it does not answer", account.username().value(), serverId);
        }
        sink.send(admission.map(this::addressOf).orElseGet(LoginResponse.GameServerDown::new));
    }

    private List<LoginResponse.CharacterCount> characterCounts() {
        // Un serveur éteint compte aussi : sans personnage nulle part, le client propose d'en créer un.
        Map<Integer, Integer> counts = useCases.characterCounts().findByAccount(account.id());
        return gameServers.byId().keySet().stream()
                .map(server -> new LoginResponse.CharacterCount(server, counts.getOrDefault(server, 0))).toList();
    }

    private LoginResponse addressOf(GameAdmission admission) {
        int port = admission.port();
        String ticket = admission.ticket().value();
        return settings.encryptedAddress()
                ? new LoginResponse.EncryptedGameServerAddress(settings.publicAddress(), port, ticket)
                : new LoginResponse.PlainGameServerAddress(settings.publicAddress(), port, ticket);
    }
}
