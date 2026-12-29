package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogParameter;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.Jackpot;
import fr.emu129.domain.npc.Minigame;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.npc.Vision;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Personnages non joueurs et dialogues de la base monde. */
public final class JdbcNpcRepository implements NpcRepository {

    /** Objets portés, dans l'ordre attendu par le client. */
    private static final List<String> ACCESSORY_COLUMNS =
            List.of("weapon_gfx", "hat_gfx", "cape_gfx", "pet_gfx", "shield_gfx");

    private final JdbcTemplate jdbc;

    public JdbcNpcRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public int countSpawns() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM npc_placements", Integer.class);
        return count == null ? 0 : count;
    }

    @Override
    public List<NpcSpawn> findSpawnsOn(int mapId) {
        return jdbc.query("""
                SELECT cell_id, template_id, orientation FROM npc_placements WHERE map_id = ? ORDER BY cell_id""",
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
                    NpcTemplate template = new NpcTemplate(row.getInt("id"), row.getString("name"),
                            row.getInt("gfx_id"), row.getInt("scale_x"), row.getInt("scale_y"), row.getInt("gender"),
                            orDefault(row, "color_1", NpcTemplate.DEFAULT_COLOR),
                            orDefault(row, "color_2", NpcTemplate.DEFAULT_COLOR),
                            orDefault(row, "color_3", NpcTemplate.DEFAULT_COLOR),
                            accessories(row), orDefault(row, "extra_clip", NpcTemplate.NO_EXTRA_CLIP),
                            orDefault(row, "custom_artwork", 0),
                            orDefault(row, "greeting_question_id", NpcTemplate.NO_DIALOG));
                    found.put(template.id(), template);
                },
                ids.toArray());
        return found;
    }

    @Override
    public Optional<NpcQuestion> findQuestion(int id) {
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM dialog_questions WHERE id = ?", Integer.class, id);
        if (exists == null || exists == 0) {
            return Optional.empty();
        }
        List<DialogParameter> parameters = jdbc.query(
                "SELECT parameter FROM dialog_question_parameters WHERE question_id = ? ORDER BY position",
                (row, rowNumber) -> DialogParameter.valueOf(row.getString("parameter")), id);
        List<Integer> answers = jdbc.query(
                "SELECT answer_id FROM dialog_question_answers WHERE question_id = ? ORDER BY position",
                (row, rowNumber) -> row.getInt("answer_id"), id);
        Map<Integer, ItemConditions> conditions = new HashMap<>();
        jdbc.query("""
                SELECT c.answer_id, c.expression FROM dialog_answer_conditions c
                JOIN dialog_question_answers a ON a.answer_id = c.answer_id WHERE a.question_id = ?""",
                row -> {
                    conditions.put(row.getInt("answer_id"), ItemConditions.parse(row.getString("expression")));
                }, id);
        List<NpcQuestion.Redirect> redirects = jdbc.query("""
                SELECT expression, target_question_id, hour FROM dialog_question_redirects
                WHERE question_id = ? ORDER BY position""",
                (row, rowNumber) -> new NpcQuestion.Redirect(ItemConditions.parse(row.getString("expression")),
                        row.getInt("target_question_id"), optional(row, "hour")), id);
        List<Integer> emotes = jdbc.queryForList(
                "SELECT emote_id FROM dialog_question_emotes WHERE question_id = ? ORDER BY emote_id", Integer.class, id);
        return Optional.of(new NpcQuestion(id, parameters, answers, conditions, redirects, emotes));
    }

    /**
     * Le métier appris d'abord, pour ne rien prendre à qui ne peut pas l'apprendre, puis le prix de la réponse, ses dons
     * (objets, kamas, camp rejoint, expérience, sort, lieu indiqué), ses effets de quête, le service rendu (coffre en
     * banque), puis ses autres effets.
     */
    @Override
    public Optional<NpcAnswer> findAnswer(int id) {
        List<AnswerAction> actions = new ArrayList<>(jdbc.query(
                "SELECT job_id FROM dialog_answer_jobs WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.LearnJob(row.getInt("job_id")), id));
        findCost(id).ifPresent(actions::add);
        actions.addAll(jdbc.query("""
                SELECT item_template_id, quantity, kamas
                FROM dialog_answer_rewards WHERE answer_id = ? ORDER BY position""",
                (row, rowNumber) -> {
                    long kamas = row.getLong("kamas");
                    return row.wasNull()
                            ? new AnswerAction.GiveItem(row.getInt("item_template_id"), row.getInt("quantity"))
                            : new AnswerAction.GiveKamas(kamas);
                },
                id));
        actions.addAll(jdbc.query("SELECT item_template_id FROM dialog_answer_outfits WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.WearItem(row.getInt("item_template_id")), id));
        List<AnswerAction.GiveItem> lots = jdbc.query(
                "SELECT item_template_id FROM dialog_answer_lots WHERE answer_id = ? ORDER BY item_template_id",
                (row, rowNumber) -> new AnswerAction.GiveItem(row.getInt("item_template_id"), 1), id);
        if (!lots.isEmpty()) {
            actions.add(new AnswerAction.GiveOneOf(lots));
        }
        actions.addAll(jdbc.query("SELECT alignment, level FROM dialog_answer_alignments WHERE answer_id = ?",
                (row, rowNumber) -> {
                    Alignment alignment = Alignment.fromId(row.getInt("alignment")).orElseThrow();
                    int level = row.getInt("level");
                    return level > 0 ? new AnswerAction.RaiseAlignment(alignment, level)
                            : new AnswerAction.JoinAlignment(alignment);
                }, id));
        actions.addAll(jdbc.query("SELECT answer_id FROM dialog_answer_order_exits WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.LeaveOrder(), id));
        actions.addAll(jdbc.query("SELECT experience FROM dialog_answer_experience WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.GiveExperience(row.getLong("experience")), id));
        actions.addAll(jdbc.query("SELECT spell_id FROM dialog_answer_spells WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.LearnSpell(row.getInt("spell_id")), id));
        Map<Integer, Integer> breedSpells = new HashMap<>();
        jdbc.query("SELECT breed_id, spell_id FROM dialog_answer_breed_spells WHERE answer_id = ?",
                row -> {
                    breedSpells.put(row.getInt("breed_id"), row.getInt("spell_id"));
                }, id);
        if (!breedSpells.isEmpty()) {
            actions.add(new AnswerAction.LearnBreedSpell(breedSpells));
        }
        actions.addAll(jdbc.query("SELECT map_id FROM dialog_answer_compasses WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.PointCompass(row.getInt("map_id")), id));
        actions.addAll(jdbc.query("SELECT npc_template_id FROM dialog_answer_soul_deliveries WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.HandOverSouls(row.getInt("npc_template_id")), id));
        List<Integer> successiveQuests = jdbc.query("""
                SELECT quest_id FROM dialog_answer_quests
                WHERE answer_id = ? AND action = 'START_NEXT_QUEST' ORDER BY position""",
                (row, rowNumber) -> row.getInt("quest_id"), id);
        if (!successiveQuests.isEmpty()) {
            actions.add(new AnswerAction.StartNextQuest(successiveQuests));
        }
        actions.addAll(jdbc.query("""
                SELECT action, quest_id, objective_id FROM dialog_answer_quests
                WHERE answer_id = ? AND action <> 'START_NEXT_QUEST' ORDER BY position""",
                (row, rowNumber) -> switch (row.getString("action")) {
                    case "START_QUEST" -> new AnswerAction.StartQuest(row.getInt("quest_id"));
                    case "COMPLETE_OBJECTIVE" -> new AnswerAction.CompleteObjective(row.getInt("objective_id"));
                    default -> throw new IllegalStateException(
                            "Unknown dialog quest action " + row.getString("action"));
                },
                id));
        actions.addAll(jdbc.query("SELECT step_id FROM dialog_answer_quest_steps WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.MoveToStep(row.getInt("step_id")), id));
        // Un objectif de l'étape où la réponse vient de mener la quête.
        actions.addAll(jdbc.query("""
                SELECT o.id FROM dialog_answer_quest_steps s
                JOIN dialog_answer_quests q ON q.answer_id = s.answer_id AND q.action = 'COMPLETE_OBJECTIVE'
                JOIN quest_objectives o ON o.id = q.objective_id AND o.step_id = s.step_id
                WHERE s.answer_id = ? ORDER BY q.position""",
                (row, rowNumber) -> new AnswerAction.CompleteObjective(row.getInt("id")), id));
        List<SummonedMonster> summoned = new ArrayList<>(jdbc.query("""
                SELECT monster_id, grade FROM dialog_answer_fights WHERE answer_id = ? ORDER BY position""",
                (row, rowNumber) -> new SummonedMonster(row.getInt("monster_id"), row.getInt("grade")), id));
        jdbc.query("SELECT monster_id FROM dialog_answer_matching_fights WHERE answer_id = ?",
                row -> {
                    summoned.add(SummonedMonster.matching(row.getInt("monster_id")));
                }, id);
        if (!summoned.isEmpty()) {
            actions.add(new AnswerAction.StartFight(summoned));
        }
        actions.addAll(jdbc.query("SELECT gfx_id FROM dialog_answer_looks WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.ChangeLook(row.getInt("gfx_id")), id));
        actions.addAll(jdbc.query("SELECT one_in, prize, lost_question_id FROM dialog_answer_gambles WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.Gamble(row.getInt("one_in"), row.getLong("prize"),
                        row.getInt("lost_question_id")), id));
        findMinigame(id).map(AnswerAction.PlayMinigame::new).ifPresent(actions::add);
        actions.addAll(jdbc.query("SELECT * FROM dialog_answer_jackpots WHERE answer_id = ?",
                (row, rowNumber) -> new AnswerAction.SpinWheel(new Jackpot(id, row.getInt("one_in"),
                        row.getInt("lost_scenario_id"), row.getInt("won_scenario_id"), row.getLong("start_kamas"),
                        row.getLong("increase"), row.getInt("final_cell_id"))), id));
        actions.addAll(jdbc.query("SELECT service FROM dialog_answer_services WHERE answer_id = ?",
                (row, rowNumber) -> switch (row.getString("service")) {
                    case "OPEN_BANK" -> new AnswerAction.OpenBank();
                    case "MARRY" -> new AnswerAction.Marry();
                    case "DIVORCE" -> new AnswerAction.Divorce();
                    case "PAY_BAIL" -> new AnswerAction.LeavePrison(true);
                    case "LEAVE_PRISON" -> new AnswerAction.LeavePrison(false);
                    case "START_HUNT" -> new AnswerAction.StartHunt();
                    case "HAND_OVER_SOUL_VESSEL" -> new AnswerAction.HandOverSoulVessel();
                    case "ASSIGN_GIFT_MISSION" -> new AnswerAction.AssignGiftMission();
                    case "RETURN_CRATE" -> new AnswerAction.ReturnCrate();
                    case "FORGET_SPELL" -> new AnswerAction.ForgetSpell();
                    case "RESET_CHARACTERISTICS" -> new AnswerAction.Reset(AnswerAction.Reset.Kind.CHARACTERISTICS);
                    case "RESET_HIGH_CHARACTERISTICS" ->
                            new AnswerAction.Reset(AnswerAction.Reset.Kind.HIGH_CHARACTERISTICS);
                    case "RESET_SPELLS" -> new AnswerAction.Reset(AnswerAction.Reset.Kind.SPELLS);
                    case "GO_TO_ASTRUB_STATUE" ->
                            new AnswerAction.GoToClassStatue(AnswerAction.GoToClassStatue.Place.ASTRUB);
                    default -> throw new IllegalStateException("Unknown dialog service " + row.getString("service"));
                },
                id));
        List<Vision> visions = jdbc.query("""
                SELECT sight, subject_id, question_id FROM dialog_answer_visions
                WHERE answer_id = ? ORDER BY position""",
                (row, rowNumber) -> new Vision(Vision.Sight.valueOf(row.getString("sight")),
                        row.getInt("subject_id"), row.getInt("question_id")), id);
        if (!visions.isEmpty()) {
            actions.add(new AnswerAction.Foretell(visions));
        }
        actions.addAll(jdbc.query("""
                SELECT effect, next_question_id, map_id, cell_id
                FROM dialog_answer_effects WHERE answer_id = ? ORDER BY position""",
                (row, rowNumber) -> switch (row.getString("effect")) {
                    case "ASK_QUESTION" -> new AnswerAction.AskQuestion(row.getInt("next_question_id"));
                    case "TELEPORT" -> new AnswerAction.Teleport(
                            new MapPosition(row.getInt("map_id"), row.getInt("cell_id")));
                    case "CLOSE" -> new AnswerAction.EndDialog();
                    default -> throw new IllegalStateException("Unknown dialog effect " + row.getString("effect"));
                },
                id));
        return actions.isEmpty() ? Optional.empty() : Optional.of(new NpcAnswer(id, actions));
    }

    private Optional<Minigame> findMinigame(int answerId) {
        List<Minigame.Prize> prizes = jdbc.query("""
                SELECT outcome, item_template_id, quantity FROM dialog_answer_minigame_prizes
                WHERE answer_id = ? ORDER BY outcome, item_template_id""",
                (row, rowNumber) -> new Minigame.Prize(row.getInt("outcome"), row.getInt("item_template_id"),
                        row.getInt("quantity")), answerId);
        return jdbc.query("SELECT * FROM dialog_answer_minigames WHERE answer_id = ?",
                        (row, rowNumber) -> new Minigame(row.getInt("scenario_id"),
                                position(row, "arena_map_id", "arena_cell_id"),
                                position(row, "exit_map_id", "exit_cell_id"), prizes), answerId).stream()
                .findFirst();
    }

    private static Optional<MapPosition> position(ResultSet row, String mapColumn, String cellColumn)
            throws SQLException {
        int mapId = row.getInt(mapColumn);
        return row.wasNull() ? Optional.empty() : Optional.of(new MapPosition(mapId, row.getInt(cellColumn)));
    }

    private Optional<AnswerAction> findCost(int answerId) {
        List<DialogPassage.RequiredItem> items = jdbc.query("""
                SELECT item_template_id, quantity, consumed, from_level
                FROM dialog_answer_cost_items WHERE answer_id = ? ORDER BY item_template_id""",
                (row, rowNumber) -> new DialogPassage.RequiredItem(row.getInt("item_template_id"),
                        row.getInt("quantity"), row.getInt("consumed") == 1, row.getInt("from_level")),
                answerId);
        return jdbc.query("""
                        SELECT kamas, unless_owned_item_id, refused_question_id, own_currency
                        FROM dialog_answer_costs WHERE answer_id = ?""",
                        (row, rowNumber) -> (AnswerAction) new AnswerAction.Pay(row.getLong("kamas"), items,
                                optional(row, "unless_owned_item_id"), optional(row, "refused_question_id"),
                                row.getInt("own_currency")),
                        answerId).stream()
                .findFirst();
    }

    private static OptionalInt optional(ResultSet row, String column) throws SQLException {
        int value = row.getInt(column);
        return row.wasNull() ? OptionalInt.empty() : OptionalInt.of(value);
    }

    @Override
    public OptionalInt findGreetingOn(int mapId, int templateId) {
        return jdbc.query("SELECT question_id FROM npc_map_greetings WHERE map_id = ? AND npc_template_id = ?",
                        (row, rowNumber) -> row.getInt("question_id"), mapId, templateId).stream()
                .mapToInt(Integer::intValue)
                .findFirst();
    }

    @Override
    public List<DialogPassage> findPassages(int mapId, int questionId) {
        Map<Integer, List<DialogPassage.RequiredItem>> items = new HashMap<>();
        jdbc.query("""
                SELECT answer_id, item_template_id, quantity, consumed
                FROM dialog_passage_items WHERE map_id = ? AND question_id = ? ORDER BY item_template_id""",
                row -> {
                    items.computeIfAbsent(row.getInt("answer_id"), answer -> new ArrayList<>())
                            .add(new DialogPassage.RequiredItem(row.getInt("item_template_id"),
                                    row.getInt("quantity"), row.getInt("consumed") == 1));
                },
                mapId, questionId);
        return jdbc.query("""
                SELECT answer_id, toll, key_item_id, target_map_id, target_cell_id
                FROM dialog_passages WHERE map_id = ? AND question_id = ? ORDER BY position""",
                (row, rowNumber) -> {
                    int answerId = row.getInt("answer_id");
                    int keyItemId = row.getInt("key_item_id");
                    OptionalInt key = row.wasNull() ? OptionalInt.empty() : OptionalInt.of(keyItemId);
                    return new DialogPassage(answerId, DialogPassage.Toll.valueOf(row.getString("toll")), key,
                            items.getOrDefault(answerId, List.of()),
                            new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id")));
                },
                mapId, questionId);
    }

    @Override
    public OptionalInt findCurrency(int templateId) {
        return jdbc.query("SELECT item_template_id FROM npc_currencies WHERE npc_template_id = ?",
                        (row, rowNumber) -> row.getInt("item_template_id"), templateId).stream()
                .mapToInt(Integer::intValue)
                .findFirst();
    }

    @Override
    public void placeNpc(NpcSpawn spawn) {
        jdbc.update("INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES (?, ?, ?, ?)",
                spawn.position().mapId(), spawn.position().cellId(), spawn.templateId(), spawn.orientation().id());
    }

    @Override
    public boolean removeNpc(MapPosition position) {
        return jdbc.update("DELETE FROM npc_placements WHERE map_id = ? AND cell_id = ?", position.mapId(),
                position.cellId()) > 0;
    }

    /** Format attendu par le client : cinq numéros de dessin hexadécimaux, 0 pour un emplacement vide. */
    private static String accessories(ResultSet row) throws SQLException {
        StringBuilder text = new StringBuilder();
        for (String column : ACCESSORY_COLUMNS) {
            if (!text.isEmpty()) {
                text.append(',');
            }
            text.append(Integer.toHexString(orDefault(row, column, 0)));
        }
        return text.toString();
    }

    private static int orDefault(ResultSet row, String column, int fallback) throws SQLException {
        int value = row.getInt(column);
        return row.wasNull() ? fallback : value;
    }
}
