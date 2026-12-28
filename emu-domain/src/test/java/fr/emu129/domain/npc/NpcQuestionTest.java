package fr.emu129.domain.npc;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.ItemConditions;

class NpcQuestionTest {

    @Test
    void theParametersAreFilledInTheOrderOfTheQuestion() {
        NpcQuestion question = new NpcQuestion(1,
                List.of(DialogParameter.JACKPOT, DialogParameter.PLAYER_NAME, DialogParameter.BANK_COST,
                        DialogParameter.DARK_VLAD_RETURN), List.of());

        assertThat(question.parametersFor("Iop", 12, 3400, 45)).containsExactly("3400", "Iop", "12", "45");
        assertThat(question.mentionsBankCost()).isTrue();
        assertThat(question.mentionsJackpot()).isTrue();
        assertThat(question.mentionsDarkVlad()).isTrue();
    }

    @Test
    void aQuestionWithoutParameterMentionsNothing() {
        NpcQuestion question = new NpcQuestion(1, List.of(), List.of(10, 11));

        assertThat(question.parametersFor("Iop", 12, 3400, 45)).isEmpty();
        assertThat(question.mentionsDarkVlad()).isFalse();
        assertThat(question.mentionsBankCost()).isFalse();
        assertThat(question.mentionsJackpot()).isFalse();
        assertThat(question.emotes()).isEmpty();
        assertThat(question.redirects()).isEmpty();
    }

    @Test
    void anAnswerWithoutConditionIsOpenToAll() {
        assertThat(new NpcQuestion(1, List.of(), List.of(10)).conditionsOf(10)).isSameAs(ItemConditions.NONE);
    }

    @Test
    void aRedirectIsOpenAtItsHourOrAtAnyHourWhenItHasNone() {
        NpcQuestion.Redirect always = new NpcQuestion.Redirect(ItemConditions.NONE, 5);
        NpcQuestion.Redirect atNoon = new NpcQuestion.Redirect(ItemConditions.NONE, 5, OptionalInt.of(12));

        assertThat(always.isOpenAt(3)).isTrue();
        assertThat(atNoon.isOpenAt(12)).isTrue();
        assertThat(atNoon.isOpenAt(13)).isFalse();
    }
}
