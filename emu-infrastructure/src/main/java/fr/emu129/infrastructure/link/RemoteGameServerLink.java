package fr.emu129.infrastructure.link;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.application.port.out.GameAdmission;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.AccountId;

/**
 * Le bout du lien côté serveur de connexion, quand le serveur de jeu tourne dans un autre processus de la même
 * machine. Un serveur de jeu qui ne répond pas est tenu pour hors ligne pendant {@link #PAUSE} : les joueurs qui
 * se connectent n'attendent pas chacun leur tour la fin du délai.
 */
public final class RemoteGameServerLink implements GameServerLink, AutoCloseable {

    /** Temps pendant lequel on n'interroge plus un serveur qui n'a pas répondu. */
    static final Duration PAUSE = Duration.ofSeconds(5);

    private static final Logger LOGGER = LoggerFactory.getLogger(RemoteGameServerLink.class);
    private static final Duration PATIENCE = Duration.ofSeconds(2);
    private static final int OK = 200;

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .proxy(HttpClient.Builder.NO_PROXY)
            .connectTimeout(PATIENCE)
            .build();
    private final URI address;
    private final String secret;
    private final Clock clock;
    private volatile Instant silentUntil = Instant.MIN;

    public RemoteGameServerLink(int port, String secret, Clock clock) {
        this.address = URI.create("http://" + GameLinkProtocol.HOST + ':' + port);
        this.secret = GameLinkProtocol.requireSecret(secret);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public boolean online() {
        return askUnlessSilent("GET", GameLinkProtocol.STATUS).isPresent();
    }

    @Override
    public Optional<GameAdmission> admit(AccountId accountId) {
        return askUnlessSilent("POST", GameLinkProtocol.accountPath(accountId.value(), GameLinkProtocol.ADMISSION))
                .map(RemoteGameServerLink::toAdmission);
    }

    @Override
    public List<CharacterSummary> characters(AccountId accountId) {
        return askUnlessSilent("GET", GameLinkProtocol.accountPath(accountId.value(), GameLinkProtocol.CHARACTERS))
                .map(GameLinkProtocol::decode).orElse(List.of());
    }

    /** Toujours tenté, même après un silence : un compte banni ne doit pas rester en jeu. */
    @Override
    public boolean disconnect(AccountId accountId) {
        return ask("DELETE", GameLinkProtocol.accountPath(accountId.value(), GameLinkProtocol.CONNECTION))
                .map(Boolean::parseBoolean).orElse(false);
    }

    @Override
    public void close() {
        client.shutdownNow();
    }

    private Optional<String> askUnlessSilent(String method, String path) {
        return clock.instant().isBefore(silentUntil) ? Optional.empty() : ask(method, path);
    }

    private Optional<String> ask(String method, String path) {
        HttpRequest request = HttpRequest.newBuilder(address.resolve(path))
                .method(method, HttpRequest.BodyPublishers.noBody())
                .header(GameLinkProtocol.SECRET_HEADER, secret)
                .timeout(PATIENCE)
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            silentUntil = Instant.MIN;
            if (response.statusCode() != OK) {
                LOGGER.warn("Game server at {} answered {} to {} {}", address, response.statusCode(), method, path);
                return Optional.empty();
            }
            return Optional.of(response.body());
        } catch (IOException unreachable) {
            if (silentUntil.equals(Instant.MIN)) {
                // Une fois par panne : la liste des serveurs l'interroge toutes les quelques secondes.
                LOGGER.warn("Game server at {} is unreachable: {}", address, unreachable.toString());
            }
            silentUntil = clock.instant().plus(PAUSE);
            return Optional.empty();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private static GameAdmission toAdmission(String answer) {
        String[] parts = answer.split(" ");
        return new GameAdmission(Integer.parseInt(parts[0]), new GameTicket(parts[1]));
    }
}
