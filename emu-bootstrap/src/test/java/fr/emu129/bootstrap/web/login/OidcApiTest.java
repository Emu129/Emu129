package fr.emu129.bootstrap.web.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.CookieManager;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.domain.account.Username;

/** Connexion au site par un fournisseur OpenID Connect (Authelia), simulé ici par un petit serveur HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "emu.login.port=0",
    "emu.game.port=0",
    "emu.web.oidc.enabled=true",
    "emu.web.oidc.client-id=emu129",
    "emu.web.oidc.client-secret=secret",
    "emu.web.oidc.allowed-group=dofus",
})
class OidcApiTest {

    @TempDir
    static Path databaseDirectory;

    private static FakeProvider provider;

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) throws IOException {
        provider = new FakeProvider();
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + databaseDirectory.resolve("test.db") + "?foreign_keys=true");
        registry.add("emu.world.database.url", () -> "jdbc:sqlite:" + databaseDirectory.resolve("world.db"));
        registry.add("emu.web.oidc.issuer", provider::issuer);
        registry.add("emu.web.oidc.redirect-uri", () -> "https://dofus.example/api/oidc/callback");
    }

    @AfterAll
    static void stopProvider() {
        provider.stop();
    }

    @LocalServerPort
    private int port;

    @Autowired
    private AccountRepository accounts;

    @BeforeEach
    void resetProvider() {
        provider.username = "admin";
        provider.groups = "[\"dofus\"]";
    }

    private HttpClient browser() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    private HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static Map<String, String> query(String location) {
        return Arrays.stream(URI.create(location).getRawQuery().split("&")).map(pair -> pair.split("=", 2))
                .collect(Collectors.toMap(pair -> pair[0], pair -> URLDecoder.decode(pair[1], StandardCharsets.UTF_8)));
    }

    /** Le passage chez le fournisseur : il renvoie le navigateur vers le site avec un code et le state reçu. */
    private String authorize(HttpClient client, String next) throws Exception {
        Map<String, String> params = startLogin(client, "next=" + next);
        assertThat(params).doesNotContainKey("prompt");
        return callback(params);
    }

    private Map<String, String> startLogin(HttpClient client, String options) throws Exception {
        HttpResponse<String> start = get(client, "/api/oidc/login?" + options);
        assertThat(start.statusCode()).isEqualTo(302);
        String location = start.headers().firstValue("Location").orElseThrow();
        assertThat(location).startsWith(provider.issuer() + "/authorize?");
        Map<String, String> params = query(location);
        assertThat(params).containsEntry("client_id", "emu129").containsEntry("code_challenge_method", "S256")
                .containsEntry("redirect_uri", "https://dofus.example/api/oidc/callback");
        return params;
    }

    private static String callback(Map<String, String> params) {
        String code = provider.issueCode(params.get("code_challenge"), params.get("nonce"));
        return "/api/oidc/callback?code=" + code + "&state=" + params.get("state");
    }

    @Test
    void thePageKnowsWhetherToShowTheButton() throws Exception {
        HttpResponse<String> settings = get(browser(), "/api/oidc");
        assertThat(settings.statusCode()).isEqualTo(200);
        assertThat(settings.body()).contains("\"enabled\":true").contains("Se connecter avec Authelia")
                .contains("\"silentLogin\":true");
    }

    @Test
    void anAutheliaUserIsLoggedInToTheGameAccountOfTheSameName() throws Exception {
        HttpClient client = browser();
        assertThat(get(client, "/api/session").statusCode()).isEqualTo(401);

        HttpResponse<String> back = get(client, authorize(client, "/play"));

        assertThat(back.statusCode()).isEqualTo(200);
        assertThat(back.body()).contains("url=/play");
        HttpResponse<String> session = get(client, "/api/session");
        assertThat(session.statusCode()).isEqualTo(200);
        assertThat(session.body()).contains("\"username\":\"admin\"");
        // la session du site ouvre ensuite le jeu navigateur, comme une connexion classique
        HttpResponse<String> playToken = client.send(HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + "/api/session/play-token"))
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(playToken.statusCode()).isEqualTo(200);
    }

    @Test
    void aReplayedOrForeignCallbackLogsNobodyIn() throws Exception {
        HttpClient client = browser();
        String callback = authorize(client, "/account/");
        // le lien de retour ouvert dans un autre navigateur (sans le cookie du départ) ne connecte personne
        HttpClient other = browser();
        HttpResponse<String> foreign = get(other, callback);
        assertThat(foreign.headers().firstValue("Location")).hasValue("/account/?oidc_error=invalid_state");
        assertThat(get(other, "/api/session").statusCode()).isEqualTo(401);

        assertThat(get(client, callback).statusCode()).isEqualTo(200);
        HttpResponse<String> replay = get(client, callback);
        assertThat(replay.headers().firstValue("Location")).hasValue("/account/?oidc_error=invalid_state");
    }

    @Test
    void anUnknownUserGetsAClearErrorUnlessAccountsAreCreated() throws Exception {
        provider.username = "nobody";
        HttpClient client = browser();
        HttpResponse<String> back = get(client, authorize(client, "/account/"));
        assertThat(back.headers().firstValue("Location")).hasValue("/account/?oidc_error=no_game_account");
        assertThat(get(client, "/api/session").statusCode()).isEqualTo(401);
        assertThat(accounts.findByUsername(new Username("nobody"))).isEmpty();
    }

    @Test
    void onlyMembersOfTheAllowedGroupGetIn() throws Exception {
        provider.groups = "[\"family\"]";
        HttpClient client = browser();
        HttpResponse<String> back = get(client, authorize(client, "/account/"));
        assertThat(back.headers().firstValue("Location")).hasValue("/account/?oidc_error=not_in_group");
    }

    @Test
    void aSilentLoginOpensTheSessionOfAPlayerAlreadyKnownToAuthelia() throws Exception {
        HttpClient client = browser();
        Map<String, String> params = startLogin(client, "silent=true");
        assertThat(params).containsEntry("prompt", "none");

        HttpResponse<String> back = get(client, callback(params));

        assertThat(back.statusCode()).isEqualTo(200);
        assertThat(back.body()).doesNotContain("refresh");
        assertThat(get(client, "/api/session").body()).contains("\"username\":\"admin\"");
    }

    @Test
    void aRefusedSilentLoginShowsNothing() throws Exception {
        HttpClient client = browser();
        Map<String, String> params = startLogin(client, "silent=true");

        HttpResponse<String> back = get(client, "/api/oidc/callback?error=login_required&state=" + params.get("state"));

        assertThat(back.statusCode()).isEqualTo(200);
        assertThat(back.headers().firstValue("Location")).isEmpty();
        assertThat(get(client, "/api/session").statusCode()).isEqualTo(401);
    }

    @Test
    void aSilentLoginDoesNotCancelTheOneStartedInAnotherTab() throws Exception {
        HttpClient client = browser();
        String clicked = authorize(client, "/account/");
        Map<String, String> silent = startLogin(client, "silent=true");
        get(client, "/api/oidc/callback?error=login_required&state=" + silent.get("state"));

        assertThat(get(client, clicked).body()).contains("url=/account/");
        assertThat(get(client, "/api/session").statusCode()).isEqualTo(200);
    }

    @Test
    void theReturnAddressStaysOnTheSite() {
        assertThat(OidcApiController.safeNext("/wiki/admin/console/")).isEqualTo("/wiki/admin/console/");
        assertThat(OidcApiController.safeNext("https://evil.example/")).isEqualTo("/account/");
        assertThat(OidcApiController.safeNext("//evil.example/")).isEqualTo("/account/");
        assertThat(OidcApiController.safeNext("/\\evil.example/")).isEqualTo("/account/");
        assertThat(OidcApiController.safeNext(null)).isEqualTo("/account/");
    }

    /** Un fournisseur minimal : découverte, échange du code (avec contrôle PKCE) et userinfo. */
    static final class FakeProvider {

        private final HttpServer server;
        private final Map<String, String[]> codes = new ConcurrentHashMap<>();
        volatile String username = "admin";
        volatile String groups = "[\"dofus\"]";

        FakeProvider() throws IOException {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/.well-known/openid-configuration", exchange -> reply(exchange, 200, """
                    {"issuer":"%1$s","authorization_endpoint":"%1$s/authorize","token_endpoint":"%1$s/token",
                     "userinfo_endpoint":"%1$s/userinfo"}""".formatted(issuer())));
            server.createContext("/token", this::token);
            server.createContext("/userinfo", exchange -> {
                boolean authorized = "Bearer access-token".equals(exchange.getRequestHeaders().getFirst("Authorization"));
                reply(exchange, authorized ? 200 : 401, """
                        {"sub":"user-1","preferred_username":"%s","groups":%s}""".formatted(username, groups));
            });
            server.start();
        }

        String issuer() {
            return "http://127.0.0.1:" + server.getAddress().getPort();
        }

        String issueCode(String challenge, String nonce) {
            String code = "code-" + codes.size();
            codes.put(code, new String[] {challenge, nonce});
            return code;
        }

        private void token(HttpExchange exchange) throws IOException {
            String basic = "Basic " + Base64.getEncoder().encodeToString("emu129:secret".getBytes(StandardCharsets.UTF_8));
            Map<String, String> form = Arrays.stream(new String(exchange.getRequestBody().readAllBytes(),
                            StandardCharsets.UTF_8).split("&")).map(pair -> pair.split("=", 2))
                    .collect(Collectors.toMap(pair -> pair[0],
                            pair -> URLDecoder.decode(pair[1], StandardCharsets.UTF_8)));
            String[] issued = codes.remove(form.get("code"));
            if (issued == null || !basic.equals(exchange.getRequestHeaders().getFirst("Authorization"))
                    || !issued[0].equals(OidcLogin.challenge(form.get("code_verifier")))) {
                reply(exchange, 400, "{\"error\":\"invalid_grant\"}");
                return;
            }
            String claims = """
                    {"iss":"%s","aud":["emu129"],"sub":"user-1","nonce":"%s","exp":%d}"""
                    .formatted(issuer(), issued[1], Instant.now().getEpochSecond() + 300);
            Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
            String idToken = base64.encodeToString("{\"alg\":\"RS256\"}".getBytes(StandardCharsets.UTF_8)) + "."
                    + base64.encodeToString(claims.getBytes(StandardCharsets.UTF_8)) + ".signature";
            reply(exchange, 200, """
                    {"access_token":"access-token","token_type":"Bearer","id_token":"%s"}""".formatted(idToken));
        }

        private static void reply(HttpExchange exchange, int status, String body) throws IOException {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }

        void stop() {
            server.stop(0);
        }
    }
}
