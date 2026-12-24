package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import fr.emu129.application.port.out.EquipmentSetRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSet;

public final class InMemoryEquipmentSetRepository implements EquipmentSetRepository {

    private final Map<CharacterId, Map<Integer, EquipmentSet>> sets = new HashMap<>();

    @Override
    public List<EquipmentSet> load(CharacterId owner) {
        return List.copyOf(sets.getOrDefault(owner, Map.of()).values());
    }

    @Override
    public void save(CharacterId owner, EquipmentSet set) {
        sets.computeIfAbsent(owner, key -> new TreeMap<>()).put(set.number(), set);
    }

    @Override
    public void delete(CharacterId owner, int number) {
        sets.getOrDefault(owner, new HashMap<>()).remove(number);
    }
}
