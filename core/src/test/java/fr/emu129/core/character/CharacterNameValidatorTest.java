package fr.emu129.core.character;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CharacterNameValidatorTest {

    @Test
    void acceptsTypicalNames() {
        assertThat(CharacterNameValidator.isValid("Rawz")).isTrue();
        assertThat(CharacterNameValidator.isValid("bou-tal")).isTrue();
    }

    @Test
    void rejectsBadNames() {
        assertThat(CharacterNameValidator.isValid("a")).isFalse();
        assertThat(CharacterNameValidator.isValid("ab-cd-ef")).isFalse();
        assertThat(CharacterNameValidator.isValid("-abc")).isFalse();
        assertThat(CharacterNameValidator.isValid("abccc")).isFalse();
        assertThat(CharacterNameValidator.isValid("Élodie")).isFalse();
        assertThat(CharacterNameValidator.isValid("SuperAdmin")).isFalse();
        assertThat(CharacterNameValidator.isValid("abcdefghijklmnopqrstu")).isFalse();
    }

    @Test
    void normalizesCase() {
        assertThat(CharacterNameValidator.normalize("bOU-tAL")).isEqualTo("Bou-Tal");
    }
}
