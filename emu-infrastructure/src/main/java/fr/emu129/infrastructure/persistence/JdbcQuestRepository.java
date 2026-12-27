package fr.emu129.infrastructure.persistence;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.quest.CityQuest;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.OrderQuest;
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
                        SELECT id, experience, kamas, ends_quest FROM quest_steps WHERE quest_id = ? ORDER BY position""",
                (row, rowNumber) -> new StepRow(row.getInt("id"), row.getLong("experience"), row.getLong("kamas"),
                        row.getInt("ends_quest") > 0),
                questId).stream()
                .map(this::step)
                .toList();
        return steps.isEmpty() ? Optional.empty()
                : Optional.of(new Quest(questId, steps, jobOf(questId), repeatAfter(questId)));
    }

    private int jobOf(int questId) {
        return jdbc.query("SELECT job_id FROM quest_jobs WHERE quest_id = ?",
                (row, rowNumber) -> row.getInt("job_id"), questId).stream().findFirst().orElse(0);
    }

    private Optional<Duration> repeatAfter(int questId) {
        return jdbc.query("SELECT hours FROM quest_repeats WHERE quest_id = ?",
                (row, rowNumber) -> Duration.ofHours(row.getInt("hours")), questId).stream().findFirst();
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
                        SELECT quest_id, situation, question_id, step_id, breed_id, min_level, item_template_id, map_id,
                               finished_quest_id, expression
                        FROM npc_quest_greetings
                        WHERE npc_template_id = ? ORDER BY position""",
                (row, rowNumber) -> new QuestGreeting(row.getInt("quest_id"),
                        QuestGreeting.When.valueOf(row.getString("situation")), row.getInt("question_id"),
                        new QuestGreeting.Audience(row.getInt("step_id"), row.getInt("breed_id"),
                                row.getInt("min_level"), row.getInt("item_template_id"), row.getInt("map_id"),
                                row.getInt("finished_quest_id"), conditions(row.getString("expression")))),
                npcTemplateId);
    }

    @Override
    public boolean completedByDialog(int objectiveId) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM dialog_answer_quests
                WHERE action = 'COMPLETE_OBJECTIVE' AND objective_id = ?""", Integer.class, objectiveId);
        return count != null && count > 0;
    }

    @Override
    public List<CityQuest> findCityQuests() {
        return jdbc.query("SELECT quest_id, alignment, level FROM quest_alignment_levels ORDER BY quest_id",
                (row, rowNumber) -> new CityQuest(row.getInt("quest_id"),
                        Alignment.fromId(row.getInt("alignment")).orElseThrow(), row.getInt("level")));
    }

    @Override
    public List<OrderQuest> findOrderQuests() {
        return jdbc.query("SELECT quest_id, specialization_id FROM quest_specializations ORDER BY specialization_id",
                (row, rowNumber) -> new OrderQuest(row.getInt("quest_id"), row.getInt("specialization_id")));
    }

    private static ItemConditions conditions(String expression) {
        return expression == null ? ItemConditions.NONE : ItemConditions.parse(expression);
    }

    @Override
    public Optional<Integer> findQuestIdOfStep(int stepId) {
        return jdbc.query("SELECT quest_id FROM quest_steps WHERE id = ?",
                (row, rowNumber) -> row.getInt("quest_id"), stepId).stream().findFirst();
    }

    private QuestStep step(StepRow row) {
        Map<Integer, Set<Integer>> places = placesOf(row.id());
        List<QuestObjective> objectives = jdbc.query("""
                        SELECT id, type, to_lose, npc_template_id, item_template_id, monster_id, quantity, breed_id,
                               found_item_id
                        FROM quest_objectives WHERE step_id = ? ORDER BY position""",
                (objective, rowNumber) -> new QuestObjective(objective.getInt("id"),
                        objective.getInt("to_lose") > 0 ? ObjectiveType.LOSE_FIGHT : type(objective.getInt("type")),
                        objective.getInt("npc_template_id"), objective.getInt("item_template_id"),
                        objective.getInt("monster_id"), objective.getInt("quantity"),
                        places.getOrDefault(objective.getInt("id"), Set.of()), objective.getInt("breed_id"),
                        objective.getInt("found_item_id")),
                row.id());
        List<QuestReward.Item> items = jdbc.query("""
                        SELECT item_template_id, quantity FROM quest_step_reward_items
                        WHERE step_id = ? ORDER BY position""",
                (item, rowNumber) -> new QuestReward.Item(item.getInt("item_template_id"), item.getInt("quantity")),
                row.id());
        List<Integer> spells = jdbc.query("SELECT spell_id FROM quest_step_reward_spells WHERE step_id = ? "
                + "ORDER BY spell_id", (spell, rowNumber) -> spell.getInt("spell_id"), row.id());
        List<QuestReward.ByLevel> byLevel = jdbc.query("""
                        SELECT min_level, experience, kamas FROM quest_step_level_rewards
                        WHERE step_id = ? ORDER BY min_level""",
                (share, rowNumber) -> new QuestReward.ByLevel(share.getInt("min_level"), share.getLong("experience"),
                        share.getLong("kamas")), row.id());
        return new QuestStep(row.id(), objectives,
                new QuestReward(row.experience(), row.kamas(), items, spells, byLevel), row.endsQuest());
    }

    /** Cartes à découvrir de chaque objectif de l'étape. */
    private Map<Integer, Set<Integer>> placesOf(int stepId) {
        Map<Integer, Set<Integer>> places = new HashMap<>();
        jdbc.query("""
                        SELECT m.objective_id, m.map_id FROM quest_objective_maps m
                        JOIN quest_objectives o ON o.id = m.objective_id WHERE o.step_id = ?""",
                row -> {
                    places.computeIfAbsent(row.getInt("objective_id"), id -> new HashSet<>())
                            .add(row.getInt("map_id"));
                }, stepId);
        return places;
    }

    private static ObjectiveType type(int code) {
        return ObjectiveType.fromCode(code)
                .orElseThrow(() -> new IllegalStateException("Unknown objective type " + code));
    }

    private record StepRow(int id, long experience, long kamas, boolean endsQuest) {
    }
}
