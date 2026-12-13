package fr.emu129.application.service.character;

import java.util.Objects;

import fr.emu129.application.port.in.character.SuggestCharacterNameUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.CharacterNameGenerator;

public final class SuggestCharacterNameService implements SuggestCharacterNameUseCase {

    private static final int MAX_ATTEMPTS = 50;

    private final CharacterNameGenerator generator;
    private final CharacterRepository characters;

    public SuggestCharacterNameService(CharacterNameGenerator generator, CharacterRepository characters) {
        this.generator = Objects.requireNonNull(generator, "generator");
        this.characters = Objects.requireNonNull(characters, "characters");
    }

    /** Propose un nom libre ; après 50 essais, rend le dernier même s'il est pris (le client le signalera). */
    @Override
    public CharacterName suggestName() {
        CharacterName candidate = generator.next();
        for (int attempt = 1; attempt < MAX_ATTEMPTS && characters.existsByName(candidate); attempt++) {
            candidate = generator.next();
        }
        return candidate;
    }
}
