package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.MarriageRepository;
import fr.emu129.domain.character.CharacterId;

public final class InMemoryMarriages implements MarriageRepository {

    private final Map<CharacterId, CharacterId> spouses = new HashMap<>();

    @Override
    public Optional<CharacterId> findSpouse(CharacterId id) {
        return Optional.ofNullable(spouses.get(id));
    }

    @Override
    public void marry(CharacterId first, CharacterId second) {
        spouses.put(first, second);
        spouses.put(second, first);
    }

    @Override
    public void divorce(CharacterId id) {
        Optional.ofNullable(spouses.remove(id)).ifPresent(spouses::remove);
    }
}
