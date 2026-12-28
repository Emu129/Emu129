package fr.emu129.domain.hunt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.HuntMark;
import fr.emu129.domain.item.ItemEffect;

class HuntTest {

    private static final Instant NOON = Instant.parse("2026-12-28T12:00:00Z");
    private static final Allegiance WHITE = Allegiance.joining(Alignment.BONTA).showingWings();
    private static final Allegiance DARK = Allegiance.joining(Alignment.BRAKMAR).showingWings();

    @Test
    void onlyVisibleEnemiesOfTheSameStrengthAreHunted() {
        assertThat(HuntRules.canHunt(100, WHITE, 80, DARK)).isTrue();
        assertThat(HuntRules.canHunt(100, DARK, 120, WHITE)).isTrue();
        assertThat(HuntRules.canHunt(100, WHITE, 79, DARK)).isFalse();
        assertThat(HuntRules.canHunt(100, WHITE, 100, WHITE)).isFalse();
        assertThat(HuntRules.canHunt(100, WHITE, 100, DARK.hidingWings())).isFalse();
        assertThat(HuntRules.canHunt(100, WHITE.hidingWings(), 100, DARK)).isFalse();
        assertThat(HuntRules.canHunt(50, WHITE, 49, DARK)).isFalse();
        assertThat(HuntRules.canHunt(100, Allegiance.joining(Alignment.MERCENARY).showingWings(), 100, DARK)).isFalse();
    }

    @Test
    void scrollsOfMercenariesFindEveryCitizen() {
        assertThat(HuntRules.canSearchFor(Alignment.BONTA, Alignment.BRAKMAR)).isTrue();
        assertThat(HuntRules.canSearchFor(Alignment.BONTA, Alignment.BONTA)).isFalse();
        assertThat(HuntRules.canSearchFor(Alignment.MERCENARY, Alignment.BONTA)).isTrue();
        assertThat(HuntRules.canSearchFor(Alignment.MERCENARY, Alignment.NEUTRAL)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"49, 0", "50, 97500", "59, 97500", "149, 975000", "154, 1140000", "155, 1320000", "200, 4500000"})
    void theLevelSetsTheExperience(int level, long experience) {
        assertThat(HuntRules.hunterExperience(level)).isEqualTo(experience);
        assertThat(HuntRules.targetExperience(level)).isEqualTo(experience / 2);
    }

    @Test
    void aContractIsFollowedByARest() {
        Hunt hunt = Hunt.starting(new CharacterId(1), new CharacterId(2), NOON).ended(Hunt.Outcome.LOST);

        assertThat(hunt.untilNextContract(NOON.plusSeconds(60))).isEqualTo(Duration.ofMinutes(9));
        assertThat(hunt.untilNextContract(NOON.plusSeconds(601))).isZero();
        assertThat(hunt.restsTarget(NOON.plusSeconds(86_399))).isTrue();
        assertThat(hunt.restsTarget(NOON.plusSeconds(86_400))).isFalse();
        assertThatThrownBy(() -> Hunt.starting(new CharacterId(1), new CharacterId(1), NOON))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aMarkCarriesTheNameToSearchFor() {
        List<ItemEffect> mark = HuntMark.of("Sombre", 87, DARK);

        assertThat(mark.stream().flatMap(effect -> HuntMark.nameIn(effect).stream())).containsExactly("Sombre");
        assertThat(mark).contains(ItemEffect.fixed(HuntMark.LEVEL_EFFECT, 87),
                ItemEffect.fixed(HuntMark.ALIGNMENT_EFFECT, 2), ItemEffect.fixed(HuntMark.GRADE_EFFECT, DARK.grade()));
        assertThat(HuntMark.nameIn(new ItemEffect(HuntMark.NAME_EFFECT, 0, 0))).isEmpty();
    }
}
