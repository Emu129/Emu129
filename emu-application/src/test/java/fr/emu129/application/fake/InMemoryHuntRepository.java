package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import fr.emu129.application.port.out.HuntRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.hunt.Hunt;

/** Contrats de traque en mémoire. */
public final class InMemoryHuntRepository implements HuntRepository {

    private final List<Hunt> hunts = new ArrayList<>();

    @Override
    public List<Hunt> findByHunter(CharacterId hunterId) {
        return hunts.stream().filter(hunt -> hunt.hunterId().equals(hunterId))
                .sorted(Comparator.comparing(Hunt::startedAt).reversed()).toList();
    }

    @Override
    public void save(Hunt hunt) {
        hunts.removeIf(known -> known.hunterId().equals(hunt.hunterId()) && known.targetId().equals(hunt.targetId()));
        hunts.add(hunt);
    }

    @Override
    public void forget(CharacterId hunterId) {
        hunts.removeIf(hunt -> hunt.hunterId().equals(hunterId));
    }
}
