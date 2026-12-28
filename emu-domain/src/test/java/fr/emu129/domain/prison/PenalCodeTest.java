package fr.emu129.domain.prison;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;

/** Les prisons des deux cités, la peine de chaque grade et ce qu'il en reste à purger. */
class PenalCodeTest {

    private static final Instant NOON = Instant.parse("2026-01-01T12:00:00Z");
    private static final Prison BONTA = new Prison(Alignment.BONTA, new MapPosition(6164, 236), 501, 900);
    private static final Prison BRAKMAR = new Prison(Alignment.BRAKMAR, new MapPosition(6171, 240), 502, 901);
    private static final PenalCode CODE = new PenalCode(List.of(BONTA, BRAKMAR),
            Map.of(1, new Sentence(Duration.ofMinutes(10), 801), 2, new Sentence(Duration.ofMinutes(30), 802)));

    private static Prisoner prisoner(Alignment city, int grade) {
        return new Prisoner(new CharacterId(7), city, grade, NOON);
    }

    @Test
    void eachCityHasItsPrisonAndNoOtherCampHasOne() {
        assertThat(CODE.prisonOf(Alignment.BONTA)).contains(BONTA);
        assertThat(CODE.prisonOf(Alignment.BRAKMAR)).contains(BRAKMAR);
        assertThat(CODE.prisonOf(Alignment.NEUTRAL)).isEmpty();
        assertThatThrownBy(() -> new Prison(Alignment.NEUTRAL, new MapPosition(1, 1), 1, 1))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("NEUTRAL");
    }

    @Test
    void aPrisonIsFoundByTheMapOfItsCell() {
        assertThat(CODE.prisonOn(6171)).contains(BRAKMAR);
        assertThat(CODE.prisonOn(6164)).contains(BONTA);
        assertThat(CODE.prisonOn(7411)).isEmpty();
        assertThat(BONTA.isOn(6164)).isTrue();
        assertThat(BONTA.isOn(6171)).isFalse();
    }

    @Test
    void theGuardSpeaksOfTheSentenceOrSaysThereIsNoHope() {
        assertThat(CODE.questionFor(prisoner(Alignment.BONTA, 1))).contains(801);
        assertThat(CODE.questionFor(prisoner(Alignment.BRAKMAR, 2))).contains(802);
        assertThat(CODE.questionFor(prisoner(Alignment.BONTA, 9))).contains(900);
        assertThat(CODE.questionFor(prisoner(Alignment.BRAKMAR, 9))).contains(901);
        assertThat(new PenalCode(List.of(BONTA), Map.of()).questionFor(prisoner(Alignment.BRAKMAR, 1))).isEmpty();
    }

    @Test
    void timeRunsUntilTheSentenceIsServed() {
        Prisoner jailed = prisoner(Alignment.BONTA, 1);

        assertThat(CODE.remaining(jailed, NOON)).contains(Duration.ofMinutes(10));
        assertThat(CODE.remaining(jailed, NOON.plus(Duration.ofMinutes(4)))).contains(Duration.ofMinutes(6));
        assertThat(CODE.remaining(jailed, NOON.plus(Duration.ofMinutes(10)))).contains(Duration.ZERO);
        assertThat(CODE.remaining(jailed, NOON.plus(Duration.ofHours(2)))).contains(Duration.ZERO);
        assertThat(CODE.remaining(prisoner(Alignment.BONTA, 9), NOON)).as("time will not free him").isEmpty();
    }

    @Test
    void aSentenceLastsSomeTime() {
        assertThatThrownBy(() -> new Sentence(Duration.ZERO, 801)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Sentence(Duration.ofMinutes(-1), 801))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PT-1M");
        assertThat(new Sentence(Duration.ofSeconds(1), 801).duration()).isEqualTo(Duration.ofSeconds(1));
    }
}
