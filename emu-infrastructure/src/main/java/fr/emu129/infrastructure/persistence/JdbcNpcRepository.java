package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.Orientation;

/** PNJ de la base monde. */
public final class JdbcNpcRepository implements NpcRepository {

    private static final String SEPARATOR = ";";
    private static final String QUESTION = "QUESTION";
    private static final String TELEPORT = "TELEPORT";
    private static final String END = "END";
    private static final String NOT_SUPPORTED = "NOT_SUPPORTED";

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    public JdbcNpcRepository(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transaction = Objects.requireNonNull(transaction, "transaction");
    }

    @Override
    public int countSpawns() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM npc_spawns", Integer.class);
        return count == null ? 0 : count;
    }

    @Override
    public List<NpcSpawn> findSpawnsOn(int mapId) {
        return jdbc.query("""
                SELECT cell_id, template_id, orientation FROM npc_spawns WHERE map_id = ? ORDER BY cell_id""",
                (row, rowNumber) -> new NpcSpawn(row.getInt("template_id"),
                        new MapPosition(mapId, row.getInt("cell_id")),
                        Orientation.fromId(row.getInt("orientation")).orElse(Orientation.DEFAULT)),
                mapId);
    }

    @Override
    public Map<Integer, NpcTemplate> findTemplates(Collection<Integer> ids) {
        Map<Integer, NpcTemplate> found = new HashMap<>();
        if (ids.isEmpty()) {
            return found;
        }
        jdbc.query("SELECT * FROM npc_templates WHERE id IN (" + SqlLists.placeholders(ids) + ")",
                row -> {
                    NpcTemplate template = new NpcTemplate(row.getInt("id"), row.getInt("gfx_id"),
                            row.getInt("scale_x"), row.getInt("scale_y"), row.getInt("gender"),
                            row.getInt("primary_color"), row.getInt("secondary_color"), row.getInt("tertiary_color"),
                            row.getString("accessories"), row.getInt("extra_clip"), row.getInt("custom_artwork"),
                            row.getInt("initial_question_id"));
                    found.put(template.id(), template);
                },
                ids.toArray());
        return found;
    }

    @Override
    public void saveTemplates(Collection<NpcTemplate> templates) {
        if (templates.isEmpty()) {
            return;
        }
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM npc_templates WHERE id = ?",
                    templates.stream().map(template -> new Object[] {template.id()}).toList());
            jdbc.batchUpdate("""
                    INSERT INTO npc_templates (id, gfx_id, scale_x, scale_y, gender, primary_color, secondary_color,
                                               tertiary_color, accessories, extra_clip, custom_artwork,
                                               initial_question_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                    templates.stream().map(template -> new Object[] {
                        template.id(), template.gfxId(), template.scaleX(), template.scaleY(), template.gender(),
                        template.primaryColor(), template.secondaryColor(), template.tertiaryColor(),
                        template.accessories(), template.extraClip(), template.customArtwork(),
                        template.initialQuestionId()}).toList());
        });
    }

    /** Une cellule n'accueille qu'un PNJ : le dernier lu l'emporte. */
    @Override
    public void saveSpawns(Collection<NpcSpawn> newSpawns) {
        Map<MapPosition, NpcSpawn> byPosition = new HashMap<>();
        newSpawns.forEach(spawn -> byPosition.put(spawn.position(), spawn));
        Collection<NpcSpawn> spawns = byPosition.values();
        if (spawns.isEmpty()) {
            return;
        }
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM npc_spawns WHERE map_id = ? AND cell_id = ?",
                    spawns.stream().map(spawn -> new Object[] {
                        spawn.position().mapId(), spawn.position().cellId()}).toList());
            jdbc.batchUpdate("INSERT INTO npc_spawns (map_id, cell_id, template_id, orientation) VALUES (?, ?, ?, ?)",
                    spawns.stream().map(spawn -> new Object[] {spawn.position().mapId(), spawn.position().cellId(),
                        spawn.templateId(), spawn.orientation().id()}).toList());
        });
    }

    @Override
    public Optional<NpcQuestion> findQuestion(int id) {
        return jdbc.query("SELECT parameters, answers FROM npc_questions WHERE id = ?",
                (row, rowNumber) -> new NpcQuestion(id, split(row.getString("parameters")),
                        split(row.getString("answers")).stream().map(Integer::parseInt).toList()),
                id).stream().findFirst();
    }

    @Override
    public Optional<NpcAnswer> findAnswer(int id) {
        List<AnswerAction> actions = jdbc.query("""
                SELECT kind, target_id, target_cell, original_type, original_arguments
                FROM npc_answer_actions WHERE answer_id = ? ORDER BY position""",
                (row, rowNumber) -> switch (row.getString("kind")) {
                    case QUESTION -> new AnswerAction.AskQuestion(row.getInt("target_id"));
                    case TELEPORT -> new AnswerAction.Teleport(
                            new MapPosition(row.getInt("target_id"), row.getInt("target_cell")));
                    case END -> new AnswerAction.EndDialog();
                    default -> new AnswerAction.NotSupported(row.getInt("original_type"),
                            row.getString("original_arguments"));
                },
                id);
        return actions.isEmpty() ? Optional.empty() : Optional.of(new NpcAnswer(id, actions));
    }

    @Override
    public void saveQuestions(Collection<NpcQuestion> questions) {
        if (questions.isEmpty()) {
            return;
        }
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM npc_questions WHERE id = ?",
                    questions.stream().map(question -> new Object[] {question.id()}).toList());
            jdbc.batchUpdate("INSERT INTO npc_questions (id, parameters, answers) VALUES (?, ?, ?)",
                    questions.stream().map(question -> new Object[] {question.id(),
                        String.join(SEPARATOR, question.parameters()),
                        question.answers().stream().map(String::valueOf).collect(Collectors.joining(SEPARATOR))})
                            .toList());
        });
    }

    @Override
    public void saveAnswers(Collection<NpcAnswer> answers) {
        if (answers.isEmpty()) {
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        answers.forEach(answer -> {
            for (int position = 0; position < answer.actions().size(); position++) {
                rows.add(row(answer.id(), position, answer.actions().get(position)));
            }
        });
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM npc_answer_actions WHERE answer_id = ?",
                    answers.stream().map(answer -> new Object[] {answer.id()}).toList());
            jdbc.batchUpdate("""
                    INSERT INTO npc_answer_actions (answer_id, position, kind, target_id, target_cell, original_type,
                                                    original_arguments)
                    VALUES (?, ?, ?, ?, ?, ?, ?)""", rows);
        });
    }

    private static Object[] row(int answerId, int position, AnswerAction action) {
        return switch (action) {
            case AnswerAction.AskQuestion question -> new Object[] {answerId, position, QUESTION,
                question.questionId(), 0, 0, ""};
            case AnswerAction.Teleport teleport -> new Object[] {answerId, position, TELEPORT,
                teleport.destination().mapId(), teleport.destination().cellId(), 0, ""};
            case AnswerAction.EndDialog end -> new Object[] {answerId, position, END, 0, 0, 0, ""};
            case AnswerAction.NotSupported other -> new Object[] {answerId, position, NOT_SUPPORTED, 0, 0,
                other.type(), other.arguments()};
        };
    }

    private static List<String> split(String text) {
        return text == null || text.isEmpty() ? List.of() : List.of(text.split(SEPARATOR));
    }
}
