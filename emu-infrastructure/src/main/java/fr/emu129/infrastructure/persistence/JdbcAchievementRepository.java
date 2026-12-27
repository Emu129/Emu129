package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.AchievementRepository;
import fr.emu129.domain.achievement.AchievementJournal;
import fr.emu129.domain.character.CharacterId;

/** Succès des personnages, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcAchievementRepository implements AchievementRepository {

    private final JdbcClient jdbc;

    public JdbcAchievementRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public AchievementJournal load(CharacterId characterId) {
        Map<Integer, AchievementJournal.Earned> earned = new HashMap<>();
        jdbc.sql("SELECT achievement_id, earned_at, reward_claimed FROM character_achievements WHERE character_id = ?")
                .param(characterId.value())
                .query(row -> {
                    earned.put(row.getInt("achievement_id"), new AchievementJournal.Earned(
                            Instant.ofEpochMilli(row.getLong("earned_at")), row.getBoolean("reward_claimed")));
                });
        Map<Integer, Integer> progress = new HashMap<>();
        jdbc.sql("SELECT objective_id, progress FROM character_achievement_objectives WHERE character_id = ?")
                .param(characterId.value())
                .query(row -> {
                    progress.put(row.getInt("objective_id"), row.getInt("progress"));
                });
        return new AchievementJournal(earned, progress);
    }

    @Override
    public void saveProgress(CharacterId characterId, List<AchievementJournal.Advanced> advanced) {
        advanced.forEach(objective -> jdbc.sql("""
                        INSERT INTO character_achievement_objectives (character_id, objective_id, progress)
                        VALUES (?, ?, ?)
                        ON CONFLICT (character_id, objective_id) DO UPDATE SET progress = excluded.progress""")
                .params(characterId.value(), objective.objectiveId(), objective.progress())
                .update());
    }

    @Override
    public void saveEarned(CharacterId characterId, int achievementId, AchievementJournal.Earned earned) {
        jdbc.sql("""
                        INSERT INTO character_achievements (character_id, achievement_id, earned_at, reward_claimed)
                        VALUES (?, ?, ?, ?)
                        ON CONFLICT (character_id, achievement_id)
                        DO UPDATE SET reward_claimed = excluded.reward_claimed""")
                .params(characterId.value(), achievementId, earned.at().toEpochMilli(), earned.claimed())
                .update();
    }

    @Override
    public void forget(CharacterId characterId, int achievementId, Collection<Integer> objectiveIds) {
        jdbc.sql("DELETE FROM character_achievements WHERE character_id = ? AND achievement_id = ?")
                .params(characterId.value(), achievementId).update();
        objectiveIds.forEach(objectiveId -> jdbc
                .sql("DELETE FROM character_achievement_objectives WHERE character_id = ? AND objective_id = ?")
                .params(characterId.value(), objectiveId).update());
    }
}
