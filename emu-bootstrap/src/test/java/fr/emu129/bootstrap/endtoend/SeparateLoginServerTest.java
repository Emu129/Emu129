package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.bootstrap.Emu129Application;
import fr.emu129.bootstrap.TestPorts;
import fr.emu129.bootstrap.config.ServersLifecycle;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.Username;
import fr.emu129.infrastructure.link.GameLinkEndpoint;
import fr.emu129.infrastructure.link.RemoteGameServerLink;
import fr.emu129.network.game.LocalGameServerLink;
import fr.emu129.protocol.codec.AddressCipher;

/**
 * Deux applications séparées, qui ne partagent aucun objet : la première tient le jeu, la seconde la connexion, avec
 * sa propre sauvegarde et les comptes de la première. Tout ce qu'elles se disent passe par le lien.
 */
class SeparateLoginServerTest extends EndToEndTest {

    private static final String SECRET = "test-link";

    private static ConfigurableApplicationContext loginApplication;
    private static GameLinkEndpoint link;
    private static int ownLinkPort;

    @Autowired
    private LocalGameServerLink gameServer;

    @Autowired
    private AccountRepository gameAccounts;

    @Autowired
    private Environment settings;

    @BeforeEach
    void startTheLoginApplication() throws IOException {
        if (loginApplication != null) {
            return;
        }
        link = new GameLinkEndpoint(gameServer, SECRET, "127.0.0.1", 0);
        link.start();
        ownLinkPort = TestPorts.free();
        loginApplication = new SpringApplicationBuilder(Emu129Application.class).web(WebApplicationType.NONE)
                .run(loginArguments().toArray(String[]::new));
    }

    private List<String> loginArguments() {
        List<String> arguments = new ArrayList<>(List.of(
                "--emu.login.port=0",
                "--emu.game.port=0",
                "--emu.game.link-port=" + ownLinkPort,
                "--emu.login.game-addresses=127.0.0.1:" + link.boundPort() + ":8080",
                "--emu.network.link-secret=" + SECRET,
                "--emu.login.database.url=" + settings.getProperty("spring.datasource.url"),
                "--emu.world.database.url=" + settings.getProperty("emu.world.database.url")));
        if (onPostgresql()) {
            database("test.db").execute("DROP SCHEMA IF EXISTS separate_login CASCADE");
            database("test.db").execute("CREATE SCHEMA separate_login");
            // Le même serveur s'ouvre ici avec une sauvegarde vide : refusé si des comptes y ont des personnages.
            database("test.db").update("DELETE FROM character_counts");
            arguments.add("--spring.datasource.url=" + settings.getProperty("spring.datasource.url")
                    + "?currentSchema=separate_login");
            arguments.add("--emu.login.database.username=emu129");
            arguments.add("--emu.login.database.password=emu129");
        } else {
            arguments.add("--spring.datasource.url=jdbc:sqlite:" + DATABASES.resolve("separate-login.db")
                    + "?foreign_keys=true");
        }
        return arguments;
    }

    @AfterAll
    static void stopTheLoginApplication() {
        loginApplication.close();
        loginApplication = null;
        link.stop();
        if (onPostgresql()) {
            database("test.db").execute("DROP SCHEMA separate_login CASCADE");
        }
    }

    /** La seconde application a aussi un serveur de jeu, sans joueur : son propre lien répond pour lui. */
    @Test
    void aGameServerOpensItsLinkOnTheConfiguredPort() {
        try (RemoteGameServerLink ownLink = new RemoteGameServerLink("127.0.0.1", ownLinkPort, SECRET, Clock.systemUTC())) {
            assertThat(ownLink.online()).isTrue();
        }
    }

    @Test
    void aTicketLeadsFromOneApplicationToTheOther() throws Exception {
        createAccount("itinerant", 0);
        try (FakeClient game = play("itinerant")) {
            createCharacter(game, "Itinerant|8|0|-1|-1|-1");
        }
        try (FakeClient login = connect("itinerant")) {
            login.send("Ax");
            assertThat(readUntilPrefix(login, "AxK")).endsWith("|4007,1");
        }
    }

    @Test
    void aTicketIsOnlyWorthOneEntry() throws Exception {
        createAccount("fraudeur", 0);
        String ticket = chooseServer("fraudeur");
        try (FakeClient game = enter(ticket); FakeClient copy = new FakeClient(servers.gamePort())) {
            assertThat(copy.read()).isEqualTo("HG");
            copy.send("AT" + ticket);
            assertThat(copy.read()).isEqualTo("ATE");
        }
    }

    @Test
    void aSecondLoginClosesTheGameOfTheOtherApplication() throws Exception {
        createAccount("jumeau", 0);
        try (FakeClient game = play("jumeau"); FakeClient login = new FakeClient(loginPort())) {
            assertThat(sendCredentials(login, "jumeau")).isEqualTo("AlEd");
            assertThat(game.isClosedByServer()).isTrue();
        }
    }

    @Test
    void aBannedAccountLeavesTheGame() throws Exception {
        createAccount("banni", 0);
        AccountId account = gameAccounts.findByUsername(new Username("banni")).orElseThrow().id();
        try (FakeClient game = play("banni")) {
            loginApplication.getBean(AccountDisconnector.class).disconnect(account);
            assertThat(game.isClosedByServer()).isTrue();
        }
    }

    @Test
    void aStoppedGameServerIsOffline() throws Exception {
        createAccount("patient", 0);
        servers.stop();
        try (FakeClient login = new FakeClient(loginPort())) {
            assertThat(sendCredentials(login, "patient")).isEqualTo("AdPatient");
            assertThat(readUntilPrefix(login, "AH")).isEqualTo("AH4007;0;110;1");
            login.send("AX4007");
            assertThat(readUntilPrefix(login, "AX")).isEqualTo("AXEd");
        } finally {
            servers.start();
        }
    }

    /** EMU129-265 : le client 1.29 renvoie son jeton de départ pour changer de personnage ou de serveur. */
    @Test
    void thePlayerOfALoginTokenChangesCharacterAndComesBack() throws Exception {
        createAccount("changeur", 0);
        String token = issueToken("changeur");
        try (FakeClient game = play("changeur", token)) {
            createCharacter(game, "Changeur|8|0|-1|-1|-1");
        }
        for (int change = 0; change < 2; change++) {
            try (FakeClient game = play("changeur", token)) {
                game.send("AL");
                assertThat(readUntilPrefix(game, "ALK")).contains("Changeur");
            }
        }
    }

    /** « Voulez-vous tenter de vous reconnecter ? » alors que le jeu est encore arrêté, puis une fois revenu. */
    @Test
    void thePlayerOfALoginTokenComesBackAfterTheGameServerStopped() throws Exception {
        createAccount("rescape", 0);
        String token = issueToken("rescape");
        try (FakeClient game = play("rescape", token)) {
            createCharacter(game, "Rescape|8|0|-1|-1|-1");
            servers.stop();
            assertThat(game.isClosedByServer()).isTrue();
            try (FakeClient login = connect("rescape", token)) {
                assertThat(readUntilPrefix(login, "AH")).isEqualTo("AH4007;0;110;1");
                login.send("Ax");
                assertThat(readUntilPrefix(login, "AxK")).endsWith("|4007,1");
                login.send("AX4007");
                assertThat(readUntilPrefix(login, "AX")).isEqualTo("AXEd");
            }
        } finally {
            servers.start();
        }
        assertThat(gameServer.online()).isTrue();
        play("rescape", token).close();
    }

    private static String issueToken(String username) {
        AccountId account = loginApplication.getBean(AccountRepository.class)
                .findByUsername(new Username(username)).orElseThrow().id();
        return loginApplication.getBean(LoginTokenUseCase.class).issueLoginToken(account).value();
    }

    private FakeClient play(String username) throws Exception {
        return play(username, username);
    }

    private FakeClient play(String username, String password) throws Exception {
        return enter(chooseServer(username, password));
    }

    private FakeClient enter(String ticket) throws Exception {
        FakeClient game = new FakeClient(servers.gamePort());
        assertThat(game.read()).isEqualTo("HG");
        game.send("AT" + ticket);
        assertThat(game.read()).isEqualTo("ATK0");
        game.send("AL");
        readUntilPrefix(game, "ALK");
        return game;
    }

    /** Passe par la connexion de la seconde application ; renvoie le ticket pour le jeu de la première. */
    private String chooseServer(String username) throws Exception {
        return chooseServer(username, username);
    }

    private String chooseServer(String username, String password) throws Exception {
        try (FakeClient login = connect(username, password)) {
            login.send("AX4007");
            String address = readUntilPrefix(login, "AXK");
            assertThat(AddressCipher.decryptPort(address.substring(11, 14))).isEqualTo(servers.gamePort());
            return address.substring(14);
        }
    }

    private FakeClient connect(String username) throws Exception {
        return connect(username, username);
    }

    private FakeClient connect(String username, String password) throws Exception {
        FakeClient login = new FakeClient(loginPort());
        String answer = sendCredentials(login, username, password);
        if (answer.equals("AlEd")) {
            // La connexion précédente du même test n'était pas encore fermée côté serveur.
            login.close();
            return connect(username, password);
        }
        assertThat(answer).startsWith("Ad");
        return login;
    }

    private static int loginPort() {
        return loginApplication.getBean(ServersLifecycle.class).loginPort();
    }
}
