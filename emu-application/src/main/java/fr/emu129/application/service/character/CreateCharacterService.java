package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import fr.emu129.application.port.in.character.CreateCharacterCommand;
import fr.emu129.application.port.in.character.CreateCharacterResult;
import fr.emu129.application.port.in.character.CreateCharacterUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterCreated;
import fr.emu129.domain.character.CharacterCreating;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.CharacterRules;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.StartingConditions;
import fr.emu129.domain.world.MapPosition;

public final class CreateCharacterService implements CreateCharacterUseCase {

    private final CharacterRepository characters;
    private final DomainEventPublisher events;
    private final CharacterRules rules;
    private final Function<Breed, MapPosition> starts;
    private final ExperienceRepository experience;
    private final CharacterCounts counts;
    private final ToIntFunction<AccountId> slots;

    /**
     * @param starts où commence chaque classe
     * @param slots  combien de personnages peut avoir un compte
     */
    public CreateCharacterService(CharacterRepository characters, DomainEventPublisher events, CharacterRules rules,
                                  Function<Breed, MapPosition> starts, ExperienceRepository experience,
                                  CharacterCounts counts, ToIntFunction<AccountId> slots) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.events = Objects.requireNonNull(events, "events");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.starts = Objects.requireNonNull(starts, "starts");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.counts = Objects.requireNonNull(counts, "counts");
        this.slots = Objects.requireNonNull(slots, "slots");
    }

    /** Synchronisé : deux créations simultanées ne doivent pas obtenir le même nom. */
    @Override
    public synchronized CreateCharacterResult createCharacter(CreateCharacterCommand command) {
        Optional<CharacterName> name = CharacterName.parse(command.name());
        if (name.isEmpty()) {
            return new CreateCharacterResult.InvalidName();
        }
        if (characters.existsByName(name.get())) {
            return new CreateCharacterResult.NameAlreadyTaken();
        }
        if (characters.countByAccount(command.accountId()) >= slots.applyAsInt(command.accountId())) {
            return new CreateCharacterResult.AccountFull();
        }
        Optional<Breed> breed = Breed.fromId(command.breedId());
        Optional<Gender> gender = Gender.fromId(command.genderId());
        if (breed.isEmpty() || gender.isEmpty()) {
            return new CreateCharacterResult.InvalidAppearance();
        }

        CharacterCreating creating = events.publish(new CharacterCreating(
                command.accountId(), name.get(), breed.get(), gender.get(),
                new StartingConditions(starts.apply(breed.get()), rules.startLevel(), rules.startKamas())));
        if (creating.isVetoed()) {
            return new CreateCharacterResult.Vetoed(creating.vetoReason());
        }

        StartingConditions start = creating.startingConditions();
        Colors colors = new Colors(Color.of(command.primaryColor()), Color.of(command.secondaryColor()),
                Color.of(command.tertiaryColor()));
        PlayerCharacter created = characters.add(new CharacterDraft(command.accountId(), name.get(), breed.get(),
                gender.get(), start.level(), Progress.startingAt(start.level(), experience.load(), rules.levelGains()),
                colors, start.kamas(), start.position()));
        counts.refresh(command.accountId());
        events.publish(new CharacterCreated(created));
        return new CreateCharacterResult.Created(created);
    }
}
