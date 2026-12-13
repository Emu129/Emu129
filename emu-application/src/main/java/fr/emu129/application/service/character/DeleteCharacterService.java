package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.character.DeleteCharacterCommand;
import fr.emu129.application.port.in.character.DeleteCharacterResult;
import fr.emu129.application.port.in.character.DeleteCharacterUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.domain.character.CharacterDeleted;
import fr.emu129.domain.character.PlayerCharacter;

public final class DeleteCharacterService implements DeleteCharacterUseCase {

    private final CharacterRepository characters;
    private final DomainEventPublisher events;

    public DeleteCharacterService(CharacterRepository characters, DomainEventPublisher events) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.events = Objects.requireNonNull(events, "events");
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
        characters.remove(character.id());
        events.publish(new CharacterDeleted(character));
        return new DeleteCharacterResult.Deleted();
    }
}
