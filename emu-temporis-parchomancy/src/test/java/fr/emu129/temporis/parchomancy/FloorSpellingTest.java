package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.scene.StepWatcher;

/** La salle aux lettres de l'étage 22, où le joueur écrit KAMAS. */
class FloorSpellingTest {

    private static final CharacterId ANNA = new CharacterId(1);
    private static final int QUEST = 20552;
    private static final int OBJECTIVE = 2052220;
    private static final int K = 240;
    private static final int A = 226;
    private static final int M = 269;
    private static final int S = 182;

    private final Climber climber = new Climber();
    private StepWatcher room;

    @BeforeEach
    void enter() {
        room = FloorSpelling.of("22").watch(new FloorTrial.Steps(22, QUEST, 0, 0, OBJECTIVE, 0, 0), TowerRoom.ofFloor(22),
                climber);
    }

    private void stopOn(Integer... letters) {
        List.of(letters).forEach(letter -> assertThat(room.walked(ANNA, List.of(letter))).isEmpty());
    }

    @Test
    void theWholeWordFinishesTheFloor() {
        stopOn(K, A, M, A);
        assertThat(climber.started).contains(QUEST);
        assertThat(climber.completed).isEmpty();

        stopOn(S);

        assertThat(climber.completed).containsExactly(OBJECTIVE);
        assertThat(climber.told).startsWith("Vous écrivez : K...").endsWith("Vous écrivez : KAMAS. C'est le mot !");
    }

    @Test
    void onlyTheLetterWhereTheWalkEndsIsWritten() {
        room.walked(ANNA, List.of(S, M, K));
        room.walked(ANNA, List.of(A, 343));

        assertThat(climber.told).containsExactly("Vous écrivez : K...");
    }

    @Test
    void aWrongLetterWipesTheWord() {
        stopOn(K, A, S, M, K);

        assertThat(climber.told).endsWith("Vous écrivez : KAS. Ce n'est pas le mot, tout s'efface.",
                "Vous écrivez : M. Ce n'est pas le mot, tout s'efface.", "Vous écrivez : K...");
    }

    @Test
    void whoHasWrittenItWritesNoMore() {
        climber.finished = Set.of(QUEST);

        stopOn(K);

        assertThat(climber.told).isEmpty();
    }

    @Test
    void theWordNeedsItsLetters() {
        Map<Integer, Character> letters = Map.of(1, 'A');

        assertThatThrownBy(() -> new FloorSpelling("AB", letters)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FloorSpelling("", letters)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FloorSpelling.of("99")).isInstanceOf(IllegalArgumentException.class);
    }
}
