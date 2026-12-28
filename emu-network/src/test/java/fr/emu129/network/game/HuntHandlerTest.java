package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.hunt.Hunt;
import fr.emu129.domain.hunt.HuntSearchStatus;
import fr.emu129.domain.item.HuntMark;
import fr.emu129.protocol.incoming.GameRequest.HuntRequest;
import fr.emu129.protocol.outgoing.ItemView;

class HuntHandlerTest {

    private static final CharacterId ID = new CharacterId(7);

    private static String status(HuntSearchStatus before, HuntSearchStatus after, Optional<Hunt.Outcome> last) {
        return HuntHandler.toStatus(new AllegianceNotification.HuntSearchChanged(before, after, last)).encode();
    }

    @Test
    void theButtonsOfTheWindowReachTheHunts() {
        NoHunts hunts = new NoHunts();
        for (HuntRequest request : HuntRequest.values()) {
            HuntHandler.handle(request, hunts, ID);
        }
        assertThat(hunts.calls).containsExactly("search", "cancel", "accept");
    }

    @Test
    void theClientFollowsTheSearch() {
        assertThat(status(HuntSearchStatus.NOT_SEARCHING, HuntSearchStatus.WAITING_FOR_TARGET, Optional.empty()))
                .isEqualTo("GIhSNOT_IN_MATCHMAKING|WAITING_FOR_TARGET|0");
        assertThat(status(HuntSearchStatus.WAITING_FOR_TARGET, HuntSearchStatus.TARGET_FOUND,
                Optional.of(Hunt.Outcome.WON))).isEqualTo("GIhSWAITING_FOR_TARGET|WAITING_FOR_START_CONFIRMATION|1");
        assertThat(status(HuntSearchStatus.TARGET_FOUND, HuntSearchStatus.TIMED_OUT, Optional.of(Hunt.Outcome.LOST)))
                .isEqualTo("GIhSWAITING_FOR_START_CONFIRMATION|WAITING_FOR_START_CONFIRMATION_TIMEOUT|2");
        assertThat(status(HuntSearchStatus.TARGET_FOUND, HuntSearchStatus.STARTED,
                Optional.of(Hunt.Outcome.RUNNING))).isEqualTo("GIhSWAITING_FOR_START_CONFIRMATION|HUNT_STARTED|0");
        assertThat(status(HuntSearchStatus.WAITING_FOR_TARGET, HuntSearchStatus.LEFT, Optional.empty()))
                .isEqualTo("GIhSWAITING_FOR_TARGET|PLAYER_LEFT_MATCHMAKING|0");
    }

    @Test
    void theClientKnowsWhomToHunt() {
        assertThat(HuntHandler.toTarget(new AllegianceNotification.HuntTargetChanged(Optional.of(ID))).encode())
                .isEqualTo("GIhI7");
        assertThat(HuntHandler.toTarget(new AllegianceNotification.HuntTargetChanged(Optional.empty())).encode())
                .isEqualTo("GIhI");
    }

    @Test
    void aBoundScrollShowsItsTarget() {
        List<ItemView.Effect> effects = InGameMapper.toEffects(
                HuntMark.of("Sombre", 87, Allegiance.joining(Alignment.BRAKMAR)));

        assertThat(effects).containsExactly(ItemView.Effect.named(HuntMark.NAME_EFFECT, "Sombre"),
                ItemView.Effect.raw(HuntMark.ALIGNMENT_EFFECT, 0, 0, 2),
                ItemView.Effect.raw(HuntMark.GRADE_EFFECT, 0, 0, 1),
                ItemView.Effect.raw(HuntMark.LEVEL_EFFECT, 0, 0, 87));
    }
}
