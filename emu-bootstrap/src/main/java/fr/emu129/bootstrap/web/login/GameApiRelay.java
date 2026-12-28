package fr.emu129.bootstrap.web.login;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpHeaders;

import fr.emu129.bootstrap.config.GameAddress;
import fr.emu129.bootstrap.web.RelayHeaders;
import fr.emu129.domain.account.AccountId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Transmet une requête du site au serveur HTTP d'un serveur de jeu d'un autre processus ou conteneur, et rend sa réponse. */
final class GameApiRelay {

    private static final Duration PATIENCE = Duration.ofSeconds(10);
    private static final List<String> RETURNED_HEADERS = List.of(HttpHeaders.CONTENT_TYPE, HttpHeaders.CACHE_CONTROL);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .proxy(HttpClient.Builder.NO_PROXY)
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(2))
            .build();
    private final String address;
    private final String secret;

    GameApiRelay(GameAddress gameServer, String secret) {
        this.address = "http://" + gameServer.host() + ':' + gameServer.webPort();
        this.secret = secret;
    }

    /**
     * @param path       adresse sur le serveur de jeu
     * @param gameMaster compte connecté au site ; vide pour une page publique, dont le corps n'est pas transmis
     * @throws IOException              si le serveur de jeu ne répond pas
     * @throws IllegalArgumentException si l'adresse demandée est mal formée
     */
    void forward(HttpServletRequest request, HttpServletResponse response, String path, Optional<AccountId> gameMaster)
            throws IOException {
        String query = request.getQueryString() == null ? "" : '?' + request.getQueryString();
        HttpRequest.Builder relayed = HttpRequest.newBuilder(URI.create(address + path + query)).timeout(PATIENCE);
        if (gameMaster.isPresent()) {
            relayed.header(RelayHeaders.SECRET, secret)
                    .header(RelayHeaders.ACCOUNT, Long.toString(gameMaster.get().value()))
                    .method(request.getMethod(),
                            HttpRequest.BodyPublishers.ofByteArray(request.getInputStream().readAllBytes()));
            if (request.getContentType() != null) {
                relayed.header(HttpHeaders.CONTENT_TYPE, request.getContentType());
            }
        } else {
            relayed.method(request.getMethod(), HttpRequest.BodyPublishers.noBody());
        }
        HttpResponse<byte[]> answer = send(relayed.build());
        response.setStatus(answer.statusCode());
        RETURNED_HEADERS.forEach(name -> answer.headers().firstValue(name)
                .ifPresent(value -> response.setHeader(name, value)));
        response.getOutputStream().write(answer.body());
    }

    private HttpResponse<byte[]> send(HttpRequest request) throws IOException {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Interrupted while waiting for the game server");
        }
    }
}
