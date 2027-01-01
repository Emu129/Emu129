package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.quest.QuestProgress;

/** Quêtes des personnages, ou des bots, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcCharacterQuestRepository implements CharacterQuestRepository {

    private final JdbcClient jdbc;
    private final String table;

    public JdbcCharacterQuestRepository(JdbcClient jdbc) {
        this(jdbc, "character_quests");
    }

    private JdbcCharacterQuestRepository(JdbcClient jdbc, String table) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.table = table;
    }

    /** Celles des bots, qui disparaissent avec eux. */
    public static JdbcCharacterQuestRepository ofBots(JdbcClient jdbc) {
        return new JdbcCharacterQuestRepository(jdbc, "bot_quests");
    }

    @Override
    public List<QuestProgress> load(CharacterId characterId) {
        return jdbc.sql("""
                        SELECT quest_id, step_id, completed_objectives, finished, finished_at FROM %s
                        WHERE character_id = ? ORDER BY position""".formatted(table))
                .param(characterId.value())
                .query((row, rowNumber) -> new QuestProgress(row.getInt("quest_id"), row.getInt("step_id"),
                        objectives(row.getString("completed_objectives")), row.getBoolean("finished"),
                        moment(row.getLong("finished_at"))))
                .list();
    }

    @Override
    public void save(CharacterId characterId, QuestProgress progress) {
        String completed = progress.completedObjectives().stream().sorted().map(String::valueOf)
                .collect(Collectors.joining(","));
        int updated = jdbc.sql("""
                        UPDATE %s SET step_id = ?, completed_objectives = ?, finished = ?,
                            finished_at = ?
                        WHERE character_id = ? AND quest_id = ?""".formatted(table))
                .params(progress.stepId(), completed, progress.finished(), millis(progress),
                        characterId.value(), progress.questId())
                .update();
        if (updated == 0) {
            jdbc.sql("""
                            INSERT INTO %s
                                (character_id, quest_id, position, step_id, completed_objectives, finished,
                                 finished_at)
                            SELECT ?, ?, COALESCE(MAX(position) + 1, 0), ?, ?, ?, ?
                            FROM %s WHERE character_id = ?""".formatted(table, table))
                    .params(characterId.value(), progress.questId(), progress.stepId(), completed,
                            progress.finished(), millis(progress), characterId.value())
                    .update();
        }
    }

    @Override
    public boolean forget(CharacterId characterId, int questId) {
        return jdbc.sql("DELETE FROM " + table + " WHERE character_id = ? AND quest_id = ?")
                .params(characterId.value(), questId)
                .update() > 0;
    }

    /** Millisecondes depuis 1970 ; 0 tant que la quête n'est pas finie. */
    private static long millis(QuestProgress progress) {
        return progress.finishedAt().map(Instant::toEpochMilli).orElse(0L);
    }

    private static Optional<Instant> moment(long millis) {
        return millis == 0 ? Optional.empty() : Optional.of(Instant.ofEpochMilli(millis));
    }

    private static Set<Integer> objectives(String text) {
        return text == null || text.isBlank() ? Set.of()
                : Arrays.stream(text.split(",")).map(String::strip).map(Integer::valueOf).collect(Collectors.toSet());
    }
}
