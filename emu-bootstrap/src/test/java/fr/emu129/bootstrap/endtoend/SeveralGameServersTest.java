package fr.emu129.bootstrap.endtoend;

import static fr.emu129.bootstrap.endtoend.EndToEndTest.readUntilPrefix;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.atIndex;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.GameTicketIssuer;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.bootstrap.Emu129Application;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.ServersLifecycle;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.infrastructure.lang.LangSource;
import fr.emu129.plugin.api.GamePlugin;

/** Deux serveurs de jeu déclarés : mêmes comptes et même monde, mais chacun ses joueurs et ses règles. */
@Tag("e2e")
class SeveralGameServersTest {

    private static final String BREAD = "468";
    private static final String BREAD_TYPE = "33";
    private static final String SEASON = "parchomancy";
    private static final String ACCOUNTS_SCHEMA = "several_accounts";
    private static final String HEROIC_SCHEMA = "several_heroic";

    @TempDir
    private static Path directory;

    private static int classicLinkPort;
    private static int heroicLinkPort;
    private static ConfigurableApplicationContext classic;
    private static ConfigurableApplicationContext heroic;

    @BeforeAll
    static void startBothServers() throws IOException {
        dropSchemas();
        if (EndToEndTest.onPostgresql()) {
            EndToEndTest.database("test.db").execute("CREATE SCHEMA " + ACCOUNTS_SCHEMA);
        }
        start("migration", "--spring.main.web-application-type=none",
                "--emu.launch-plan=" + directory.resolve("plan.txt")).close();
        classicLinkPort = freePort();
        classic = start("game", "--emu.server-id=1", "--emu.game.link-port=" + classicLinkPort);
        heroicLinkPort = freePort();
        heroic = start("game", "--emu.server-id=2", "--emu.game.link-port=" + heroicLinkPort);
    }

    @AfterAll
    static void stopBothServers() {
        classic.close();
        heroic.close();
        dropSchemas();
    }

    private static void dropSchemas() {
        if (EndToEndTest.onPostgresql()) {
            for (String schema : List.of(ACCOUNTS_SCHEMA, HEROIC_SCHEMA)) {
                EndToEndTest.database("test.db").execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private static ConfigurableApplicationContext start(String role, String... settings) {
        List<String> arguments = new ArrayList<>(List.of(
                "--emu.role=" + role,
                "--server.port=0",
                "--emu.network.link-secret=test-several",
                "--emu.zaaps.known-from-start=true",
                "--emu.characters.start-kamas=1000000",
                "--emu.characters.start-map-id=7411",
                "--emu.characters.start-cell-id=311",
                "--emu.servers[0].id=1",
                "--emu.servers[0].name=Classique",
                "--emu.servers[0].port=0",
                "--emu.servers[1].id=2",
                "--emu.servers[1].name=Rapide",
                "--emu.servers[1].port=0",
                "--emu.servers[1].type=temporis",
                "--emu.servers[1].rules.fights.experience-rate=3",
                "--emu.servers[1].rules.drops.all-items=true",
                "--emu.servers[1].rules.characters.start-level=60",
                "--emu.servers[1].rules.characters.spell-points-per-level=0",
                "--emu.servers[1].rules.plugins.enabled[0]=" + SEASON));
        if (EndToEndTest.onPostgresql()) {
            String postgresql = System.getenv("EMU_TEST_POSTGRESQL_URL");
            arguments.add("--spring.datasource.url=" + postgresql + "/emu129?currentSchema=" + ACCOUNTS_SCHEMA);
            arguments.add("--emu.world.database.url=" + postgresql + "/emu129_world");
            arguments.add("--emu.servers[1].save.schema=" + HEROIC_SCHEMA);
        } else {
            arguments.add("--spring.datasource.url=jdbc:sqlite:" + directory.resolve("save.db")
                    + "?foreign_keys=true&transaction_mode=IMMEDIATE&busy_timeout=10000");
            arguments.add("--emu.world.database.url=jdbc:sqlite:" + directory.resolve("world.db"));
            arguments.add("--emu.servers[1].save.url=jdbc:sqlite:" + directory.resolve("heroic.db"));
        }
        arguments.addAll(List.of(settings));
        return new SpringApplicationBuilder(Emu129Application.class).run(arguments.toArray(String[]::new));
    }

    @Test
    void theLauncherLearnsWhichServersToStart() throws Exception {
        assertThat(Files.readAllLines(directory.resolve("plan.txt"))).containsExactly("1", "2");
    }

    @Test
    void eachServerHasItsOwnNameAndRules() throws Exception {
        assertThat(classic.getBean(EmuProperties.class).server().name()).isEqualTo("Classique");
        assertThat(heroic.getBean(EmuProperties.class).server().name()).isEqualTo("Rapide");
        assertThat(classic.getBean(ServerRules.class).fights().experience()).isEqualTo(1);
        assertThat(heroic.getBean(ServerRules.class).fights().experience()).isEqualTo(3);

        AccountId account = account("regles");
        try (FakeClient slow = join(classic, account); FakeClient fast = join(heroic, account)) {
            assertThat(created(slow, "Regles")).contains(";Regles;1;");
            assertThat(created(fast, "Regles")).contains(";Regles;60;");
        }
    }

    @Test
    void charactersGuildsAndAuctionsStayOnTheirServer() throws Exception {
        AccountId founder = account("fondateur");
        AccountId visitor = account("visiteur");
        try (TestPlayer here = play(classic, founder, "Fondateur")) {
            try (FakeClient there = join(heroic, founder)) {
                there.send("AL");
                assertThat(readUntilPrefix(there, "ALK")).doesNotContain("Fondateur");
            }
            GuildJourneyTest.foundGuildFromAnywhere(here);
            here.command("ITEM " + BREAD + " 20");
            here.client().send("ER10|" + AuctionJourneyTest.goToMarket(here));
            readUntilPrefix(here.client(), "EL");
            here.client().send("EMO+" + itemOf(here) + "|2|1000");
            readUntilPrefix(here.client(), "EmK+");
            here.client().send("EV");
            assertThat(breadOnSale(here)).isEqualTo("EHL33|" + BREAD);

            // Le même nom de guilde est libre sur l'autre serveur, et son hôtel de vente est vide.
            try (TestPlayer there = play(heroic, visitor, "Fondateur")) {
                GuildJourneyTest.foundGuildFromAnywhere(there);
                assertThat(breadOnSale(there)).isEqualTo("EHL33|");
            }
        }
    }

    /** EMU129-318 : le bestiaire est commun aux deux serveurs, chacun dit au client quels butins y montrer. */
    @Test
    void eachServerTellsWhichDropsTheBestiaryShows() throws Exception {
        assertThat(dropsAnnouncedBy(classic, account("sobre"), "Sobre")).isEqualTo("Ai0");
        assertThat(dropsAnnouncedBy(heroic, account("genereux"), "Genereux")).isEqualTo("Ai1");
    }

    /** EMU129-295 : la saison ne se voit que sur son serveur. */
    @Test
    void onlyTheServerOfTheSeasonAnnouncesIt() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");

        assertThat(packetsOnEntry(classic, account("ordinaire"), "Ordinaire")).noneMatch(packet ->
                packet.startsWith("tC") || packet.startsWith("tI"));
        assertThat(packetsOnEntry(heroic, account("saisonnier"), "Saisonnier")).containsSubsequence("tC", "tI");
    }

    /** EMU129-295 : cinquante-neuf niveaux gagnés, sans un point de sort là où il n'y en a pas. */
    @Test
    void aServerCanGiveNoSpellPoint() throws Exception {
        String sheet = packetsOnEntry(heroic, account("sanspoint"), "Sanspoint").stream()
                .filter(packet -> packet.startsWith("As")).findFirst().orElseThrow();
        assertThat(sheet.split("\\|")).as(sheet).contains("295", atIndex(2)).contains("0", atIndex(3));
    }

    /** EMU129-296 : au niveau 60, les sorts de la saison sont au rang 2 ; ailleurs, le Crâ garde ceux du jeu. */
    @Test
    void theSeasonReplacesTheSpellsOfAClassOnItsServerOnly() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");

        assertThat(spellsOnEntry(heroic, account("archer"), "Archer"))
                .contains("20300~2~", "20301~2~", "20302~2~", "20303~2~", "20304~2~").doesNotContain("161~");
        assertThat(spellsOnEntry(classic, account("archerdujeu"), "Archerdujeu"))
                .contains("161~1~").doesNotContain("2030");
    }

    private static String spellsOnEntry(ConfigurableApplicationContext server, AccountId account, String name)
            throws Exception {
        try (FakeClient game = join(server, account)) {
            game.send("AA" + name + "|9|0|-1|-1|-1");
            readUntilPrefix(game, "AAK");
            game.send("AS" + readUntilPrefix(game, "ALK").split("\\|")[2].split(";")[0]);
            return readUntilPrefix(game, "SL");
        }
    }

    /** Ce que le client reçoit de la sélection de son personnage jusqu'à sa carte. */
    private static List<String> packetsOnEntry(ConfigurableApplicationContext server, AccountId account, String name)
            throws Exception {
        try (FakeClient game = join(server, account)) {
            game.send("AS" + created(game, name).split("\\|")[2].split(";")[0]);
            game.send("GC1");
            List<String> packets = new ArrayList<>();
            do {
                packets.add(game.read());
            } while (!packets.getLast().startsWith("GDM"));
            return packets;
        }
    }

    private static String dropsAnnouncedBy(ConfigurableApplicationContext server, AccountId account, String name)
            throws Exception {
        try (FakeClient game = join(server, account)) {
            game.send("AS" + created(game, name).split("\\|")[2].split(";")[0]);
            return readUntilPrefix(game, "Ai");
        }
    }

    /** EMU129-266 : le serveur de connexion démarre alors que le second serveur ne répond pas. */
    @Test
    void theCharactersOfAStoppedServerAreStillAnnounced() throws Exception {
        AccountId owner = account("prevoyant");
        AccountId newcomer = account("nouveau");
        try (FakeClient fast = join(heroic, owner)) {
            created(fast, "Prevoyant");
        }
        try (ConfigurableApplicationContext login = start("login", "--emu.login.port=0",
                "--emu.login.game-addresses=127.0.0.1:" + classicLinkPort + ":8080,127.0.0.1:" + freePort()
                        + ":8080")) {
            assertThat(charactersSeenBy(login, owner, "prevoyant")).endsWith("|2,1").doesNotContain("|1,");
            assertThat(charactersSeenBy(login, newcomer, "nouveau")).doesNotContain("|");
        }
    }

    /** EMU129-293 : le site n'a qu'une adresse, et y trouve les pages de chaque serveur. */
    @Test
    void theSiteReachesEveryServer() throws Exception {
        try (ConfigurableApplicationContext login = start("login", "--emu.login.port=0",
                "--emu.login.game-addresses=127.0.0.1:" + classicLinkPort + ":" + webPort(classic)
                        + ",127.0.0.1:" + heroicLinkPort + ":" + webPort(heroic))) {
            assertThat(page(login, "/api/servers")).contains("{\"id\":1,\"name\":\"Classique\"")
                    .contains("{\"id\":2,\"name\":\"Rapide\"");
            String classicGobball = page(login, "/api/servers/1/encyclopedia/monsters/101");
            assertThat(page(login, "/api/encyclopedia/monsters/101")).as("the first by default")
                    .isEqualTo(classicGobball);
            assertThat(page(login, "/api/servers/2/encyclopedia/monsters/101")).as("its own drops")
                    .contains("\"grades\":[").hasSizeGreaterThan(classicGobball.length());
            assertThat(page(login, "/api/servers/3/encyclopedia/monsters/101")).contains("unknown_server");
            for (String ladder : List.of("characters", "guilds", "jobs/24", "achievements")) {
                assertThat(page(login, "/api/servers/2/ladder/" + ladder)).as(ladder).contains("\"total\":");
            }
        }
    }

    /** EMU129-294 : les textes de la saison sont dans la banque Temporis, jamais dans celle des autres serveurs. */
    @Test
    void onlyTheTemporisBankHasTheTextsOfTheSeason() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");

        try (ConfigurableApplicationContext login = start("login", "--emu.login.port=0", "--emu.lang.directory=..",
                "--emu.login.game-addresses=127.0.0.1:" + classicLinkPort + ":" + webPort(classic)
                        + ",127.0.0.1:" + heroicLinkPort + ":" + webPort(heroic))) {
            assertThat(langText(login, "/dofus/temporis/lang")).contains("TEMPORIS_2_NAME = \"Parchomancie\";",
                    "C.TEMPORIS_CURRENT_VERSION = ").contains("CLASS_SPELLS = ");
            assertThat(bankText(login, "/dofus/temporis/lang", "spells")).contains("Carquois magique");
            assertThat(bankText(login, "/dofus/lang", "spells")).doesNotContain("Carquois magique");
            assertThat(langText(login, "/dofus/lang")).contains("CLASS_SPELLS = ").doesNotContain("TEMPORIS_2_NAME");
        }
    }

    private static String langText(ConfigurableApplicationContext login, String bank) throws Exception {
        return bankText(login, bank, "lang");
    }

    private static String bankText(ConfigurableApplicationContext login, String bank, String file) throws Exception {
        Matcher version = Pattern.compile("[=|]" + file + ",fr,(\\d+)").matcher(page(login, bank + "/versions_fr.txt"));
        assertThat(version.find()).as(bank).isTrue();
        URI address = URI.create("http://127.0.0.1:" + webPort(login) + bank + "/swf/" + file + "_fr_" + version.group(1)
                + ".swf");
        return LangSource.toText(HttpClient.newHttpClient().send(HttpRequest.newBuilder(address).build(),
                HttpResponse.BodyHandlers.ofByteArray()).body());
    }

    private static int webPort(ConfigurableApplicationContext server) {
        return server.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
    }

    private static String page(ConfigurableApplicationContext server, String path) throws Exception {
        URI address = URI.create("http://127.0.0.1:" + webPort(server) + path);
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(address).build(),
                HttpResponse.BodyHandlers.ofString()).body();
    }

    private static String charactersSeenBy(ConfigurableApplicationContext login, AccountId account, String username)
            throws Exception {
        String token = login.getBean(LoginTokenUseCase.class).issueLoginToken(account).value();
        try (FakeClient client = new FakeClient(login.getBean(ServersLifecycle.class).loginPort())) {
            assertThat(EndToEndTest.sendCredentials(client, username, token)).startsWith("Ad");
            assertThat(readUntilPrefix(client, "AH")).startsWith("AH1;1;").contains("|2;0;");
            client.send("Ax");
            return readUntilPrefix(client, "AxK");
        }
    }

    private static String breadOnSale(TestPlayer player) throws Exception {
        player.client().send("ER11|" + AuctionJourneyTest.goToMarket(player));
        readUntilPrefix(player.client(), "ECK11");
        player.client().send("EHT" + BREAD_TYPE);
        return readUntilPrefix(player.client(), "EHL");
    }

    private static long itemOf(TestPlayer player) {
        return classic.getBean(JdbcClient.class)
                .sql("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?")
                .params(Long.valueOf(player.id()), Integer.valueOf(BREAD)).query(Long.class).single();
    }

    /** Les comptes sont communs : créé d'un côté, il entre des deux. */
    private static AccountId account(String username) {
        return classic.getBean(AccountRepository.class).add(new AccountDraft(new Username(username),
                new PasswordHash("unused"), username, new SecretChallenge("", ""), 1)).id();
    }

    private static FakeClient join(ConfigurableApplicationContext server, AccountId account) throws Exception {
        String ticket = server.getBean(GameTicketIssuer.class).issue(account).value();
        FakeClient game = new FakeClient(server.getBean(ServersLifecycle.class).gamePort());
        assertThat(game.read()).isEqualTo("HG");
        game.send("AT" + ticket);
        assertThat(game.read()).isEqualTo("ATK0");
        game.send("AV");
        return game;
    }

    /** Crée un personnage et renvoie la liste où il apparaît. */
    private static String created(FakeClient game, String name) throws Exception {
        game.send("AA" + name + "|8|0|-1|-1|-1");
        readUntilPrefix(game, "AAK");
        return readUntilPrefix(game, "ALK");
    }

    private static TestPlayer play(ConfigurableApplicationContext server, AccountId account, String name)
            throws Exception {
        FakeClient game = join(server, account);
        String id = created(game, name).split("\\|")[2].split(";")[0];
        game.send("AS" + id);
        readUntilPrefix(game, "ASK");
        game.send("GC1");
        readUntilPrefix(game, "GDM");
        game.send("GI");
        readUntilPrefix(game, "GDK");
        return new TestPlayer(game, id, name);
    }
}
