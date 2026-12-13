package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;

class PlayerCharacterTest {

    private static PlayerCharacter characterAtLevel(int level) {
        return new PlayerCharacter(new CharacterId(1), new AccountId(1), new CharacterName("Iopette"), Breed.IOP,
                Gender.FEMALE, new Level(level), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, 1));
    }

    @Test
    void skinCombinesBreedAndGender() {
        assertThat(characterAtLevel(1).skin()).isEqualTo(81);
    }

    @Test
    void secretAnswerIsRequiredFromLevel20() {
        assertThat(characterAtLevel(19).requiresSecretAnswerForDeletion()).isFalse();
        assertThat(characterAtLevel(20).requiresSecretAnswerForDeletion()).isTrue();
    }

    @Test
    void outOfRangeColorsFallBackToDefault() {
        assertThat(Color.of(-1).isDefault()).isTrue();
        assertThat(Color.of(0x1000000).isDefault()).isTrue();
        assertThat(Color.of(0xFF0000).rgb()).hasValue(0xFF0000);
    }
}
