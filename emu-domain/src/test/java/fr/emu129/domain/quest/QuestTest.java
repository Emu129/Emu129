package fr.emu129.domain.quest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Breed;

/** Une quête : l'ordre de ses étapes, là où elle s'arrête, et quand elle peut se refaire. */
class QuestTest {

    private static final Instant NOON = Instant.parse("2026-01-01T12:00:00Z");

    private final QuestStep first = new QuestStep(1, List.of(QuestObjective.talkTo(11, 868),
            new QuestObjective(12, ObjectiveType.TALK_TO_NPC, 869, 0, 0, 1, Set.of(), Breed.CRA.id())),
            QuestReward.NONE);
    private final QuestStep second = new QuestStep(2, List.of(QuestObjective.talkTo(21, 868)), QuestReward.NONE);
    private final QuestStep ending = new QuestStep(3, List.of(QuestObjective.talkTo(31, 870)), QuestReward.NONE, true);
    private final QuestStep otherChoice = new QuestStep(4, List.of(QuestObjective.talkTo(41, 871)), QuestReward.NONE);
    private final Quest quest = new Quest(50, List.of(first, second, ending, otherChoice));

    @Test
    void aQuestNeedsStepsAndDistinctObjectives() {
        assertThatThrownBy(() -> new Quest(50, List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("50");
        assertThatThrownBy(() -> new Quest(51, List.of(second,
                new QuestStep(9, List.of(QuestObjective.talkTo(21, 1)), QuestReward.NONE))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("21").hasMessageContaining("51");
        assertThat(quest.jobId()).isZero();
        assertThat(quest.repeatAfter()).isEmpty();
    }

    @Test
    void stepsFollowEachOtherUntilTheOneThatEndsTheQuest() {
        assertThat(quest.firstStep()).isEqualTo(first);
        assertThat(quest.step(2)).contains(second);
        assertThat(quest.step(99)).isEmpty();
        assertThat(quest.stepAfter(1)).contains(second);
        assertThat(quest.stepAfter(2)).contains(ending);
        assertThat(quest.stepAfter(3)).as("the quest stops there, whatever follows").isEmpty();
        assertThat(quest.stepAfter(4)).as("last step").isEmpty();
        assertThat(quest.stepAfter(99)).isEmpty();
    }

    @Test
    void theJournalListsTheStepsAroundTheCurrentOne() {
        assertThat(quest.stepIdsBefore(3)).containsExactly(2, 1);
        assertThat(quest.stepIdsBefore(1)).isEmpty();
        assertThat(quest.stepIdsBefore(99)).isEmpty();
        assertThat(quest.stepIdsAfter(1)).containsExactly(2, 3);
        assertThat(quest.stepIdsAfter(3)).isEmpty();
    }

    @Test
    void anObjectiveLeadsBackToItsStep() {
        assertThat(quest.stepOf(21)).contains(second);
        assertThat(quest.stepOf(41)).contains(otherChoice);
        assertThat(quest.stepOf(99)).isEmpty();
    }

    @Test
    void aBreedOnlyKeepsItsOwnObjectives() {
        Quest forIop = new Quest(50, List.of(first, second), 28, Optional.of(Duration.ofHours(1)))
                .forBreed(Breed.IOP);

        assertThat(forIop.id()).isEqualTo(50);
        assertThat(forIop.jobId()).isEqualTo(28);
        assertThat(forIop.repeatAfter()).contains(Duration.ofHours(1));
        assertThat(forIop.firstStep().objectives()).extracting(QuestObjective::id).containsExactly(11);
        assertThat(quest.forBreed(Breed.CRA).firstStep().objectives()).extracting(QuestObjective::id)
                .containsExactly(11, 12);
    }

    @Test
    void aRepeatableQuestRestartsOnceItsDelayHasPassed() {
        Quest daily = new Quest(50, List.of(first), Optional.of(Duration.ofHours(24)));
        QuestProgress ongoing = QuestProgress.start(daily);
        QuestProgress finished = new QuestProgress(50, 1, Set.of(), true).finishedOn(NOON);

        assertThat(daily.canRestart(ongoing, NOON.plus(Duration.ofDays(9)))).isFalse();
        assertThat(daily.canRestart(finished, NOON.plus(Duration.ofHours(24)).minusSeconds(1))).isFalse();
        assertThat(daily.canRestart(finished, NOON.plus(Duration.ofHours(24)))).isTrue();
        assertThat(daily.canRestart(new QuestProgress(50, 1, Set.of(), true), NOON))
                .as("finished at an unknown moment").isTrue();
        assertThat(quest.canRestart(finished, NOON.plus(Duration.ofDays(9)))).as("not repeatable").isFalse();
    }
}
