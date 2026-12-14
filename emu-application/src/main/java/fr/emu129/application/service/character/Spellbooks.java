package fr.emu129.application.service.character;

import java.util.Objects;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;

/** Les sorts des personnages, toujours à jour de ce que leur classe leur donne à leur niveau. */
public final class Spellbooks {

    private final SpellbookRepository spellbooks;
    private final BreedRepository breeds;

    public Spellbooks(SpellbookRepository spellbooks, BreedRepository breeds) {
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.breeds = Objects.requireNonNull(breeds, "breeds");
    }

    /** Sorts du personnage ; ceux que sa classe lui donne à son niveau et qu'il n'a pas encore sont appris. */
    public Spellbook of(PlayerCharacter character) {
        Spellbook.Learning learning = spellbooks.load(character.id())
                .learnAvailable(progressionOf(character), character.level());
        if (!learning.learned().isEmpty()) {
            spellbooks.save(character.id(), learning.spellbook());
        }
        return learning.spellbook();
    }

    public BreedProgression progressionOf(PlayerCharacter character) {
        return breeds.progressionOf(character.breed());
    }

    public Spellbook load(CharacterId owner) {
        return spellbooks.load(owner);
    }

    public void save(CharacterId owner, Spellbook spellbook) {
        spellbooks.save(owner, spellbook);
    }
}
