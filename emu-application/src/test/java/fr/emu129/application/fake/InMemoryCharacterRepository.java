package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.PlayerCharacter;

public final class InMemoryCharacterRepository implements CharacterRepository {

    private final List<PlayerCharacter> characters = new ArrayList<>();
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
    public boolean existsByName(CharacterName name) {
        return characters.stream().anyMatch(character -> character.name().value().equalsIgnoreCase(name.value()));
    }

    @Override
    public int countByAccount(AccountId accountId) {
        return findByAccount(accountId).size();
    }

    @Override
    public PlayerCharacter add(CharacterDraft draft) {
        PlayerCharacter character = draft.withId(new CharacterId(nextId++));
        characters.add(character);
        return character;
    }

    @Override
    public void remove(CharacterId id) {
        characters.removeIf(character -> character.id().equals(id));
    }

    public List<PlayerCharacter> all() {
        return List.copyOf(characters);
    }
}
