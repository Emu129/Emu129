package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.scene.StepWatcher;

/** Les salles à traverser : les pics des étages 4 et 19, la grille de l'étage 27. */
class FloorCrossingTest {

    private static final CharacterId ANNA = new CharacterId(1);
    private static final int QUEST = 20534;
    private static final int OBJECTIVE = 2052040;
    private static final int SPIKE = 328;

    private final Climber climber = new Climber();

    private StepWatcher room(int floor) {
        return FloorCrossing.of(String.valueOf(floor)).watch(new FloorTrial.Steps(floor, QUEST, 0, 0, OBJECTIVE, 0, 0),
                TowerRoom.ofFloor(floor), climber);
    }

    @Test
    void theFarStairsFinishTheRoomOfSpikes() {
        assertThat(room(4).walked(ANNA, List.of(345, 344, 329))).isEmpty();
        assertThat(climber.started).containsExactly(QUEST);
        assertThat(climber.completed).isEmpty();

        assertThat(room(4).walked(ANNA, List.of(322, 336))).isEmpty();

        assertThat(climber.completed).containsExactly(OBJECTIVE);
        assertThat(climber.lifePercent).isEqualTo(100);
    }

    @Test
    void eachSpikeTakesHalfOfTheLifeAndTheSecondSendsBackToTheStairs() {
        StepWatcher room = room(4);

        assertThat(room.walked(ANNA, List.of(329, SPIKE, 327))).isEmpty();
        assertThat(climber.lifePercent).isEqualTo(50);

        assertThat(room.walked(ANNA, List.of(SPIKE, 336))).contains(TowerRoom.ofFloor(4).entrance());
        assertThat(climber.completed).as("fell before the stairs").isEmpty();
        assertThat(climber.told).hasSize(2);
    }

    @Test
    void whoHasCrossedFearsNothing() {
        climber.finished = Set.of(QUEST);

        assertThat(room(4).walked(ANNA, List.of(SPIKE, SPIKE, SPIKE))).isEmpty();

        assertThat(climber.lifePercent).isEqualTo(100);
        assertThat(climber.started).isEmpty();
    }

    @Test
    void theSecondRoomOfSpikesHidesTheSameOnes() {
        assertThat(FloorCrossing.of("19").spikes()).isEqualTo(FloorCrossing.of("4").spikes()).hasSize(132);
    }

    @Test
    void theGridWantsExactlyFortyTwo() {
        StepWatcher grid = room(27);

        // 4 + 9 + 5 + 8 = 26, puis 1 + 5 + 8 = 40.
        assertThat(grid.walked(ANNA, List.of(123, 137, 151, 165))).isEmpty();
        assertThat(grid.walked(ANNA, List.of(179, 193, 207))).isEmpty();
        assertThat(climber.told).containsExactly("Votre compte : 26.", "Votre compte : 40.");
        assertThat(grid.walked(ANNA, List.of(221, 336))).as("49").contains(TowerRoom.ofFloor(27).entrance());
        assertThat(climber.completed).isEmpty();

        grid.walked(ANNA, List.of(123, 137, 151, 165, 179, 193, 207));
        assertThat(grid.walked(ANNA, List.of(138, 308))).as("out of the grid").isEmpty();
        assertThat(grid.walked(ANNA, List.of(336))).isEqualTo(Optional.empty());

        assertThat(climber.completed).containsExactly(OBJECTIVE);
    }

    @Test
    void walkingAroundTheGridFinishesNothing() {
        assertThat(room(27).walked(ANNA, List.of(359, 336))).isEmpty();

        assertThat(climber.completed).isEmpty();
    }
}
