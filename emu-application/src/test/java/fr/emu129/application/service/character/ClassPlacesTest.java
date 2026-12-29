package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.world.ClassStatue;
import fr.emu129.domain.world.MapPosition;

class ClassPlacesTest {

    private static final MapPosition SHARED = new MapPosition(7411, 311);

    private final Map<Breed, ClassStatue> statues = Arrays.stream(Breed.values()).collect(Collectors.toMap(
            Function.identity(), breed -> new ClassStatue(new MapPosition(100 + breed.id(), 1),
                    new MapPosition(200 + breed.id(), 2))));

    @Test
    void eachClassGoesToItsOwnStatue() {
        ClassPlaces places = new ClassPlaces(statues, Optional.empty(), Optional.empty());

        assertThat(Breed.values()).allSatisfy(breed -> {
            assertThat(places.start(breed)).isEqualTo(new MapPosition(100 + breed.id(), 1));
            assertThat(places.incarnam(breed)).isEqualTo(places.start(breed));
            assertThat(places.astrub(breed)).isEqualTo(new MapPosition(200 + breed.id(), 2));
        });
    }

    @Test
    void aServerCanSendEveryClassToTheSamePlace() {
        ClassPlaces places = new ClassPlaces(statues, Optional.of(SHARED), Optional.empty());

        assertThat(places.start(Breed.IOP)).isEqualTo(SHARED);
        assertThat(places.incarnam(Breed.IOP)).isEqualTo(new MapPosition(108, 1));
        assertThat(new ClassPlaces(statues, Optional.empty(), Optional.of(SHARED)).incarnam(Breed.IOP))
                .isEqualTo(SHARED);
    }

    @Test
    void noClassCanBeForgotten() {
        statues.remove(Breed.PANDAWA);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ClassPlaces(statues, Optional.empty(), Optional.empty()))
                .withMessageContaining("PANDAWA");
    }
}
