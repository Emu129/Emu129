package fr.emu129.domain.mount;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

/** Les capacités d'une monture et leurs numéros dans le jeu. */
class MountAbilityTest {

    @Test
    void abilitiesAreNumberedFromOne() {
        assertThat(MountAbility.TIRELESS.id()).isEqualTo(1);
        assertThat(MountAbility.CHAMELEON.id()).isEqualTo(9);
        assertThat(Arrays.stream(MountAbility.values()).allMatch(
                ability -> MountAbility.fromId(ability.id()).orElseThrow() == ability)).isTrue();
    }

    @Test
    void anUnknownNumberIsNoAbility() {
        assertThat(MountAbility.fromId(0)).isEmpty();
        assertThat(MountAbility.fromId(10)).isEmpty();
        assertThat(MountAbility.fromId(-1)).isEmpty();
    }

    @Test
    void eachAbilityHasItsName() {
        assertThat(MountAbility.WISE.label()).isEqualTo("Sage");
        assertThat(MountAbility.CARRIER.label()).isEqualTo("Porteuse");
        assertThat(Arrays.stream(MountAbility.values()).map(MountAbility::label).distinct()).hasSize(9);
    }
}
