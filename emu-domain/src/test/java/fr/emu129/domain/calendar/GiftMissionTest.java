package fr.emu129.domain.calendar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Set;

import org.junit.jupiter.api.Test;

/** Les missions de Félix Nowel et les caisses que rendent les voleurs. */
class GiftMissionTest {

    @Test
    void aMissionSuitsTheLevelsItIsMadeFor() {
        GiftMission mission = new GiftMission(495, 147, 20, 50);

        assertThat(mission.suits(19)).isFalse();
        assertThat(mission.suits(20)).isTrue();
        assertThat(mission.suits(50)).isTrue();
        assertThat(mission.suits(51)).isFalse();
        assertThat(new GiftMission(495, 147, 1, 1).suits(1)).isTrue();
        assertThatIllegalArgumentException().isThrownBy(() -> new GiftMission(495, 147, 0, 50));
        assertThatIllegalArgumentException().isThrownBy(() -> new GiftMission(495, 147, 50, 49));
    }

    @Test
    void theCostumeOfFatherChristmasMakesTheCrateBigger() {
        assertThat(StolenCrate.rendered(Set.of(2411))).isEqualTo(StolenCrate.SMALL);
        assertThat(StolenCrate.rendered(Set.of(8334, 2411))).isEqualTo(StolenCrate.ORDINARY);
        assertThat(StolenCrate.rendered(Set.of(8333))).isEqualTo(StolenCrate.ORDINARY);
        assertThat(StolenCrate.rendered(Set.of(8334, 8333))).isEqualTo(StolenCrate.LARGE);
        assertThat(StolenCrate.LARGE.templateId()).isEqualTo(10919);
        assertThat(StolenCrate.LARGE.giftTemplateId()).isEqualTo(10914);
    }
}
