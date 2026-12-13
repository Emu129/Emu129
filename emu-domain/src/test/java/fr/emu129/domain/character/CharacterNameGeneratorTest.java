package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.SplittableRandom;

import org.junit.jupiter.api.RepeatedTest;

class CharacterNameGeneratorTest {

    private final CharacterNameGenerator generator = new CharacterNameGenerator(new SplittableRandom());

    @RepeatedTest(50)
    void alwaysProducesValidNames() {
        assertThat(CharacterName.isValid(generator.next().value())).isTrue();
    }
}
