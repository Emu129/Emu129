package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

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
    private final SpellBarRule bar;
    private volatile Function<CharacterId, Optional<Spellbook>> incarnations = owner -> Optional.empty();

    public Spellbooks(SpellbookRepository spellbooks, BreedRepository breeds) {
        this(spellbooks, breeds, SpellBarRule.NONE);
    }

    public Spellbooks(SpellbookRepository spellbooks, BreedRepository breeds, SpellBarRule bar) {
        this.bar = Objects.requireNonNull(bar, "bar");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.breeds = Objects.requireNonNull(breeds, "breeds");
    }

    /** @param spellbookOf sorts de l'incarnation que donne à un personnage l'arme qu'il porte */
    public void incarnateWith(Function<CharacterId, Optional<Spellbook>> spellbookOf) {
        incarnations = Objects.requireNonNull(spellbookOf, "spellbookOf");
    }

    public boolean isIncarnated(CharacterId owner) {
        return incarnations.apply(owner).isPresent();
    }

    /** Ce que le client montre : les sorts de son incarnation, ou les siens que voici. */
    public Spellbook shown(CharacterId owner, Spellbook own) {
        return incarnations.apply(owner).orElse(own);
    }

    /** Sorts du personnage ; ceux que sa classe lui donne à son niveau et qu'il n'a pas encore sont appris. */
    public Spellbook of(PlayerCharacter character) {
        Spellbook known = spellbooks.load(character.id());
        Spellbook current = bar.arrange(
                known.learnAvailable(progressionOf(character), character.level()).spellbook());
        if (!current.equals(known)) {
            spellbooks.save(character.id(), current);
        }
        return current;
    }

    public BreedProgression progressionOf(PlayerCharacter character) {
        return breeds.progressionOf(character.breed());
    }

    public Spellbook load(CharacterId owner) {
        return spellbooks.load(owner);
    }

    /** @return les sorts enregistrés : la barre a pu être corrigée */
    public Spellbook save(CharacterId owner, Spellbook spellbook) {
        Spellbook kept = bar.arrange(spellbook);
        spellbooks.save(owner, kept);
        return kept;
    }
}
