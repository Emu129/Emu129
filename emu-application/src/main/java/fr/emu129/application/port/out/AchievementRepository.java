package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;

import fr.emu129.domain.achievement.AchievementJournal;
import fr.emu129.domain.character.CharacterId;

/** Les succès obtenus par chaque personnage, et sa progression dans les autres. */
public interface AchievementRepository {

    AchievementJournal load(CharacterId characterId);

    void saveProgress(CharacterId characterId, List<AchievementJournal.Advanced> advanced);

    /** Enregistre un succès obtenu, ou sa récompense reçue. */
    void saveEarned(CharacterId characterId, int achievementId, AchievementJournal.Earned earned);

    /** Efface un succès obtenu et la progression de ses objectifs. */
    void forget(CharacterId characterId, int achievementId, Collection<Integer> objectiveIds);
}
