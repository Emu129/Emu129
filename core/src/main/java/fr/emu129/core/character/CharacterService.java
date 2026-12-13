package fr.emu129.core.character;

import java.util.List;
import java.util.Optional;

import fr.emu129.core.event.EventBus;

/** Règles de gestion des personnages : liste, création, suppression, sélection. */
public final class CharacterService {

    /** À partir de ce niveau, la suppression demande la réponse à la question secrète. */
    public static final int SECRET_ANSWER_LEVEL = 20;

    private final CharacterRepository characters;
    private final EventBus events;
    private final StartSettings start;

    public CharacterService(CharacterRepository characters, EventBus events, StartSettings start) {
        this.characters = characters;
        this.events = events;
        this.start = start;
    }

    public List<GameCharacter> list(long accountId) {
        return characters.findByAccount(accountId);
    }

    public synchronized CreationResult create(long accountId, String rawName, int breedId, int sex,
                                              int color1, int color2, int color3) {
        if (!CharacterNameValidator.isValid(rawName)) {
            return new CreationResult.InvalidName();
        }
        String name = CharacterNameValidator.normalize(rawName);
        if (characters.existsByName(name)) {
            return new CreationResult.NameTaken();
        }
        if (characters.countByAccount(accountId) >= start.maxCharactersPerAccount()) {
            return new CreationResult.AccountFull();
        }
        Optional<Breed> breed = Breed.fromId(breedId);
        if (breed.isEmpty() || (sex != 0 && sex != 1)) {
            return new CreationResult.Refused("classe ou sexe inconnu");
        }

        CharacterCreating creating = events.publish(new CharacterCreating(accountId, name, breed.get(), sex, start));
        if (creating.isCancelled()) {
            return new CreationResult.Refused(creating.cancelReason());
        }

        GameCharacter created = characters.insert(new NewCharacter(
                accountId, name, breed.get(), sex, creating.level(), breed.get().defaultGfx(sex),
                sanitizeColor(color1), sanitizeColor(color2), sanitizeColor(color3),
                creating.kamas(), creating.mapId(), creating.cellId()));
        events.publish(new CharacterEvents.Created(created));
        return new CreationResult.Created(created);
    }

    /** Supprime le personnage s'il appartient au compte et, au-delà du niveau 20, si la réponse secrète est bonne. */
    public boolean delete(long accountId, long characterId, String answer, String expectedAnswer) {
        Optional<GameCharacter> found = owned(accountId, characterId);
        if (found.isEmpty()) {
            return false;
        }
        GameCharacter character = found.get();
        if (character.level() >= SECRET_ANSWER_LEVEL
                && (expectedAnswer == null || !expectedAnswer.equalsIgnoreCase(answer == null ? "" : answer.trim()))) {
            return false;
        }
        characters.delete(characterId);
        events.publish(new CharacterEvents.Deleted(character));
        return true;
    }

    public Optional<GameCharacter> select(long accountId, long characterId) {
        Optional<GameCharacter> found = owned(accountId, characterId);
        found.ifPresent(c -> events.publish(new CharacterEvents.Selected(c)));
        return found;
    }

    private Optional<GameCharacter> owned(long accountId, long characterId) {
        return characters.findById(characterId).filter(c -> c.accountId() == accountId);
    }

    private static int sanitizeColor(int color) {
        return color < 0 || color > 0xFFFFFF ? -1 : color;
    }
}
