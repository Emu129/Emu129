package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestGreeting;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;

/** Quêtes de la base monde et accueils des PNJ qui en dépendent. */
public final class JdbcQuestRepository implements QuestRepository {

    private final JdbcTemplate jdbc;

    public JdbcQuestRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Quest> findQuest(int questId) {
        List<QuestStep> steps = jdbc.query("""
                        SELECT id, experience, kamas FROM quest_steps WHERE quest_id = ? ORDER BY position""",
                (row, rowNumber) -> new StepRow(row.getInt("id"), row.getLong("experience"), row.getLong("kamas")),
                questId).stream()
                .map(this::step)
                .toList();
        return steps.isEmpty() ? Optional.empty() : Optional.of(new Quest(questId, steps));
    }

    @Override
    public Optional<Quest> findQuestOfObjective(int objectiveId) {
        return jdbc.query("""
                        SELECT s.quest_id FROM quest_objectives o JOIN quest_steps s ON s.id = o.step_id
                        WHERE o.id = ?""",
                (row, rowNumber) -> row.getInt("quest_id"), objectiveId).stream()
                .findFirst()
                .flatMap(this::findQuest);
    }

    @Override
    public List<QuestGreeting> findGreetings(int npcTemplateId) {
        return jdbc.query("""
                        SELECT quest_id, situation, question_id FROM npc_quest_greetings
                        WHERE npc_template_id = ? ORDER BY position""",
                (row, rowNumber) -> new QuestGreeting(row.getInt("quest_id"),
                        QuestGreeting.When.valueOf(row.getString("situation")), row.getInt("question_id")),
                npcTemplateId);
    }

    @Override
    public boolean completedByDialog(int objectiveId) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM dialog_answer_quests
                WHERE action = 'COMPLETE_OBJECTIVE' AND objective_id = ?""", Integer.class, objectiveId);
        return count != null && count > 0;
    }

    private QuestStep step(StepRow row) {
        List<QuestObjective> objectives = jdbc.query("""
                        SELECT id, type, npc_template_id, item_template_id, monster_id, quantity, map_id
                        FROM quest_objectives WHERE step_id = ? ORDER BY position""",
                (objective, rowNumber) -> new QuestObjective(objective.getInt("id"),
                        type(objective.getInt("type")), objective.getInt("npc_template_id"), objective.getInt("item_template_id"),
                        objective.getInt("monster_id"), objective.getInt("quantity"), objective.getInt("map_id")),
                row.id());
        List<QuestReward.Item> items = jdbc.query("""
                        SELECT item_template_id, quantity FROM quest_step_reward_items
                        WHERE step_id = ? ORDER BY position""",
                (item, rowNumber) -> new QuestReward.Item(item.getInt("item_template_id"), item.getInt("quantity")),
                row.id());
        List<Integer> spells = jdbc.query("SELECT spell_id FROM quest_step_reward_spells WHERE step_id = ? "
                + "ORDER BY spell_id", (spell, rowNumber) -> spell.getInt("spell_id"), row.id());
        return new QuestStep(row.id(), objectives, new QuestReward(row.experience(), row.kamas(), items, spells));
    }

    private static ObjectiveType type(int code) {
        return ObjectiveType.fromCode(code)
                .orElseThrow(() -> new IllegalStateException("Unknown objective type " + code));
    }

    private record StepRow(int id, long experience, long kamas) {
    }
}
