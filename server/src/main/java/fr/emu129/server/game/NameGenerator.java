package fr.emu129.server.game;

import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Component;

import fr.emu129.core.character.CharacterNameValidator;
import fr.emu129.core.character.CharacterRepository;

/** Noms aléatoires pour le bouton « dé » de l'écran de création (paquet AP). */
@Component
public class NameGenerator {

    private static final String[] START = {"ka", "zo", "mi", "ra", "tal", "bou", "fen", "gra", "lu", "vo", "sha", "dri"};
    private static final String[] MIDDLE = {"", "ri", "la", "mo", "ne", "ta", "go", "ki"};
    private static final String[] END = {"x", "n", "ria", "thas", "lin", "dor", "mos", "zor", "ka", "pou"};

    private final CharacterRepository characters;

    public NameGenerator(CharacterRepository characters) {
        this.characters = characters;
    }

    public String next() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 50; attempt++) {
            String raw = START[r.nextInt(START.length)] + MIDDLE[r.nextInt(MIDDLE.length)] + END[r.nextInt(END.length)];
            if (CharacterNameValidator.isValid(raw)) {
                String name = CharacterNameValidator.normalize(raw);
                if (!characters.existsByName(name)) {
                    return name;
                }
            }
        }
        return "Aventurier";
    }
}
