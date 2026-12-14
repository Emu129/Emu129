package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.Map;

import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Spellbook;

public final class InMemorySpellbookRepository implements SpellbookRepository {

    private final Map<CharacterId, Spellbook> spellbooks = new HashMap<>();

    @Override
    public Spellbook load(CharacterId owner) {
        return spellbooks.getOrDefault(owner, Spellbook.EMPTY);
    }

    @Override
    public void save(CharacterId owner, Spellbook spellbook) {
        spellbooks.put(owner, spellbook);
    }
}
