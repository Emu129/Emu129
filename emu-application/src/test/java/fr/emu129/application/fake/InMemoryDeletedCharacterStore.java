package fr.emu129.application.fake;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.out.DeletedCharacterStore;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;

/** Les personnages supprimés de ce dépôt. */
public final class InMemoryDeletedCharacterStore implements DeletedCharacterStore {

    private final InMemoryCharacterRepository characters;
    private final List<DeletedCharacter> deleted = new ArrayList<>();

    public InMemoryDeletedCharacterStore(InMemoryCharacterRepository characters) {
        this.characters = characters;
    }

    @Override
    public void setAside(CharacterId id, Instant when) {
        deleted.addFirst(new DeletedCharacter(characters.findById(id).orElseThrow(), when));
        characters.remove(id);
    }

    @Override
    public List<DeletedCharacter> findByAccount(AccountId accountId) {
        return deleted.stream().filter(found -> found.character().belongsTo(accountId)).toList();
    }

    @Override
    public void restore(CharacterId id, CharacterName name) {
        DeletedCharacter back = deleted.stream().filter(found -> found.character().id().equals(id)).findFirst()
                .orElseThrow();
        deleted.remove(back);
        characters.putBack(back.character().renamed(name));
    }

    @Override
    public void eraseBefore(Instant limit) {
        deleted.removeIf(found -> found.deletedAt().isBefore(limit));
    }
}
