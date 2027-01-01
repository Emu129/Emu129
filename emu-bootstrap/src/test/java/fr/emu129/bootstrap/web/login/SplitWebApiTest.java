package fr.emu129.bootstrap.web.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.application.service.community.Community;
import fr.emu129.bootstrap.Emu129Application;
import fr.emu129.bootstrap.TestPorts;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildText;
import fr.emu129.domain.world.MapPosition;

/**
 * Le site quand le jeu et la connexion tournent dans deux applications : il ne parle qu'à la seconde, aux mêmes
 * adresses qu'avant, et les pages du jeu viennent de la première.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "emu.login.port=0",
    "emu.game.port=0",
    "emu.network.link-secret=" + SplitWebApiTest.SECRET,
})
class SplitWebApiTest {

    static final String SECRET = "test-link";
    private static final String ADMIN = "{\"username\":\"admin\",\"password\":\"admin\"}";

    @TempDir
    static Path databaseDirectory;

    private static int linkPort;
    private static ConfigurableApplicationContext loginApplication;

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) throws IOException {
        linkPort = TestPorts.free();
        registry.add("emu.game.link-port", () -> linkPort);
        registry.add("spring.datasource.url", () -> database("game.db") + "?foreign_keys=true");
        registry.add("emu.world.database.url", () -> database("world.db"));
    }

    @LocalServerPort
    private int gamePort;

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private CharacterRepository characters;

    @Autowired
    private GuildRepository guilds;

    @Autowired
    private Community community;

    @Autowired
    private PasswordHasher passwordHasher;

    private final HttpClient browser = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

    @BeforeEach
    void startTheLoginApplication() {
        if (loginApplication == null) {
            loginApplication = startLogin(gamePort);
        }
    }

    @AfterAll
    static void stopTheLoginApplication() {
        loginApplication.close();
    }

    private static ConfigurableApplicationContext startLogin(int gameWebPort) {
        return new SpringApplicationBuilder(Emu129Application.class).web(WebApplicationType.SERVLET).run(
                "--server.port=0",
                "--emu.login.port=0",
                "--emu.game.port=0",
                "--emu.network.link-secret=" + SECRET,
                "--emu.login.game-addresses=127.0.0.1:" + linkPort + ":" + gameWebPort,
                "--emu.login.database.url=" + database("game.db"),
                "--spring.datasource.url=" + database("login.db") + "?foreign_keys=true",
                "--emu.world.database.url=" + database("world.db"));
    }

    @Test
    void theAccountPageShowsTheCharactersOfTheGameServer() throws Exception {
        long character = character("Voyageuse");
        site("POST", "/api/session", ADMIN);

        assertThat(site("GET", "/api/account", null).body()).contains("\"server\":4007,\"name\":\"Voyageuse\"");
        assertThat(site("GET", "/api/admin/accounts", null).body()).contains("\"characterCount\":");

        assertThat(site("POST", "/api/admin/characters/" + character + "/level", "{\"level\":60}").statusCode())
                .isEqualTo(204);
        assertThat(site("GET", "/api/admin/characters", null).body())
                .contains("\"name\":\"Voyageuse\"").contains("\"level\":60");
        assertThat(site("POST", "/api/admin/guilds", "{\"name\":\"Les Relais\",\"leader\":\"personne\"}").body())
                .contains("character_not_found");
    }

    @Test
    void onlyAGameMasterReachesTheAdministrationOfTheGameServer() throws Exception {
        assertThat(site("GET", "/api/admin/characters", null).statusCode()).isEqualTo(401);

        accounts.add(new AccountDraft(new Username("joueur"), passwordHasher.hash("joueur"), "Joueur",
                new SecretChallenge("", ""), 0));
        site("POST", "/api/session", "{\"username\":\"joueur\",\"password\":\"joueur\"}");

        assertThat(site("GET", "/api/admin/characters", null).statusCode()).isEqualTo(403);
        assertThat(site("GET", "/api/admin/guilds", null).statusCode()).isEqualTo(403);
    }

    /** Le serveur de jeu ne croit que le serveur de connexion, et vérifie lui-même le niveau du compte. */
    @Test
    void theGameServerRefusesAnyoneElse() throws Exception {
        String admin = Long.toString(accounts.findByUsername(new Username("admin")).orElseThrow().id().value());
        assertThat(gameServer(SECRET, admin)).isEqualTo(200);
        assertThat(gameServer("guess", admin)).isEqualTo(401);
        assertThat(gameServer(SECRET, "999999")).isEqualTo(401);
        assertThat(send(gamePort, "GET", "/api/admin/characters", null).statusCode()).isEqualTo(401);
        assertThat(send(gamePort, "POST", "/api/session", ADMIN).statusCode()).isEqualTo(200);
        assertThat(send(gamePort, "GET", "/api/admin/characters", null).statusCode()).as("session").isEqualTo(401);
    }

    @Test
    void theEncyclopediaKeepsItsAddress() throws Exception {
        String path = "/api/encyclopedia/monsters?q=bouftou&page=1";
        HttpResponse<String> relayed = site("GET", path, null);

        assertThat(relayed.statusCode()).isEqualTo(200);
        assertThat(relayed.body()).contains("\"name\":\"Bouftou\"")
                .isEqualTo(send(gamePort, "GET", path, null).body());
        assertThat(relayed.headers().firstValue("Cache-Control").orElseThrow()).contains("public");
        assertThat(site("GET", "/api/encyclopedia/items/999999", null).statusCode()).isEqualTo(404);
    }

    @Test
    void theLadderShowsPlayersAndGameMastersButNoAccount() throws Exception {
        AccountId owner = accounts.add(new AccountDraft(new Username("comptecache"), passwordHasher.hash("secret"),
                "Pseudocache", new SecretChallenge("", ""), 0)).id();
        character("Maitresse");
        character(owner, "Championne");
        community.forget();

        String characterLadder = site("GET", "/api/ladder/characters", null).body();
        assertThat(characterLadder).contains("\"character\":{\"name\":\"Championne\"",
                "\"character\":{\"name\":\"Maitresse\"").doesNotContain("omptecache", "seudocache", "ccount");
        assertThat(site("GET", "/api/servers/4007/ladder/characters?breed=8", null).body()).isEqualTo(characterLadder);
        assertThat(site("GET", "/api/ladder/characters?bots=true", null).body()).as("sans bots sur ce serveur")
                .isEqualTo(characterLadder).contains("\"hasBots\":false");
        for (String page : List.of("guilds", "jobs?bots=true", "jobs/24?bots=true", "achievements")) {
            HttpResponse<String> ladder = site("GET", "/api/ladder/" + page, null);
            assertThat(ladder.statusCode()).as(page).isEqualTo(200);
            assertThat(ladder.headers().firstValue("Cache-Control").orElseThrow()).contains("public");
        }
    }

    @Test
    void aPlayerHidesTheirOwnProfileOnly() throws Exception {
        for (String name : List.of("Montreuse", "Curieuse")) {
            AccountId owner = accounts.add(new AccountDraft(new Username(name), passwordHasher.hash("secret"), "Pseudo",
                    new SecretChallenge("", ""), 0)).id();
            character(owner, "Dame-" + name);
        }
        character("Regisseuse");
        // La lecture de la sauvegarde est gardée quelques minutes : le test ne les attend pas.
        community.forget();
        HttpResponse<String> profile = site("GET", "/api/characters/dame-montreuse", null);
        assertThat(profile.statusCode()).isEqualTo(200);
        assertThat(profile.body()).contains("\"name\":\"Dame-Montreuse\"", "\"equipment\":[]")
                .doesNotContain("ccount", "seudo", "amas", "map", "nline");
        assertThat(site("GET", "/api/characters/Regisseuse", null).statusCode()).as("maître du jeu").isEqualTo(200);
        String own = "/api/servers/4007/account/characters";
        assertThat(site("GET", own, null).statusCode()).isEqualTo(401);
        assertThat(site("PUT", own + "/Dame-Montreuse", "{\"hidden\":true}").statusCode()).isEqualTo(401);

        site("POST", "/api/session", "{\"username\":\"curieuse\",\"password\":\"secret\"}");
        assertThat(site("PUT", own + "/Dame-Montreuse", "{\"hidden\":true}").statusCode()).isEqualTo(404);
        assertThat(site("GET", "/api/characters/Dame-Montreuse", null).statusCode()).isEqualTo(200);

        site("POST", "/api/session", "{\"username\":\"montreuse\",\"password\":\"secret\"}");
        assertThat(site("PUT", own + "/Dame-Montreuse", "{\"hidden\":true}").statusCode()).isEqualTo(204);
        assertThat(site("GET", own, null).body()).isEqualTo("[{\"name\":\"Dame-Montreuse\",\"hidden\":true}]");
        for (int read = 0; read < 2; read++) {
            HttpResponse<String> hidden = site("GET", "/api/servers/4007/characters/Dame-Montreuse", null);
            assertThat(hidden.statusCode()).isEqualTo(404);
            assertThat(hidden.body()).isEqualTo("{\"error\":\"not_found\"}");
            community.forget();
        }
        assertThat(site("PUT", own + "/Dame-Montreuse", "{\"hidden\":false}").statusCode()).isEqualTo(204);
        assertThat(site("GET", "/api/characters/Dame-Montreuse", null).statusCode()).isEqualTo(200);
    }

    @Test
    void aGameServerIsAlsoNamedInTheAddress() throws Exception {
        assertThat(site("GET", "/api/servers/4007/encyclopedia/monsters/101", null).body()).contains("\"grades\":[");
        assertThat(send(gamePort, "GET", "/api/servers/4007/encyclopedia/monsters/101", null).body())
                .as("in a single process too").contains("\"grades\":[");
        HttpResponse<String> unknown = site("GET", "/api/servers/1/encyclopedia/monsters/101", null);
        assertThat(unknown.statusCode()).isEqualTo(404);
        assertThat(unknown.body()).isEqualTo("{\"error\":\"unknown_server\"}");
        assertThat(site("GET", "/api/servers/4007/account", null).statusCode()).isEqualTo(404);
    }

    @Test
    void aGuildSheetKeepsWhatIsInternalToTheGuild() throws Exception {
        AccountId owner = accounts.add(new AccountDraft(new Username("comptemeneur"), passwordHasher.hash("secret"),
                "Pseudomeneur", new SecretChallenge("", ""), 0)).id();
        CharacterId leader = new CharacterId(character(owner, "Meneuse"));
        CharacterId master = new CharacterId(character("Surveillante"));
        Guild guild = guilds.add(new GuildName("Les Discrets"), new GuildEmblem(3, 0x112233, 4, 0x445566));
        GuildText secret = new GuildText("Rendez-vous secret", "Meneuse", Instant.EPOCH);
        guilds.update(new Guild(guild.id(), guild.name(), guild.emblem(), 0, guild.boosts(), secret, secret, Map.of(),
                false));
        guilds.addMember(guild.id(), GuildMember.leader(leader));
        guilds.addMember(guild.id(), GuildMember.newcomer(master));
        community.forget();

        String path = "/api/servers/4007/guilds/" + guild.id().value();
        HttpResponse<String> sheet = site("GET", path, null);
        assertThat(sheet.statusCode()).isEqualTo(200);
        assertThat(sheet.body()).contains("\"name\":\"Les Discrets\"", "\"rank\":1,\"character\":{\"name\":\"Meneuse\"",
                        "Surveillante")
                .doesNotContain("Rendez-vous", "omptemeneur", "seudomeneur", "ccount", "ight", "note",
                        "ollector");

        guilds.removeMember(leader);
        guilds.removeMember(master);
        guilds.remove(guild.id());
        community.forget();
        assertThat(site("GET", path, null).statusCode()).as("dissoute").isEqualTo(404);
    }

    @Test
    void anyoneReadsTheEventsOfAServer() throws Exception {
        HttpResponse<String> events = site("GET", "/api/servers/4007/events", null);
        assertThat(events.statusCode()).isEqualTo(200);
        assertThat(events.body()).contains("\"key\":\"christmas\"", "\"name\":\"Nowel\"", "Félix Nowel")
                .containsPattern("\"from\":\"\\d{4}-12-01\",\"until\":\"\\d{4}-01-06\"");
    }

    @Test
    void anyoneReadsTheListOfServers() throws Exception {
        HttpResponse<String> servers = site("GET", "/api/servers", null);
        assertThat(servers.statusCode()).isEqualTo(200);
        assertThat(servers.body()).startsWith("[{\"id\":4007,\"name\":").endsWith("\"type\":\"classic\"}]");
        assertThat(site("GET", "/api/servers/4007/status", null).body()).isEqualTo("{\"players\":0}");
    }

    @Test
    void aStoppedGameServerOnlyTakesItsOwnPagesDown() throws Exception {
        try (ConfigurableApplicationContext alone = startLogin(TestPorts.free())) {
            int port = portOf(alone);
            HttpResponse<String> encyclopedia = send(port, "GET", "/api/encyclopedia/filters", null);
            assertThat(encyclopedia.statusCode()).isEqualTo(503);
            assertThat(encyclopedia.body()).isEqualTo("{\"error\":\"game_server_offline\"}");
            assertThat(send(port, "GET", "/api/servers/4007/status", null).statusCode()).isEqualTo(503);
            assertThat(send(port, "POST", "/api/session", ADMIN).statusCode()).isEqualTo(200);
        }
    }

    private int gameServer(String secret, String account) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(address(gamePort, "/api/admin/characters"))
                .header("X-Emu-Link-Secret", secret).header("X-Emu-Account", account).build();
        return browser.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private HttpResponse<String> site(String method, String path, String json) throws Exception {
        return send(portOf(loginApplication), method, path, json);
    }

    private HttpResponse<String> send(int port, String method, String path, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(address(port, path));
        if (json == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
        }
        return browser.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private long character(String name) {
        return character(accounts.findByUsername(new Username("admin")).orElseThrow().id(), name);
    }

    private long character(AccountId owner, String name) {
        return characters.add(new CharacterDraft(owner, new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311))).id().value();
    }

    private static int portOf(ConfigurableApplicationContext application) {
        return application.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
    }

    private static URI address(int port, String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private static String database(String file) {
        return "jdbc:sqlite:" + databaseDirectory.resolve(file);
    }
}
