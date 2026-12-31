package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import fr.emu129.application.port.in.character.DeleteCharacterCommand;
import fr.emu129.application.port.in.character.DeleteCharacterResult;
import fr.emu129.application.port.in.character.DeleteCharacterUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.domain.character.CharacterDeleted;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

public final class DeleteCharacterService implements DeleteCharacterUseCase {

    private final CharacterRepository characters;
    private final DomainEventPublisher events;
    private final CharacterCounts counts;
    private final Consumer<CharacterId> deletion;

    /** @param deletion retire le personnage du jeu */
    public DeleteCharacterService(CharacterRepository characters, DomainEventPublisher events,
                                  CharacterCounts counts, Consumer<CharacterId> deletion) {
        this.deletion = Objects.requireNonNull(deletion, "deletion");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.events = Objects.requireNonNull(events, "events");
        this.counts = Objects.requireNonNull(counts, "counts");
    }

    @Override
    public DeleteCharacterResult deleteCharacter(DeleteCharacterCommand command) {
        Optional<PlayerCharacter> found = characters.findById(command.characterId())
                .filter(character -> character.belongsTo(command.account().id()));
        if (found.isEmpty()) {
            return new DeleteCharacterResult.NotFound();
        }
        PlayerCharacter character = found.get();
        if (character.requiresSecretAnswerForDeletion()
                && !command.account().secretChallenge().isAnsweredBy(command.secretAnswer())) {
            return new DeleteCharacterResult.WrongSecretAnswer();
        }
        deletion.accept(character.id());
        counts.refresh(command.account().id());
        events.publish(new CharacterDeleted(character));
        return new DeleteCharacterResult.Deleted();
    }
}
