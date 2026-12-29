package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.EncyclopediaSource;

/** L'encyclopédie du site, lue d'un bloc dans la base monde (quelques requêtes, à la première visite). */
public final class JdbcEncyclopediaSource implements EncyclopediaSource {

    private final JdbcTemplate jdbc;
    private final DropScope dropScope;

    public JdbcEncyclopediaSource(JdbcTemplate jdbc) {
        this(jdbc, DropScope.PERMANENT);
    }

    /** @param dropScope butins qui comptent */
    public JdbcEncyclopediaSource(JdbcTemplate jdbc, DropScope dropScope) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.dropScope = Objects.requireNonNull(dropScope, "dropScope");
    }

    @Override
    public Snapshot load() {
        return new Snapshot(monsters(), itemTypes(), items(), sets(), drops(), ingredients(), recipeJobs(),
                spawns(), dungeons());
    }

    private List<MonsterRow> monsters() {
        Map<Integer, List<GradeRow>> grades = new HashMap<>();
        jdbc.query("""
                SELECT monster_id, grade, level, life, action_points, movement_points, initiative, experience,
                       strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire,
                       resist_water, resist_air, dodge_action_points, dodge_movement_points
                FROM monster_grades ORDER BY monster_id, grade""", row -> {
            grades.computeIfAbsent(row.getInt("monster_id"), key -> new ArrayList<>()).add(new GradeRow(
                    row.getInt("grade"), row.getInt("level"), row.getInt("life"), row.getInt("action_points"),
                    row.getInt("movement_points"), row.getInt("initiative"), row.getInt("experience"),
                    row.getInt("strength"), row.getInt("wisdom"), row.getInt("intelligence"), row.getInt("chance"),
                    row.getInt("agility"), row.getInt("resist_neutral"), row.getInt("resist_earth"),
                    row.getInt("resist_fire"), row.getInt("resist_water"), row.getInt("resist_air"),
                    row.getInt("dodge_action_points"), row.getInt("dodge_movement_points")));
        });
        return jdbc.query("SELECT id, name, gfx_id, min_kamas, max_kamas FROM monsters ORDER BY id",
                (row, index) -> new MonsterRow(row.getInt("id"), row.getString("name"), row.getInt("gfx_id"),
                        row.getInt("min_kamas"), row.getInt("max_kamas"), grades.getOrDefault(row.getInt("id"), List.of())));
    }

    private List<ItemTypeRow> itemTypes() {
        return jdbc.query("SELECT id, super_type_id, name FROM item_types ORDER BY id",
                (row, index) -> new ItemTypeRow(row.getInt("id"), row.getInt("super_type_id"),
                        row.getString("name")));
    }

    private List<ItemRow> items() {
        Map<Integer, List<EffectRow>> effects = new HashMap<>();
        jdbc.query("""
                SELECT template_id, effect_id, min_value, max_value FROM item_template_effects
                ORDER BY template_id, position""", row -> {
            effects.computeIfAbsent(row.getInt("template_id"), key -> new ArrayList<>())
                    .add(new EffectRow(row.getInt("effect_id"), row.getInt("min_value"), row.getInt("max_value")));
        });
        return jdbc.query("""
                SELECT t.id, t.name, t.type_id, t.level, t.weight, t.price, c.expression
                FROM item_templates t LEFT JOIN item_template_conditions c ON c.template_id = t.id
                ORDER BY t.id""", (row, index) -> new ItemRow(row.getInt("id"), row.getString("name"),
                row.getInt("type_id"), row.getInt("level"), row.getInt("weight"), row.getInt("price"),
                Objects.requireNonNullElse(row.getString("expression"), ""),
                effects.getOrDefault(row.getInt("id"), List.of())));
    }

    private List<SetRow> sets() {
        Map<Integer, List<Integer>> items = new HashMap<>();
        jdbc.query("SELECT set_id, item_template_id FROM item_set_items ORDER BY set_id, position", row -> {
            items.computeIfAbsent(row.getInt("set_id"), key -> new ArrayList<>())
                    .add(row.getInt("item_template_id"));
        });
        Map<Integer, Map<Integer, List<EffectRow>>> bonuses = new HashMap<>();
        jdbc.query("""
                SELECT set_id, item_count, effect_id, value FROM item_set_bonuses
                ORDER BY set_id, item_count, position""", row -> {
            bonuses.computeIfAbsent(row.getInt("set_id"), key -> new TreeMap<>())
                    .computeIfAbsent(row.getInt("item_count"), key -> new ArrayList<>())
                    .add(new EffectRow(row.getInt("effect_id"), row.getInt("value"), row.getInt("value")));
        });
        return jdbc.query("SELECT id, name FROM item_sets ORDER BY id",
                (row, index) -> new SetRow(row.getInt("id"), row.getString("name"),
                        items.getOrDefault(row.getInt("id"), List.of()),
                        bonuses.getOrDefault(row.getInt("id"), Map.of())));
    }

    private List<DropRow> drops() {
        return jdbc.query("SELECT monster_id, item_template_id, percent, threshold, max_per_fight FROM monster_drops"
                        + " WHERE " + dropScope.condition(),
                (row, index) -> new DropRow(row.getInt("monster_id"), row.getInt("item_template_id"),
                        row.getDouble("percent"), row.getInt("threshold"), row.getInt("max_per_fight")));
    }

    private List<IngredientRow> ingredients() {
        return jdbc.query("SELECT item_template_id, ingredient_template_id, quantity FROM recipe_ingredients",
                (row, index) -> new IngredientRow(row.getInt("item_template_id"),
                        row.getInt("ingredient_template_id"), row.getInt("quantity")));
    }

    /** Métier qui fabrique chaque objet : le premier trouvé, s'il y en a plusieurs. */
    private Map<Integer, String> recipeJobs() {
        Map<Integer, String> jobs = new LinkedHashMap<>();
        jdbc.query("""
                SELECT r.item_template_id, j.name
                FROM skill_recipes r JOIN job_skills s ON s.skill_id = r.skill_id JOIN jobs j ON j.id = s.job_id
                ORDER BY r.item_template_id, j.id""", row -> {
            jobs.putIfAbsent(row.getInt("item_template_id"), row.getString("name"));
        });
        return jobs;
    }

    /** Comme le client, un nom de sous-zone qui commence par « // » laisse la place à celui de la zone. */
    private List<DungeonRow> dungeons() {
        Map<Integer, List<Integer>> bosses = new HashMap<>();
        jdbc.query("SELECT dungeon_id, monster_id FROM dungeon_guide_bosses ORDER BY dungeon_id, monster_id", row -> {
            bosses.computeIfAbsent(row.getInt("dungeon_id"), key -> new ArrayList<>()).add(row.getInt("monster_id"));
        });
        Map<Integer, Map<Integer, List<Integer>>> rooms = new HashMap<>();
        jdbc.query("""
                SELECT r.dungeon_id, r.position, c.monster_id
                FROM dungeon_guide_rooms r JOIN map_monster_candidates c ON c.map_id = r.map_id
                UNION
                SELECT r.dungeon_id, r.position, f.monster_id
                FROM dungeon_guide_rooms r JOIN fixed_monster_groups g ON g.map_id = r.map_id
                JOIN fixed_monster_group_members f ON f.group_id = g.id""", row -> {
            rooms.computeIfAbsent(row.getInt(1), key -> new TreeMap<>())
                    .computeIfAbsent(row.getInt(2), key -> new ArrayList<>()).add(row.getInt(3));
        });
        return jdbc.query("""
                SELECT d.id, d.key_item_id, u.name, u.level, u.free_order, m.x, m.y,
                       CASE WHEN s.name LIKE '//%' THEN a.name ELSE s.name END AS place
                FROM dungeons d JOIN dungeon_guides u ON u.dungeon_id = d.id
                JOIN maps m ON m.id = d.entrance_map_id JOIN sub_areas s ON s.id = m.sub_area_id
                JOIN areas a ON a.id = s.area_id
                ORDER BY d.id""",
                (row, index) -> new DungeonRow(row.getInt("id"), row.getString("name"), row.getInt("level"),
                        row.getBoolean("free_order"), row.getInt("key_item_id"),
                        new PlaceRow(row.getInt("x"), row.getInt("y"), row.getString("place")),
                        bosses.getOrDefault(row.getInt("id"), List.of()),
                        List.copyOf(rooms.getOrDefault(row.getInt("id"), Map.of()).values())));
    }

    /** Sous-zones des cartes où le monstre peut apparaître, en groupe aléatoire ou fixe. */
    private List<SpawnRow> spawns() {
        return jdbc.query("""
                SELECT DISTINCT c.monster_id, s.id, s.name
                FROM map_monster_candidates c JOIN maps m ON m.id = c.map_id JOIN sub_areas s ON s.id = m.sub_area_id
                UNION
                SELECT DISTINCT f.monster_id, s.id, s.name
                FROM fixed_monster_group_members f JOIN fixed_monster_groups g ON g.id = f.group_id
                JOIN maps m ON m.id = g.map_id JOIN sub_areas s ON s.id = m.sub_area_id""",
                (row, index) -> new SpawnRow(row.getInt(1), row.getInt(2), row.getString(3)));
    }
}
