package fr.emu129.bootstrap.startup.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.ExtensionNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.admin.ConsoleCommandRegistry;
import fr.emu129.application.service.game.ExtensionPackets;
import fr.emu129.application.service.game.ExtensionMonsters;
import fr.emu129.application.service.game.ExtensionRules;
import fr.emu129.application.service.game.ExtensionSpells;
import fr.emu129.application.service.game.ExtensionWorld;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.infrastructure.presence.InMemoryPresenceRegistry;

class PluginInstallerTest {

    private final ConsoleCommandRegistry console = new ConsoleCommandRegistry(List.of());
    private final InMemoryPresenceRegistry presence = new InMemoryPresenceRegistry();
    private final ExtensionPackets packets = new ExtensionPackets(presence);
    private final List<GameNotification> sent = new ArrayList<>();

    private void install(Map<String, String> settings) {
        EmuProperties properties = new Binder(new MapConfigurationPropertySource(settings))
                .bindOrCreate("emu", EmuProperties.class);
        new PluginInstaller(properties, null, console, packets, new ExtensionSpells(),
                new ExtensionMonsters(), new ExtensionWorld(), new ExtensionRules(), null, null, null, presence, null)
                .afterSingletonsInstantiated();
    }

    private OnlinePlayer player() {
        return new OnlinePlayer(new PlayerCharacter(new CharacterId(1), new AccountId(1),
                new CharacterName("Gardien"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, 100)), Orientation.DEFAULT, sent::add);
    }

    @Test
    void anEnabledPluginAddsItsConsoleCommand() {
        install(Map.of("emu.plugins.enabled", "greeting"));

        ConsoleReply reply = console.find("greet").orElseThrow().action().run(player(), List.of("Bouftou"));
        assertThat(reply.lines()).containsExactly(ConsoleLine.info("Bonjour Bouftou"));
    }

    @Test
    void aPluginThatIsNotEnabledChangesNothing() {
        install(Map.of());
        assertThat(console.find("greet")).isEmpty();
        presence.place(player());
        assertThat(packets.receive(new CharacterId(1), "!hello")).isFalse();
    }

    @Test
    void anEnabledPluginAnswersTheClient() {
        install(Map.of("emu.plugins.enabled", "greeting"));
        presence.place(player());

        assertThat(packets.receive(new CharacterId(1), "!hello Iop")).isTrue();
        assertThat(sent).containsExactly(new ExtensionNotification("!hi Iop"));
    }
}
