package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.port.out.ExtensionNotification;
import fr.emu129.application.port.out.OnlinePlayer;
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

class ExtensionPacketsTest {

    private static final CharacterId ABSENT = new CharacterId(2);

    private final InMemoryPresence presence = new InMemoryPresence();
    private final RecordingConnection connection = new RecordingConnection();
    private final ExtensionPackets packets = new ExtensionPackets(presence);
    private final List<String> received = new ArrayList<>();
    private final PlayerCharacter player = new PlayerCharacter(new CharacterId(1), new AccountId(1),
            new CharacterName("Joueur"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT,
            Kamas.ZERO, new MapPosition(1, 100));

    ExtensionPacketsTest() {
        presence.place(new OnlinePlayer(player, Orientation.DEFAULT, connection));
    }

    @Test
    void aReservedRequestReachesItsModuleWithoutItsPrefix() {
        packets.reserve("YT2|", (sender, content) -> received.add("two " + sender.name().value() + ' ' + content));
        packets.reserve("YT3|", (sender, content) -> received.add("three " + content));

        assertThat(packets.receive(player.id(), "YT2|sql1")).isTrue();
        assertThat(packets.receive(player.id(), "YT3|")).isTrue();
        assertThat(received).containsExactly("two Joueur sql1", "three ");
    }

    @Test
    void theOtherRequestsAreLeftToTheServer() {
        packets.reserve("YT2|", (sender, content) -> received.add(content));

        assertThat(packets.receive(player.id(), "YT4|x")).isFalse();
        assertThat(packets.receive(ABSENT, "YT2|x")).isFalse();
        assertThat(received).isEmpty();
    }

    @Test
    void twoModulesNeverShareARequest() {
        packets.reserve("YT2|", (sender, content) -> { });

        for (String taken : List.of("YT2|", "YT", "YT2|sq")) {
            assertThatThrownBy(() -> packets.reserve(taken, (sender, content) -> { })).as(taken)
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> packets.reserve("", (sender, content) -> { }))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aMessageOnlyGoesToAPlayerInGame() {
        packets.send(player.id(), "tI");
        assertThat(connection.received()).containsExactly(new ExtensionNotification("tI"));

        assertThatCode(() -> packets.send(ABSENT, "tI")).doesNotThrowAnyException();
    }

    @Test
    void aMessageIsExactlyOnePacket() {
        assertThatThrownBy(() -> packets.send(player.id(), "tI\0tC")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> packets.send(player.id(), " ")).isInstanceOf(IllegalArgumentException.class);
    }
}
