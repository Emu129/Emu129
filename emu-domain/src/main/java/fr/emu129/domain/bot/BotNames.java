package fr.emu129.domain.bot;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.domain.character.CharacterName;

/** Des noms comme en portent les joueurs : quelques syllabes, parfois un tiret. */
public final class BotNames {

    private static final List<String> STARTS = List.of("al", "ar", "bal", "bou", "bra", "cal", "cra", "dar", "dra",
            "el", "eni", "fa", "fel", "fro", "gal", "gri", "hel", "ili", "iop", "jo", "kal", "kra", "ky", "lae", "lo",
            "mal", "mor", "my", "na", "nor", "oli", "or", "pan", "py", "ra", "ro", "sa", "shi", "sra", "tal", "tho",
            "ul", "va", "vel", "wa", "xe", "ya", "za", "zy");
    private static final List<String> MIDDLES = List.of("", "", "", "ba", "da", "do", "fi", "ga", "ka", "la", "li",
            "lo", "ma", "mi", "na", "ne", "ra", "ri", "ro", "sha", "ta", "the", "vi", "za");
    private static final List<String> ENDS = List.of("ban", "bur", "dan", "dil", "dor", "drim", "fen", "gan", "gor",
            "gus", "kan", "kor", "lia", "lin", "lys", "mir", "nah", "nir", "nox", "phis", "ran", "rel", "rion", "ris",
            "sha", "sor", "tan", "thas", "tor", "vann", "ven", "vyr", "wen", "xar", "yr", "zed", "zor");
    private static final int DASH_ONE_IN = 6;

    private final RandomGenerator random;

    public BotNames(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    public CharacterName next() {
        while (true) {
            String dash = random.nextInt(DASH_ONE_IN) == 0 ? "-" : "";
            String candidate = pick(STARTS) + pick(MIDDLES) + dash + pick(ENDS);
            if (CharacterName.isValid(candidate)) {
                return new CharacterName(candidate);
            }
        }
    }

    private String pick(List<String> syllables) {
        return syllables.get(random.nextInt(syllables.size()));
    }
}
