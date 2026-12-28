package fr.emu129.domain.conquest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;

class ConquestTest {

    private static final Instant NOON = Instant.parse("2026-12-27T12:00:00Z");
    private static final Prism PRISM = new Prism(new PrismId(3), 10, Alignment.BONTA, new MapPosition(7411, 300), 0,
            NOON);

    @ParameterizedTest
    @CsvSource({"100, 2", "83, 2", "82, 3", "50, 4", "49, 5", "20, 11", "10, 22", "9, 25", "0, 25"})
    void theFewerTheyAreTheMoreTheyEarn(int worldShare, int base) {
        assertThat(ConquestBonus.baseFor(worldShare)).isEqualTo(base);
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "3, 1", "4, 2", "7, 3", "9, 3", "10, 4"})
    void theGradeMultipliesTheBonus(int grade, int multiplier) {
        assertThat(ConquestBonus.multiplierOf(grade)).isEqualTo(multiplier);
    }

    @Test
    void anEmptyWorldIsBalanced() {
        assertThat(new PowerBalance(0, 0).shareOf(Alignment.BONTA)).isEqualTo(50);
        assertThat(new PowerBalance(1, 3).shareOf(Alignment.BONTA)).isEqualTo(25);
        assertThat(new PowerBalance(1, 3).isAgainst(Alignment.BONTA)).isTrue();
        assertThat(new PowerBalance(2, 2).isAgainst(Alignment.BRAKMAR)).isFalse();
        assertThat(new PowerBalance(2, 2).shareOf(Alignment.NEUTRAL)).isZero();
    }

    @Test
    void aPrismGrowsWithItsHonourAndStartsAgainWhenTaken() {
        assertThat(PRISM.level()).isEqualTo(1);
        assertThat(PRISM.gainingHonour(1500).level()).isEqualTo(3);
        assertThat(PRISM.gainingHonour(100_000).level()).isEqualTo(Prism.MAX_LEVEL);
        Prism taken = PRISM.gainingHonour(1500).takenBy(Alignment.BRAKMAR, NOON.plusSeconds(5));
        assertThat(taken.honour()).isZero();
        assertThat(taken.monsterId()).isEqualTo(1112);
        assertThat(PRISM.isProtectedAt(NOON.plus(Prism.PROTECTION).minusMillis(1))).isTrue();
        assertThat(PRISM.isProtectedAt(NOON.plus(Prism.PROTECTION))).isFalse();
    }

    @Test
    void actorsOfPrismsAreNotThoseOfOthers() {
        assertThat(PRISM.id().actorId()).isEqualTo(-150_003);
        assertThat(PrismId.ofActor(-150_003)).contains(PRISM.id());
        assertThat(PrismId.ofActor(-150_000)).isEmpty();
        assertThat(PrismId.ofActor(-200_003)).as("a tax collector").isEmpty();
        assertThat(PrismId.ofActor(12)).isEmpty();
        assertThatThrownBy(() -> new PrismId(50_000)).isInstanceOf(IllegalArgumentException.class);
    }
}
