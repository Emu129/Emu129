package fr.emu129.application.fake;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapPosition;

public final class InMemoryCharacterRepository implements CharacterRepository {

    private final List<PlayerCharacter> characters = new ArrayList<>();
    private final Set<CharacterId> experienceLocks = new HashSet<>();
    private long nextId = 1;

    @Override
    public List<PlayerCharacter> findByAccount(AccountId accountId) {
        return characters.stream().filter(character -> character.belongsTo(accountId)).toList();
    }

    @Override
    public Optional<PlayerCharacter> findById(CharacterId id) {
        return characters.stream().filter(character -> character.id().equals(id)).findFirst();
    }

    @Override
    public Optional<PlayerCharacter> findByName(String name) {
        return characters.stream().filter(character -> character.name().value().equalsIgnoreCase(name)).findFirst();
    }

    @Override
    public boolean existsByName(CharacterName name) {
        return characters.stream().anyMatch(character -> character.name().value().equalsIgnoreCase(name.value()));
    }

    @Override
    public int countByAccount(AccountId accountId) {
        return findByAccount(accountId).size();
    }

    @Override
    public Map<AccountId, Integer> countByAccounts() {
        return characters.stream()
                .collect(Collectors.toMap(PlayerCharacter::accountId, character -> 1, Integer::sum));
    }

    @Override
    public PlayerCharacter add(CharacterDraft draft) {
        PlayerCharacter character = draft.withId(new CharacterId(nextId++));
        characters.add(character);
        return character;
    }

    /** Remet un personnage retiré, tel quel. */
    public void putBack(PlayerCharacter character) {
        characters.add(character);
    }

    public PlayerCharacter addBot(CharacterDraft draft) {
        PlayerCharacter bot = draft.withId(new CharacterId(CharacterId.FIRST_BOT + nextId++));
        characters.add(bot);
        return bot;
    }

    @Override
    public void remove(CharacterId id) {
        characters.removeIf(character -> character.id().equals(id));
    }

    /** Les positions sauvegardées, par personnage, pour les tests de déplacement. */
    private final Map<CharacterId, MapPosition> savedPositions = new HashMap<>();
    private final Map<CharacterId, Instant> restStarts = new HashMap<>();
    private final Map<CharacterId, Instant> alignmentChanges = new HashMap<>();

    @Override
    public void updatePosition(CharacterId id, MapPosition position) {
        savedPositions.put(id, position);
        characters.replaceAll(character -> character.id().equals(id) ? character.movedTo(position) : character);
    }

    @Override
    public void updateName(CharacterId id, CharacterName name) {
        characters.replaceAll(character -> character.id().equals(id) ? character.renamed(name) : character);
    }

    @Override
    public void updateAppearance(CharacterId id, Gender gender, Colors colors) {
        characters.replaceAll(character -> character.id().equals(id) ? character.redrawn(gender, colors) : character);
    }

    @Override
    public void updateBreed(CharacterId id, Breed breed) {
        characters.replaceAll(character -> !character.id().equals(id) ? character : new PlayerCharacter(id,
                character.accountId(), character.name(), breed, character.gender(), character.level(),
                character.progress(), character.colors(), character.kamas(), character.position(),
                character.baseCharacteristics(), character.lifeLost(), character.energy(), character.allegiance()));
    }

    @Override
    public void updateKamas(CharacterId id, Kamas kamas) {
        characters.replaceAll(character -> character.id().equals(id) ? character.withKamas(kamas) : character);
    }

    @Override
    public void updateProgression(PlayerCharacter updated) {
        characters.replaceAll(character -> character.id().equals(updated.id())
                ? new PlayerCharacter(character.id(), character.accountId(), character.name(), character.breed(),
                        character.gender(), updated.level(), updated.progress(), character.colors(),
                        character.kamas(), character.position(), updated.baseCharacteristics(), updated.lifeLost(),
                        character.energy(), character.allegiance())
                : character);
    }

    @Override
    public void updateLifeLost(CharacterId id, int lifeLost) {
        characters.replaceAll(character -> character.id().equals(id) ? character.withLifeLost(lifeLost) : character);
    }

    @Override
    public void updateEnergy(CharacterId id, Energy energy) {
        characters.replaceAll(character -> character.id().equals(id) ? character.withEnergy(energy) : character);
    }

    @Override
    public void updateAllegiance(CharacterId id, Allegiance allegiance) {
        characters.replaceAll(character -> character.id().equals(id) ? character.withAllegiance(allegiance) : character);
    }

    @Override
    public Optional<Instant> findAlignmentChange(CharacterId id) {
        return Optional.ofNullable(alignmentChanges.get(id));
    }

    @Override
    public void updateAlignmentChange(CharacterId id, Instant when) {
        alignmentChanges.put(id, when);
    }

    @Override
    public int countByAlignment(Alignment alignment) {
        return (int) characters.stream()
                .filter(character -> character.allegiance().alignment() == alignment).count();
    }

    @Override
    public Optional<Instant> findRestStart(CharacterId id) {
        return Optional.ofNullable(restStarts.get(id));
    }

    @Override
    public void updateRestStart(CharacterId id, Optional<Instant> since) {
        since.ifPresentOrElse(start -> restStarts.put(id, start), () -> restStarts.remove(id));
    }

    @Override
    public boolean isExperienceLocked(CharacterId id) {
        return experienceLocks.contains(id);
    }

    @Override
    public void updateExperienceLock(CharacterId id, boolean locked) {
        if (locked) {
            experienceLocks.add(id);
        } else {
            experienceLocks.remove(id);
        }
    }

    public Optional<MapPosition> savedPosition(CharacterId id) {
        return Optional.ofNullable(savedPositions.get(id));
    }

    public List<PlayerCharacter> all() {
        return List.copyOf(characters);
    }

    private final Map<CharacterId, MapPosition> savePoints = new HashMap<>();

    @Override
    public Optional<MapPosition> findSavePoint(CharacterId id) {
        return Optional.ofNullable(savePoints.get(id));
    }

    @Override
    public void updateSavePoint(CharacterId id, MapPosition position) {
        savePoints.put(id, position);
    }
}
