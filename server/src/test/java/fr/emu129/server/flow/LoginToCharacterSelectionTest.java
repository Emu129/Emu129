package fr.emu129.server.flow;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import fr.emu129.server.game.GameServer;
import fr.emu129.server.login.LoginServer;
import fr.emu129.server.protocol.AddressCodec;
import fr.emu129.server.protocol.PasswordScrambler;

/** Parcours complet d'un vrai client : connexion, ticket, création, sélection, suppression. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "emu.login.port=0",
        "emu.game.port=0",
})
class LoginToCharacterSelectionTest {

    @TempDir
    static Path tmp;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tmp.resolve("test.db") + "?foreign_keys=true");
    }

    @Autowired
    LoginServer loginServer;

    @Autowired
    GameServer gameServer;

    @Test
    void wrongPasswordIsRejected() throws Exception {
        try (FakeClient login = new FakeClient(loginServer.boundPort())) {
            String key = login.read().substring(2);
            login.send("1.29.1", "admin", PasswordScrambler.scramble("mauvais", key));
            assertThat(login.read()).isEqualTo("AlEf");
        }
    }

    @Test
    void wrongVersionIsRejected() throws Exception {
        try (FakeClient login = new FakeClient(loginServer.boundPort())) {
            login.read();
            login.send("1.29.0");
            assertThat(login.read()).isEqualTo("AlEv1.29.1");
        }
    }

    @Test
    void fullJourney() throws Exception {
        String ticket;
        try (FakeClient login = new FakeClient(loginServer.boundPort())) {
            String hc = login.read();
            assertThat(hc).startsWith("HC").hasSize(34);
            String key = hc.substring(2);

            login.send("1.29.1", "admin", PasswordScrambler.scramble("admin", key), "Af");
            assertThat(login.read()).isEqualTo("AdAdmin");
            assertThat(login.read()).isEqualTo("Ac0");
            assertThat(login.read()).isEqualTo("AH1;1;110;1");
            assertThat(login.read()).isEqualTo("AlK0");
            assertThat(login.read()).isEqualTo("AQQuelle+est+la+réponse+?");
            assertThat(login.read()).isEqualTo("Af1|1|0|1|1");

            login.send("Ax");
            assertThat(login.read()).isEqualTo("AxK31536000000");

            login.send("AX1");
            String axk = login.read();
            assertThat(axk).startsWith("AXK");
            assertThat(AddressCodec.decodeIp(axk.substring(3, 11))).isEqualTo("127.0.0.1");
            assertThat(AddressCodec.decodePort(axk.substring(11, 14))).isEqualTo(gameServer.boundPort());
            ticket = axk.substring(14);
        }

        try (FakeClient game = new FakeClient(gameServer.boundPort())) {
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
            assertThat(list).startsWith("ALK31536000000|1|");
            String id = list.split("\\|")[2].split(";")[0];
            assertThat(list).endsWith("|" + id + ";Bou-Tal;1;81;ff0000;-1;ff;,,,,;0;1;;;");

            game.send("AAbou-tal|8|1|-1|-1|-1");
            assertThat(game.read()).isEqualTo("AAEa");

            game.send("AS" + id);
            assertThat(game.read()).isEqualTo("ASK|" + id + "|Bou-Tal|1|8|1|81|ff0000|-1|ff|");

            game.send("AS999");
            assertThat(game.read()).isEqualTo("ASE");

            game.send("AD" + id + "|");
            assertThat(game.read()).isEqualTo("ALK31536000000|0");
        }

        // Le ticket est à usage unique.
        try (FakeClient replay = new FakeClient(gameServer.boundPort())) {
            replay.read();
            replay.send("AT" + ticket);
            assertThat(replay.read()).isEqualTo("ATE");
            assertThat(replay.isClosedByServer()).isTrue();
        }
    }
}
