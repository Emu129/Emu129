package fr.emu129.infrastructure.link;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.domain.account.AccountId;

/**
 * Le bout du lien côté serveur de jeu : répond au serveur de connexion d'un autre processus. Sur
 * l'interface locale, rien ne l'atteint depuis l'extérieur de la machine ou du conteneur ; sur le réseau interne de
 * Docker, seul le secret le protège : son port ne doit jamais être publié.
 */
public final class GameLinkEndpoint {

    private static final Logger LOGGER = LoggerFactory.getLogger(GameLinkEndpoint.class);
    private static final Pattern ACCOUNT_REQUEST = Pattern.compile("(\\w+) /accounts/(\\d{1,18})/(\\w+)");
    private static final int OK = 200;
    private static final int FORBIDDEN = 403;
    private static final int NOT_FOUND = 404;
    private static final int FAILED = 500;
    private static final int UNAVAILABLE = 503;

    private final GameServerLink gameServer;
    private final byte[] secret;
    private final String address;
    private final int port;
    private HttpServer server;
    private ExecutorService workers;

    private record Answer(int status, String body) {
    }

    /**
     * @param address interface où écouter
     * @param port    port à ouvrir, 0 pour en choisir un libre
     */
    public GameLinkEndpoint(GameServerLink gameServer, String secret, String address, int port) {
        this.gameServer = Objects.requireNonNull(gameServer, "gameServer");
        this.secret = GameLinkProtocol.requireSecret(secret).getBytes(StandardCharsets.UTF_8);
        this.address = Objects.requireNonNull(address, "address");
        this.port = port;
    }

    public synchronized void start() {
        try {
            server = HttpServer.create(new InetSocketAddress(address, port), 0);
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot open the game link on port " + port, failure);
        }
        workers = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(workers);
        server.createContext("/", this::handle);
        server.start();
        LOGGER.info("Game link listening on {}", server.getAddress());
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            workers.close();
            server = null;
        }
    }

    public synchronized int boundPort() {
        return server.getAddress().getPort();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            Answer answer = authorized(exchange) ? answerSafely(exchange) : new Answer(FORBIDDEN, "");
            byte[] body = answer.body().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(answer.status(), body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
        }
    }

    private boolean authorized(HttpExchange exchange) {
        String given = exchange.getRequestHeaders().getFirst(GameLinkProtocol.SECRET_HEADER);
        return given != null && MessageDigest.isEqual(secret, given.getBytes(StandardCharsets.UTF_8));
    }

    private Answer answerSafely(HttpExchange exchange) {
        String request = exchange.getRequestMethod() + ' ' + exchange.getRequestURI().getPath();
        try {
            return answer(request);
        } catch (RuntimeException failure) {
            LOGGER.error("Game link failed to answer '{}'", request, failure);
            return new Answer(FAILED, "");
        }
    }

    private Answer answer(String request) {
        if (request.equals("GET " + GameLinkProtocol.STATUS)) {
            return new Answer(gameServer.online() ? OK : UNAVAILABLE, "");
        }
        Matcher parts = ACCOUNT_REQUEST.matcher(request);
        if (!parts.matches()) {
            return new Answer(NOT_FOUND, "");
        }
        AccountId account = new AccountId(Long.parseLong(parts.group(2)));
        return switch (parts.group(1) + ' ' + parts.group(3)) {
            case "POST " + GameLinkProtocol.ADMISSION -> admit(account);
            case "GET " + GameLinkProtocol.CHARACTERS -> ok(GameLinkProtocol.encode(gameServer.characters(account)));
            case "DELETE " + GameLinkProtocol.CONNECTION -> ok(gameServer.disconnect(account));
            default -> new Answer(NOT_FOUND, "");
        };
    }

    private Answer admit(AccountId account) {
        Optional<Answer> admission = gameServer.admit(account)
                .map(admitted -> ok(admitted.port() + " " + admitted.ticket().value()));
        return admission.orElseGet(() -> new Answer(UNAVAILABLE, ""));
    }

    private static Answer ok(Object body) {
        return new Answer(OK, body.toString());
    }
}
