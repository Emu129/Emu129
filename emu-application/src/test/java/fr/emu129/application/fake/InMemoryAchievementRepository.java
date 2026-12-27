package fr.emu129.application.fake;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.AchievementRepository;
import fr.emu129.domain.achievement.AchievementJournal;
import fr.emu129.domain.character.CharacterId;

public final class InMemoryAchievementRepository implements AchievementRepository {

    private final Map<CharacterId, Map<Integer, AchievementJournal.Earned>> earned = new HashMap<>();
    private final Map<CharacterId, Map<Integer, Integer>> progress = new HashMap<>();

    @Override
    public AchievementJournal load(CharacterId characterId) {
        return new AchievementJournal(earned.getOrDefault(characterId, Map.of()),
                progress.getOrDefault(characterId, Map.of()));
    }

    @Override
    public void saveProgress(CharacterId characterId, List<AchievementJournal.Advanced> advanced) {
        advanced.forEach(objective -> progress.computeIfAbsent(characterId, id -> new HashMap<>())
                .put(objective.objectiveId(), objective.progress()));
    }

    @Override
    public void saveEarned(CharacterId characterId, int achievementId, AchievementJournal.Earned found) {
        earned.computeIfAbsent(characterId, id -> new HashMap<>()).put(achievementId, found);
    }

    @Override
    public void forget(CharacterId characterId, int achievementId, Collection<Integer> objectiveIds) {
        earned.getOrDefault(characterId, new HashMap<>()).remove(achievementId);
        progress.getOrDefault(characterId, new HashMap<>()).keySet().removeAll(objectiveIds);
    }
}
