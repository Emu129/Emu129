package fr.emu129.domain.character;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/** Fabrique des noms plausibles à partir de syllabes, pour le bouton « nom aléatoire ». */
public final class CharacterNameGenerator {

    private static final List<String> PREFIXES =
            List.of("ka", "zo", "mi", "ra", "tal", "bou", "fen", "gra", "lu", "vo", "sha", "dri");
    private static final List<String> MIDDLES = List.of("", "ri", "la", "mo", "ne", "ta", "go", "ki");
    private static final List<String> SUFFIXES = List.of("x", "n", "ria", "thas", "lin", "dor", "mos", "zor", "ka", "pou");

    private final RandomGenerator random;

    public CharacterNameGenerator(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    public CharacterName next() {
        while (true) {
            String candidate = pick(PREFIXES) + pick(MIDDLES) + pick(SUFFIXES);
            if (CharacterName.isValid(candidate)) {
                return new CharacterName(candidate);
            }
        }
    }

    private String pick(List<String> syllables) {
        return syllables.get(random.nextInt(syllables.size()));
    }
}
