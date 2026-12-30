package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.sqlite.SQLiteDataSource;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.RollDiceService;
import fr.emu129.application.service.npc.TalkToNpcService;
import fr.emu129.bootstrap.config.RandomSource;
import fr.emu129.bootstrap.config.ServersLifecycle;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.infrastructure.schedule.ExecutorFightScheduler;
import fr.emu129.protocol.codec.AddressCipher;
import fr.emu129.protocol.codec.ConnectionKey;
import fr.emu129.protocol.codec.PasswordCipher;

/** Application assemblée, sur de vraies bases, et ce qu'il faut pour y jouer comme un client. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
    "emu.login.port=0",
    "emu.game.port=0",
    // Le parcours se joue à Astrub : on y fait démarrer les personnages.
    "emu.archmonsters.chance=0",
    // Les tests donnent le même résultat toute l'année.
    "emu.events.halloween.mode=off",
    "emu.events.christmas.mode=off",
    "emu.events.grozilla.mode=off",
    "emu.zaaps.known-from-start=true",
    "emu.characters.max-per-account=8",
    "emu.characters.start-map-id=7411",
    "emu.characters.start-cell-id=311",
    "emu.plugins.enabled=start-boost",
    "emu.plugins.settings.start-boost.level=42",
    // Un groupe qui se promène quitterait la case où le test vient l'attaquer.
    "emu.monsters.wandering=false",
    "emu.mounts.wandering=false",
})
@Import(EndToEndTest.PredictableFights.class)
@Tag("e2e")
abstract class EndToEndTest {

    /** Les combats tirent avec les dés pipés du test ; tout le reste garde le vrai hasard. */
    @TestConfiguration(proxyBeanMethods = false)
    static class PredictableFights {

        /** Les services qui jouent avec les dés pipés. */
        private static final Set<Class<?>> LOADED = Set.of(FightService.class, RollDiceService.class,
                TalkToNpcService.class);

        @Bean
        LoadedDice loadedDice() {
            return new LoadedDice();
        }

        @Bean
        @Primary
        RandomSource predictableRandomSource(LoadedDice dice) {
            return user -> LOADED.contains(user) ? dice : new SplittableRandom();
        }

        @Bean
        @Primary
        ShortenedTimers shortenedTimers(ExecutorFightScheduler timers) {
            return new ShortenedTimers(timers);
        }
    }

    /** Serveur PostgreSQL où jouer les tests, ex. {@code jdbc:postgresql://localhost:5432} ; sans elle, SQLite. */
    private static final String POSTGRESQL_VARIABLE = "EMU_TEST_POSTGRESQL_URL";

    private static final String SUBSCRIPTION = "ALK31536000000";

    /** Un seul dossier pour toutes les classes : elles partagent la même application, donc les mêmes bases. */
    protected static final Path DATABASES = createDatabases();

    private static Path createDatabases() {
        try {
            Path directory = Files.createTempDirectory("emu129-end-to-end");
            directory.toFile().deleteOnExit();
            return directory;
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        String postgresql = System.getenv(POSTGRESQL_VARIABLE);
        if (postgresql != null) {
            registry.add("spring.datasource.url", () -> postgresql + "/emu129");
            registry.add("emu.world.database.url", () -> postgresql + "/emu129_world");
            return;
        }
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + DATABASES.resolve("test.db") + "?foreign_keys=true");
        registry.add("emu.world.database.url", () -> "jdbc:sqlite:" + DATABASES.resolve("world.db"));
    }

    @Autowired
    protected ServersLifecycle servers;

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    protected LoadedDice dice;

    @Autowired
    protected ShortenedTimers timers;

    /** Un second compte : un même compte ne peut avoir qu'une connexion de jeu à la fois. */
    @BeforeEach
    void prepareTest() {
        dice.reset();
        timers.reset();
        createAccount("voisin", 0);
    }

    protected void createAccount(String username, int gameMasterLevel) {
        if (accounts.findByUsername(new Username(username)).isEmpty()) {
            accounts.add(new AccountDraft(new Username(username), passwordHasher.hash(username), capitalized(username),
                    new SecretChallenge("Qui ?", "moi"), gameMasterLevel));
        }
    }

    private static String capitalized(String word) {
        return word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1);
    }

    /** Un personnage neuf, en jeu, sur son propre compte de maître du jeu : aucun test ne gêne l'autre. */
    protected TestPlayer newPlayer(String name, int breed) throws Exception {
        String username = name.toLowerCase(Locale.ROOT);
        createAccount(username, 1);
        FakeClient client = joinGameServer(username);
        String id = createCharacter(client, name + '|' + breed + "|0|-1|-1|-1");
        enterGame(client, id, name);
        return new TestPlayer(client, id, name);
    }

    protected String logIn() throws Exception {
        return logIn("admin");
    }

    /** Le mot de passe de chaque compte de test est son nom. */
    protected String logIn(String username) throws Exception {
        try (FakeClient login = new FakeClient(servers.loginPort())) {
            String first = sendCredentials(login, username);
            if (first.equals("AlEd")) {
                // La connexion de jeu d'un test précédent n'était pas encore fermée côté serveur : comme le
                // vrai client, on recommence.
                return logIn(username);
            }
            boolean admin = username.equals("admin");
            assertThat(first).isEqualTo("Ad" + capitalized(username));
            assertThat(login.read()).isEqualTo("Ac0");
            assertThat(login.read()).isEqualTo("AH4007;1;110;1");
            assertThat(login.read()).isEqualTo(username.equals("voisin") ? "AlK0" : "AlK1");
            assertThat(login.read()).isEqualTo(admin ? "AQQuelle+est+la+réponse+?" : "AQQui+?");
            assertThat(login.read()).isEqualTo("Af1|1|0|1|1");

            login.send("Ax");
            assertThat(login.read()).as("a game master is VIP without limit")
                    .isEqualTo(username.equals("voisin") ? "Av0" : "Av-1");
            assertThat(login.read()).startsWith("AxK31536000000");

            login.send("AX4007");
            String address = login.read();
            assertThat(address).startsWith("AXK");
            assertThat(AddressCipher.decryptIp(address.substring(3, 11))).isEqualTo("127.0.0.1");
            assertThat(AddressCipher.decryptPort(address.substring(11, 14))).isEqualTo(servers.gamePort());
            return address.substring(14);
        }
    }

    protected static String sendCredentials(FakeClient login, String username) throws Exception {
        return sendCredentials(login, username, username);
    }

    protected static String sendCredentials(FakeClient login, String username, String password) throws Exception {
        String hello = login.read();
        assertThat(hello).startsWith("HC").hasSize(2 + ConnectionKey.LENGTH);
        ConnectionKey key = new ConnectionKey(hello.substring(2));
        login.send("1.29.1", username, PasswordCipher.encrypt(password, key), "Af");
        return login.read();
    }

    /** Se connecte au serveur de jeu avec un nouveau ticket et lit la liste des personnages. */
    protected FakeClient joinGameServer() throws Exception {
        return joinGameServer("admin");
    }

    protected FakeClient joinGameServer(String username) throws Exception {
        String ticket = logIn(username);
        FakeClient game = new FakeClient(servers.gamePort());
        assertThat(game.read()).isEqualTo("HG");
        game.send("AT" + ticket);
        assertThat(game.read()).isEqualTo("ATK0");
        game.send("Ak0", "AV");
        assertThat(game.read()).isEqualTo("AV0");
        game.send("AL");
        assertThat(game.read()).startsWith("Av");
        assertThat(game.read()).startsWith(SUBSCRIPTION);
        return game;
    }

    protected static String createCharacter(FakeClient game, String creation) throws Exception {
        game.send("AA" + creation);
        assertThat(game.read()).isEqualTo("AAK");
        String[] entries = game.read().split("\\|");
        return entries[entries.length - 1].split(";")[0];
    }

    /** Lit jusqu'au premier message qui commence ainsi, et le renvoie. */
    protected static String readUntilPrefix(FakeClient client, String prefix) throws Exception {
        String message;
        do {
            message = client.read();
        } while (!message.startsWith(prefix));
        return message;
    }

    protected static boolean onPostgresql() {
        return System.getenv(POSTGRESQL_VARIABLE) != null;
    }

    protected static JdbcTemplate database(String file) {
        String postgresql = System.getenv(POSTGRESQL_VARIABLE);
        if (postgresql != null) {
            String database = file.equals("world.db") ? "emu129_world" : "emu129";
            return new JdbcTemplate(new DriverManagerDataSource(
                    // Les tests passent souvent en texte les identifiants lus dans les messages.
                    postgresql + "/" + database + "?stringtype=unspecified&currentSchema=public,common",
                    "emu129", "emu129"));
        }
        SQLiteDataSource database = new SQLiteDataSource();
        database.setUrl("jdbc:sqlite:" + DATABASES.resolve(file));
        return new JdbcTemplate(database);
    }

    protected static List<String> readUntil(FakeClient client, String last) throws Exception {
        List<String> messages = new ArrayList<>();
        String message;
        do {
            message = client.read();
            messages.add(message);
        } while (!message.equals(last));
        return messages;
    }

    /** Première entrée en jeu d'un personnage : une fois sur sa carte, il voit l'introduction. */
    protected static String enterGame(FakeClient game, String id, String name) throws Exception {
        String actors = returnToGame(game, id, name);
        assertThat(game.read()).isEqualTo("TB");
        return actors;
    }

    /** Sélectionne le personnage et entre sur sa carte ; renvoie la description de la carte (GM). */
    protected static String returnToGame(FakeClient game, String id, String name) throws Exception {
        game.send("AS" + id);
        assertThat(game.read()).startsWith("ASK|" + id + "|" + name + "|");
        // Les canaux @ et ¤ ne s'ouvrent qu'aux maîtres du jeu.
        assertThat(readUntil(game, "ILS2000")).contains("Rx0", "ZS0", "eL1|0", "Im189", "Im0153;***.***.***.1")
                .containsAnyOf("cC+*#%!pi$:?^e@¤&", "cC+*#%!pi$:?^e&");

        game.send("GC1");
        assertThat(game.read()).isEqualTo("GCK|1|" + name);
        // Niveau 42 (plugin start-boost) : expérience du niveau 42 et du 43 dans la base monde.
        assertThat(game.read()).startsWith("As2250000,2250000,2530000|1000000|205|41|");
        assertThat(game.read()).startsWith("GDM|7411|0711291819|").hasSize("GDM|7411|0711291819|".length() + 438);
        assertThat(game.read()).isEqualTo("fC0");

        game.send("GI");
        String actors = readAfterAchievements(game);
        // La maison d'Astrub dont la porte est sur la carte : le client en a besoin pour le menu de la porte.
        assertThat(readAfterAchievements(game)).isEqualTo("hP654|?;0");
        assertThat(game.read()).isEqualTo("GDK");
        assertThat(game.read()).isEqualTo("fC0");
        return actors;
    }

    /** Une zone découverte à l'entrée sur la carte donne aussitôt son succès. */
    private static String readAfterAchievements(FakeClient game) throws Exception {
        String message = game.read();
        while (message.startsWith("j")) {
            message = game.read();
        }
        return message;
    }
}
