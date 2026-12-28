package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.Map;

import fr.emu129.application.port.out.VillageOwnerRepository;
import fr.emu129.domain.alignment.Alignment;

/** Villages pris, en mémoire. */
public final class InMemoryVillageOwnerRepository implements VillageOwnerRepository {

    private final Map<Integer, Alignment> owners = new HashMap<>();

    @Override
    public Map<Integer, Alignment> findAll() {
        return Map.copyOf(owners);
    }

    @Override
    public void save(int subAreaId, Alignment city) {
        owners.put(subAreaId, city);
    }
}
