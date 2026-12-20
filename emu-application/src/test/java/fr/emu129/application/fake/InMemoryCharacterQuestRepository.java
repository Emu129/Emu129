package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.quest.QuestProgress;

public final class InMemoryCharacterQuestRepository implements CharacterQuestRepository {

    private final Map<CharacterId, List<QuestProgress>> quests = new HashMap<>();

    @Override
    public List<QuestProgress> load(CharacterId characterId) {
        return List.copyOf(quests.getOrDefault(characterId, List.of()));
    }

    @Override
    public void save(CharacterId characterId, QuestProgress progress) {
        List<QuestProgress> known = quests.computeIfAbsent(characterId, id -> new ArrayList<>());
        for (int index = 0; index < known.size(); index++) {
            if (known.get(index).questId() == progress.questId()) {
                known.set(index, progress);
                return;
            }
        }
        known.add(progress);
    }

    @Override
    public boolean forget(CharacterId characterId, int questId) {
        return quests.getOrDefault(characterId, new ArrayList<>()).removeIf(found -> found.questId() == questId);
    }
}
