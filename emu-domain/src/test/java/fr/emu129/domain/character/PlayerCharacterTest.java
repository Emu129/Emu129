package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.world.MapPosition;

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

    @Test
    void lifeFollowsMaximumLifeAndNeverDropsBelowOne() {
        PlayerCharacter wounded = characterAtLevel(1).withLifeLost(30);
        assertThat(Characteristics.of(wounded).maxLife()).isEqualTo(50);
        assertThat(Characteristics.of(wounded).life()).isEqualTo(20);
        assertThat(Characteristics.of(characterAtLevel(1).withLifeLost(500)).life()).isEqualTo(1);
        // Un niveau de plus : cinq points de vie de plus, ce qui manquait manque toujours.
        assertThat(Characteristics.of(wounded.atLevel(new Level(2), ExperienceTable.empty(), LevelGains.CLASSIC)).life())
                .isEqualTo(25);
    }

    @Test
    void goingBackDownALevelRestoresAllLife() {
        PlayerCharacter wounded = characterAtLevel(10).withLifeLost(30);
        assertThat(wounded.atLevel(new Level(5), ExperienceTable.empty(), LevelGains.CLASSIC).lifeLost()).isZero();
    }
}
