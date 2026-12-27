package fr.emu129.domain.quest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class QuestProgressTest {

    private final QuestStep gather = new QuestStep(1, List.of(QuestObjective.bring(11, 869, 289, 6),
            QuestObjective.discover(12, 10337), new QuestObjective(13, ObjectiveType.RETURN_TO_NPC, 869, 0, 0, 1)),
            new QuestReward(100, 0, List.of(), List.of()));
    private final QuestStep report = new QuestStep(2, List.of(QuestObjective.talkTo(21, 868)), QuestReward.NONE);
    private final QuestStep celebrate = new QuestStep(3, List.of(QuestObjective.talkTo(31, 870)), QuestReward.NONE);
    private final Quest quest = new Quest(50, List.of(gather, report, celebrate));

    @Test
    void aQuestStartsAtItsFirstStep() {
        QuestProgress started = QuestProgress.start(quest);

        assertThat(started).isEqualTo(new QuestProgress(50, 1, Set.of(), false));
        assertThat(started.pendingObjectives(quest)).extracting(QuestObjective::id).containsExactly(11, 12, 13);
    }

    @Test
    void returningToTheNpcWaitsForTheOtherObjectivesOfTheStep() {
        QuestProgress started = QuestProgress.start(quest);

        assertThat(started.canComplete(quest, 13)).isFalse();
        assertThat(started.complete(quest, List.of(13))).isEmpty();
        QuestProgress.Advance half = started.complete(quest, List.of(11)).orElseThrow();
        assertThat(half.finishedStep()).isEmpty();
        assertThat(half.progress().completedObjectives()).containsExactly(11);
        assertThat(half.progress().canComplete(quest, 13)).isFalse();
        assertThat(half.progress().canComplete(quest, 11)).isFalse();
    }

    @Test
    void theLastObjectiveOfAStepGivesItsRewardAndLeadsToTheNextStep() {
        // Les « retourner voir » passent après les autres, même donnés ensemble.
        QuestProgress.Advance advance = QuestProgress.start(quest).complete(quest, List.of(13, 12, 11)).orElseThrow();

        assertThat(advance.finishedStep()).contains(gather);
        assertThat(advance.progress()).isEqualTo(new QuestProgress(50, 2, Set.of(), false));
        assertThat(advance.questFinished()).isFalse();
        assertThat(quest.stepIdsBefore(3)).containsExactly(2, 1);
        assertThat(quest.stepIdsAfter(1)).containsExactly(2, 3);
    }

    @Test
    void aStepCanEndTheQuestBeforeTheOthers() {
        QuestStep ending = new QuestStep(1, gather.objectives(), gather.reward(), true);
        Quest choice = new Quest(51, List.of(ending, report, celebrate));

        QuestProgress.Advance advance = QuestProgress.start(choice).complete(choice, List.of(11, 12, 13)).orElseThrow();

        assertThat(advance.questFinished()).isTrue();
        assertThat(advance.finishedStep()).contains(ending);
        assertThat(choice.stepIdsAfter(1)).isEmpty();
        assertThat(choice.stepIdsAfter(2)).containsExactly(3);
    }

    @Test
    void theLastStepFinishesTheQuest() {
        QuestProgress atLast = new QuestProgress(50, 3, Set.of(), false);

        QuestProgress.Advance advance = atLast.complete(quest, List.of(31)).orElseThrow();

        assertThat(advance.questFinished()).isTrue();
        assertThat(advance.finishedStep()).contains(celebrate);
        assertThat(advance.progress().pendingObjectives(quest)).isEmpty();
        assertThat(advance.progress().complete(quest, List.of(31))).isEmpty();
    }

    @Test
    void objectivesOfAnotherStepCannotBeCompleted() {
        assertThat(QuestProgress.start(quest).complete(quest, List.of(21, 31))).isEmpty();
        assertThat(quest.stepOf(21)).contains(report);
    }

    @Test
    void anObjectiveBelongsToOneStepOnly() {
        assertThatThrownBy(() -> new Quest(51, List.of(report, report)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
