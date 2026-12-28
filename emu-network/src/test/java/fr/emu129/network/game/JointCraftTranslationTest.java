package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.JointCraftEvent;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.item.ItemId;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.outgoing.JointCraftResponse.Role;
import fr.emu129.protocol.outgoing.JointCraftResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Ce que le client reçoit pour chaque étape d'un artisanat à deux. */
class JointCraftTranslationTest {

    private static final CharacterId CRAFTER = new CharacterId(7);
    private static final CharacterId CUSTOMER = new CharacterId(8);

    private final RecordingSink sink = new RecordingSink();
    private final SessionPlayerConnection connection = new SessionPlayerConnection(sink, () -> { }, Clock.systemUTC());

    private static Arguments sends(JointCraftEvent event, ServerMessage message) {
        return Arguments.of(event.getClass().getSimpleName(), event, message.encode());
    }

    static Stream<Arguments> events() {
        return Stream.of(
                sends(new JointCraftEvent.PublicModeChanged(true), new JointCraftResponse.PublicMode(true)),
                sends(new JointCraftEvent.PublicModeChanged(false), new JointCraftResponse.PublicMode(false)),
                sends(new JointCraftEvent.Referenced(28, true), new JointCraftResponse.Referenced(28, true)),
                sends(new JointCraftEvent.CrafterUnlisted(CRAFTER, 28), new JointCraftResponse.CrafterUnlisted(28, 7)),
                sends(new JointCraftEvent.CrafterSkillsChanged(CRAFTER, List.of(44, 45)),
                        new JointCraftResponse.CrafterSkills(7, List.of(44, 45))),
                sends(new JointCraftEvent.Requested(CUSTOMER, CRAFTER, true),
                        new JointCraftResponse.Requested(8, 7, Role.CRAFTER)),
                sends(new JointCraftEvent.Requested(CRAFTER, CUSTOMER, false),
                        new JointCraftResponse.Requested(7, 8, Role.CLIENT)),
                sends(new JointCraftEvent.Opened(true, 5, 44, 60), new JointCraftResponse.Opened(Role.CRAFTER, 5, 44, 60)),
                sends(new JointCraftEvent.Opened(false, 3, 45, 20), new JointCraftResponse.Opened(Role.CLIENT, 3, 45, 20)),
                sends(new JointCraftEvent.PaymentKamasChanged(CraftPayment.ALWAYS, 500),
                        new JointCraftResponse.PaymentKamas(1, 500)),
                sends(new JointCraftEvent.PaymentKamasChanged(CraftPayment.ON_SUCCESS, 900),
                        new JointCraftResponse.PaymentKamas(2, 900)),
                sends(new JointCraftEvent.SignatureChanged(true), new JointCraftResponse.Signature(true)),
                sends(new JointCraftEvent.ForgeChanged(true, List.of(), Optional.of(new ItemId(31)), Optional.empty(), 4),
                        new JointCraftResponse.Forge(true, List.of(), 31, 0, 4)),
                sends(new JointCraftEvent.ForgeChanged(false, List.of(), Optional.empty(), Optional.of(new ItemId(32)), 0),
                        new JointCraftResponse.Forge(false, List.of(), 0, 32, 0)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("events")
    void anEventBecomesOnePacket(String name, JointCraftEvent event, String packet) {
        connection.notify(new JobNotification.JointCraftChanged(event));

        assertThat(sink.sent()).containsExactly(packet);
        assertThat(packet).isNotEmpty();
    }
}
