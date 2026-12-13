package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import fr.emu129.bootstrap.config.ServersLifecycle;
import fr.emu129.protocol.codec.AddressCipher;
import fr.emu129.protocol.codec.ConnectionKey;
import fr.emu129.protocol.codec.PasswordCipher;

/** Parcours complet d'un client, sur l'application assemblée : de la connexion à la sélection. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
    "emu.login.port=0",
    "emu.game.port=0",
    "emu.plugins.enabled=start-boost",
    "emu.plugins.settings.start-boost.level=42",
})
class LoginToCharacterSelectionTest {

    @TempDir
    static Path databaseDirectory;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + databaseDirectory.resolve("test.db") + "?foreign_keys=true");
    }

    @Autowired
    private ServersLifecycle servers;

    private String logIn() throws Exception {
        try (FakeClient login = new FakeClient(servers.loginPort())) {
            String hello = login.read();
            assertThat(hello).startsWith("HC").hasSize(2 + ConnectionKey.LENGTH);
            ConnectionKey key = new ConnectionKey(hello.substring(2));

            login.send("1.29.1", "admin", PasswordCipher.encrypt("admin", key), "Af");
            assertThat(login.read()).isEqualTo("AdAdmin");
            assertThat(login.read()).isEqualTo("Ac0");
            assertThat(login.read()).isEqualTo("AH1;1;110;1");
            assertThat(login.read()).isEqualTo("AlK0");
            assertThat(login.read()).isEqualTo("AQQuelle+est+la+réponse+?");
            assertThat(login.read()).isEqualTo("Af1|1|0|1|1");

            login.send("Ax");
            assertThat(login.read()).startsWith("AxK31536000000");

            login.send("AX1");
            String address = login.read();
            assertThat(address).startsWith("AXK");
            assertThat(AddressCipher.decryptIp(address.substring(3, 11))).isEqualTo("127.0.0.1");
            assertThat(AddressCipher.decryptPort(address.substring(11, 14))).isEqualTo(servers.gamePort());
            return address.substring(14);
        }
    }

    @Test
    void wrongPasswordIsRefused() throws Exception {
        try (FakeClient login = new FakeClient(servers.loginPort())) {
            ConnectionKey key = new ConnectionKey(login.read().substring(2));
            login.send("1.29.1", "admin", PasswordCipher.encrypt("wrong", key));
            assertThat(login.read()).isEqualTo("AlEf");
            assertThat(login.isClosedByServer()).isTrue();
        }
    }

    @Test
    void fromLoginToCharacterSelection() throws Exception {
        String ticket = logIn();

        try (FakeClient game = new FakeClient(servers.gamePort())) {
            assertThat(game.read()).isEqualTo("HG");
            game.send("AT" + ticket);
            assertThat(game.read()).isEqualTo("ATK0");
            game.send("Ak0", "AV");
            assertThat(game.read()).isEqualTo("AV0");

            game.send("AL");
            assertThat(game.read()).isEqualTo("ALK31536000000|0");

            game.send("AP");
            assertThat(game.read()).startsWith("APK");

            game.send("AAbou-tal|8|1|16711680|-1|255");
            assertThat(game.read()).isEqualTo("AAK");
            String list = game.read();
            String id = list.split("\\|")[2].split(";")[0];
            // Niveau 42 : le plugin start-boost activé pour ce test a modifié la création.
            assertThat(list).isEqualTo("ALK31536000000|1|" + id + ";Bou-Tal;42;81;ff0000;-1;ff;,,,,;0;1;;;");

            game.send("AAbou-tal|8|1|-1|-1|-1");
            assertThat(game.read()).isEqualTo("AAEa");

            game.send("AS" + id);
            assertThat(game.read()).isEqualTo("ASK|" + id + "|Bou-Tal|42|8|1|81|ff0000|-1|ff|");

            game.send("AD" + id + "|admin");
            assertThat(game.read()).isEqualTo("ALK31536000000|0");
        }

        try (FakeClient replay = new FakeClient(servers.gamePort())) {
            replay.read();
            replay.send("AT" + ticket);
            assertThat(replay.read()).isEqualTo("ATE");
            assertThat(replay.isClosedByServer()).isTrue();
        }
    }
}
