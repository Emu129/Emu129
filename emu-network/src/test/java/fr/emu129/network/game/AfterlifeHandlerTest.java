package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.character.AfterlifeUseCase;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.world.GameMap;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.incoming.GameRequest;

class AfterlifeHandlerTest {

    private final RecordingSink sink = new RecordingSink();
    private LifeState state = LifeState.ALIVE;
    private final AfterlifeHandler handler = new AfterlifeHandler(sink, new AfterlifeUseCase() {
        @Override
        public LifeState stateOf(CharacterId characterId) {
            return state;
        }

        @Override
        public Optional<GameMap> releaseSoul(CharacterId characterId) {
            return Optional.empty();
        }

        @Override
        public void approachPhoenix(CharacterId characterId) {
            state = LifeState.ALIVE;
        }
    }, new CharacterId(9));

    private static final GameRequest MOVE = new GameRequest.MovementRequest(List.of());
    private static final GameRequest TALK = new GameRequest.DialogStart(-1);
    private static final GameRequest TRADE = new GameRequest.ExchangeRequest(1, 4);

    @Test
    void theLivingAreFree() {
        handler.describe();
        assertThat(handler.refuses(MOVE)).isFalse();
        assertThat(handler.refuses(TALK)).isFalse();
        assertThat(sink.sent()).isEmpty();
    }

    @Test
    void aTombOnlyReleasesItsSoul() {
        state = LifeState.TOMB;
        handler.describe();
        assertThat(sink.sent()).containsExactly("AR6zr", "M112||");
        assertThat(handler.refuses(MOVE)).isTrue();
        assertThat(handler.refuses(TRADE)).isTrue();
        assertThat(sink.sent()).endsWith("GA;0", "EREE");
        assertThat(handler.refuses(new GameRequest.SoulRelease())).isFalse();
    }

    @Test
    void aGhostOnlyWalks() {
        state = LifeState.GHOST;
        handler.describe();
        assertThat(sink.sent()).containsExactly("AR6zr");
        assertThat(handler.refuses(MOVE)).isFalse();
        assertThat(handler.refuses(TALK)).isTrue();
        handler.arrived();
        assertThat(handler.refuses(TALK)).isFalse();
    }

    @Test
    void thePlayerIsToldAboutHisEnergy() {
        SessionPlayerConnection connection = new SessionPlayerConnection(sink, () -> { }, Clock.systemUTC());
        connection.notify(new CharacterNotification.EnergyLost(300));
        connection.notify(new CharacterNotification.EnergyLow(900));
        connection.notify(new CharacterNotification.EnergyRestored(150));
        connection.notify(new CharacterNotification.TombForbidden());
        connection.notify(new CharacterNotification.LifeStateChanged(LifeState.GHOST));
        connection.notify(new CharacterNotification.LifeStateChanged(LifeState.ALIVE));
        assertThat(sink.sent()).containsExactly("Im034;300", "TT13", "M111|900|", "Im07;150", "Im1142", "AR6zr",
                "M115||", "TT14", "AR6bk", "Im033");
    }
}
