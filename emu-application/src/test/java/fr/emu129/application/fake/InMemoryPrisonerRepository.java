package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.PrisonerRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.prison.Prisoner;

public final class InMemoryPrisonerRepository implements PrisonerRepository {

    private final Map<CharacterId, Prisoner> prisoners = new HashMap<>();

    @Override
    public Optional<Prisoner> find(CharacterId id) {
        return Optional.ofNullable(prisoners.get(id));
    }

    @Override
    public List<Prisoner> findHeldBy(Alignment city) {
        return prisoners.values().stream().filter(prisoner -> prisoner.city() == city).toList();
    }

    @Override
    public void save(Prisoner prisoner) {
        prisoners.put(prisoner.id(), prisoner);
    }

    @Override
    public void release(CharacterId id) {
        prisoners.remove(id);
    }
}
