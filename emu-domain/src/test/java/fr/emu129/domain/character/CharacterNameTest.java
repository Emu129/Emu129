package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CharacterNameTest {

    @Test
    void normalizesCaseLikeTheGame() {
        assertThat(new CharacterName("bOU-tAL").value()).isEqualTo("Bou-Tal");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Rawz", "bou-tal", "Ab"})
    void acceptsValidNames(String raw) {
        assertThat(CharacterName.parse(raw)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "ab-cd-ef", "-abc", "abc-", "abccc", "Élodie", "SuperAdmin", "abcdefghijklmnopqrstu", "a b"})
    void rejectsInvalidNames(String raw) {
        assertThat(CharacterName.parse(raw)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"[Admin]Bou-Tal", "SuperAdmin", "Élodie", "ab-cd-ef", "[MJ]Rawz"})
    void staffNamesAreFreeAndKeptAsTyped(String raw) {
        assertThat(CharacterName.parseStaffName(raw)).hasValueSatisfying(
                name -> assertThat(name.value()).isEqualTo(raw));
    }

    @Test
    void staffNamesStillFollowTheGameRulesWhenTheyCan() {
        assertThat(CharacterName.parseStaffName("bOU-tAL").orElseThrow().value()).isEqualTo("Bou-Tal");
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "abcdefghijklmnopqrstu", "a b", "Bou;Tal", "Bou|Tal", "a,b", "<b>Rawz</b>",
            "[]", "12"})
    void rejectsNamesThePacketsCannotCarry(String raw) {
        assertThat(CharacterName.parseStaffName(raw)).isEmpty();
        assertThatThrownBy(() -> new CharacterName(raw)).isInstanceOf(IllegalArgumentException.class);
    }
}
