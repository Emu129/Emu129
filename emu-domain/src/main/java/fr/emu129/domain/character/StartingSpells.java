package fr.emu129.domain.character;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

/** Les trois sorts que chaque classe connaît dès le niveau 1, rangés dans les cases 1 à 3 de la barre. */
public final class StartingSpells {

    private static final Map<Breed, List<Integer>> SPELLS = new EnumMap<>(Map.ofEntries(
            Map.entry(Breed.FECA, List.of(3, 6, 17)),
            Map.entry(Breed.OSAMODAS, List.of(34, 21, 23)),
            Map.entry(Breed.ENUTROF, List.of(51, 43, 41)),
            Map.entry(Breed.SRAM, List.of(61, 72, 65)),
            Map.entry(Breed.XELOR, List.of(82, 81, 83)),
            Map.entry(Breed.ECAFLIP, List.of(102, 103, 105)),
            Map.entry(Breed.ENIRIPSA, List.of(125, 128, 121)),
            Map.entry(Breed.IOP, List.of(143, 141, 142)),
            Map.entry(Breed.CRA, List.of(161, 169, 164)),
            Map.entry(Breed.SADIDA, List.of(183, 200, 193)),
            Map.entry(Breed.SACRIER, List.of(432, 431, 434)),
            Map.entry(Breed.PANDAWA, List.of(686, 692, 687))));

    private StartingSpells() {
    }

    public static List<SpellSlot> of(Breed breed) {
        Objects.requireNonNull(breed, "breed");
        List<Integer> spells = SPELLS.get(breed);
        return IntStream.range(0, spells.size())
                .mapToObj(index -> new SpellSlot(spells.get(index), 1, index + 1))
                .toList();
    }
}
