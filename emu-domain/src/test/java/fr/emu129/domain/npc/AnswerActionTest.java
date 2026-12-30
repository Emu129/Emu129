package fr.emu129.domain.npc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.LongFunction;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.monster.SummonedMonster;

class AnswerActionTest {

    private static final DialogPassage.RequiredItem WHEAT = new DialogPassage.RequiredItem(289, 5, true);
    private static final DialogPassage.RequiredItem FROM_LEVEL_30 = new DialogPassage.RequiredItem(311, 1, true, 30);

    static Stream<LongFunction<AnswerAction>> positiveOnly() {
        return Stream.of(value -> new AnswerAction.GiveItem(311, (int) value), AnswerAction.GiveKamas::new,
                value -> new AnswerAction.Gamble((int) value, 0, 1), value -> new AnswerAction.LearnJob((int) value),
                value -> new AnswerAction.LearnSpell((int) value),
                value -> new AnswerAction.RaiseAlignment(Alignment.BONTA, (int) value),
                AnswerAction.GiveExperience::new);
    }

    @ParameterizedTest
    @MethodSource("positiveOnly")
    void anAmountOrAnIdentifierStartsAtOne(LongFunction<AnswerAction> action) {
        assertThatCode(() -> action.apply(1)).doesNotThrowAnyException();
        assertThatThrownBy(() -> action.apply(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> action.apply(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aLookAPrizeAndACostStartAtZero() {
        assertThat(new AnswerAction.ChangeLook(0).gfxId()).isZero();
        assertThatThrownBy(() -> new AnswerAction.ChangeLook(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new AnswerAction.Gamble(2, 0, 1).prize()).isZero();
        assertThatThrownBy(() -> new AnswerAction.Gamble(2, -1, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new AnswerAction.Pay(0, List.of(), OptionalInt.empty(), OptionalInt.empty()).kamas()).isZero();
        assertThatThrownBy(() -> new AnswerAction.Pay(-1, List.of(), OptionalInt.empty(), OptionalInt.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aDrawNeedsALotAndAFightAMonster() {
        assertThatThrownBy(() -> new AnswerAction.GiveOneOf(List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AnswerAction.StartFight(List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThat(new AnswerAction.StartFight(31, 2).fight().monsters()).containsExactly(new SummonedMonster(31, 2));
    }

    @Test
    void aPlayerPaysOnlyTheItemsAskedAtHisLevel() {
        AnswerAction.Pay pay = new AnswerAction.Pay(100, List.of(WHEAT, FROM_LEVEL_30), OptionalInt.of(7),
                OptionalInt.of(8), 3);

        assertThat(pay.forLevel(new Level(29)))
                .isEqualTo(new AnswerAction.Pay(100, List.of(WHEAT), OptionalInt.of(7), OptionalInt.of(8), 3));
        assertThat(pay.forLevel(new Level(30))).isEqualTo(pay);
    }

    @Test
    void aPriceInTheCurrencyOfTheNpcBecomesARequiredItem() {
        AnswerAction.Pay pay = new AnswerAction.Pay(100, List.of(WHEAT), OptionalInt.of(7), OptionalInt.of(8), 3);

        assertThat(pay.in(9000)).isEqualTo(new AnswerAction.Pay(100,
                List.of(WHEAT, new DialogPassage.RequiredItem(9000, 3, true)), OptionalInt.of(7), OptionalInt.of(8)));
    }

    @Test
    void aPriceWithoutCurrencyStaysAsItIs() {
        AnswerAction.Pay pay = new AnswerAction.Pay(100, List.of(WHEAT), OptionalInt.empty(), OptionalInt.empty());

        assertThat(pay.ownCurrency()).isZero();
        assertThat(pay.in(9000)).isSameAs(pay);
    }
}
