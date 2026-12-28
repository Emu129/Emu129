package fr.emu129.bootstrap.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.bootstrap.config.GameAddress;
import fr.emu129.bootstrap.config.ServerRole;

class JavaCommandTest {

    private final JavaCommand java = new JavaCommand(List.of("--server.port=80", "--emu.game.port=1"),
            Map.of("JAVA_OPTS", " -Xmx1g  -Xss1m ", "LOGIN_JAVA_OPTS", "-Xmx200m"));

    @Test
    void theSettingsOfTheRoleReplaceTheSameOnesOfTheUser() {
        assertThat(java.server(ServerRole.GAME, List.of("--server.port=4000"), Map.of()).command())
                .endsWith("--emu.game.port=1", "--emu.role=game", "--server.port=4000")
                .doesNotContain("--server.port=80");
    }

    @Test
    void theLoginServerHasItsOwnJavaOptions() {
        assertThat(java.server(ServerRole.LOGIN, List.of(), Map.of()).command())
                .contains("-Xmx200m").doesNotContain("-Xmx1g");
        assertThat(java.server(ServerRole.GAME, List.of(), Map.of()).command())
                .contains("-Xmx1g", "-Xss1m").doesNotContain("-Xmx200m");
        assertThat(new JavaCommand(List.of(), Map.of()).server(ServerRole.GAME, List.of(), Map.of()).command())
                .noneMatch(String::isBlank);
    }

    @Test
    void theSecretIsNotOnTheCommandLine() {
        ProcessBuilder game = java.server(ServerRole.GAME, List.of(), Map.of("EMU_NETWORK_LINKSECRET", "hush"));
        assertThat(game.command()).noneMatch(argument -> argument.contains("hush"));
        assertThat(game.environment()).containsEntry("EMU_NETWORK_LINKSECRET", "hush");
    }

    @Test
    void theLauncherReadsItsOwnSettingsLikeSpring() {
        JavaCommand command = new JavaCommand(List.of("--emu.role=game"),
                Map.of("EMU_ROLE", "login", "EMU_SERVERID", "22"));
        assertThat(command.setting("emu.role", "all")).isEqualTo("game");
        assertThat(command.setting("emu.server-id", "")).isEqualTo("22");
        assertThat(command.setting("emu.network.link-secret", "none")).isEqualTo("none");
    }

    @Test
    void aGameServerAloneInItsContainerIsReachableFromTheLoginContainer() {
        assertThat(GameProcess.alone("22").settings())
                .containsExactly("--emu.game.link-address=0.0.0.0", "--emu.server-id=22");
        assertThat(GameProcess.beside("", GameAddress.valueOf("127.0.0.1:41000:42000")).settings())
                .containsExactly("--emu.game.link-port=41000", "--emu.game.link-address=127.0.0.1",
                        "--server.address=127.0.0.1", "--server.port=42000");
    }

    @Test
    void eachServerWritesItsOwnPacketLog() {
        assertThat(java.server(ServerRole.LOGIN, List.of(), Map.of()).environment())
                .containsEntry("EMU_PACKETS_LOG", "packets-login");
        assertThat(java.server(ServerRole.GAME, List.of(), Map.of()).environment()).doesNotContainKey("EMU_PACKETS_LOG");
    }
}
