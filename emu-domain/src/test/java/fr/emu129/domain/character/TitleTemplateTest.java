package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Le texte d'un titre, avec ou sans ce qui le complète. */
class TitleTemplateTest {

    @Test
    void aPlainTitleIsShownAsIs() {
        TitleTemplate plain = new TitleTemplate(1, "Aventurier", 0, 0);

        assertThat(plain.needsParameter()).isFalse();
        assertThat(plain.describe("Tofu")).isEqualTo("Aventurier");
    }

    @Test
    void aTitleWithAMonsterNamesIt() {
        TitleTemplate hunter = new TitleTemplate(2, "Chasseur de %1", 0, TitleTemplate.MONSTER_PARAMETER);

        assertThat(hunter.needsParameter()).isTrue();
        assertThat(hunter.describe("Tofu")).isEqualTo("Chasseur de monstre Tofu");
    }

    @Test
    void anyOtherParameterIsWrittenOrLeftOpen() {
        TitleTemplate friend = new TitleTemplate(3, "Ami de %1", 0, 0);

        assertThat(friend.describe("Bob")).isEqualTo("Ami de Bob");
        assertThat(friend.describe("")).isEqualTo("Ami de …");
    }
}
