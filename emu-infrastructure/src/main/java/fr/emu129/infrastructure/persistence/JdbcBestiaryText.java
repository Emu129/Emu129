package fr.emu129.infrastructure.persistence;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.function.Function;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Fichier lang « bestiary » de l'encyclopédie du client, écrit depuis la base monde pour montrer les vraies données du
 * jeu : grades, sorts, butins et lieux d'apparition des monstres. Seuls les monstres qu'on peut rencontrer y sont.
 *
 * <p>BST[monstre] = {g1: "niveau,vie,PA,PM,initiative,cinq résistances (neutre, terre, feu, eau, air),esquive PA,esquive
 * PM", …, s1: "sort:niveau,…", …, d: "objet:pourcentage:seuil:maximum,…", a: "sous-zones", m: "cartes des groupes
 * fixes"} et BSD[objet] = "monstres qui le laissent".
 */
public final class JdbcBestiaryText {

    /** Nom du fichier lang. */
    public static final String FILE = "bestiary";

    private static final String MET = """
            (SELECT monster_id FROM map_monster_candidates UNION SELECT monster_id FROM fixed_monster_group_members)""";
    private static final String LIST = ",";

    private final JdbcTemplate jdbc;
    private final DropScope dropScope;

    public JdbcBestiaryText(JdbcTemplate jdbc) {
        this(jdbc, DropScope.PERMANENT);
    }

    /** @param dropScope butins qui comptent */
    public JdbcBestiaryText(JdbcTemplate jdbc, DropScope dropScope) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.dropScope = Objects.requireNonNull(dropScope, "dropScope");
    }

    public String write() {
        Map<Integer, Map<String, StringJoiner>> monsters = new TreeMap<>();
        Map<Integer, StringJoiner> owners = new TreeMap<>();
        readGrades(monsters);
        readSpells(monsters);
        readDrops(monsters, owners);
        readPlaces(monsters);
        StringBuilder text = new StringBuilder("BST = new Object();\n");
        monsters.forEach((id, properties) -> {
            StringJoiner object = new StringJoiner(", ", "{", "}");
            properties.forEach((key, value) -> object.add(key + ": \"" + value + '"'));
            text.append("BST[").append(id).append("] = ").append(object).append(";\n");
        });
        text.append("BSD = new Object();\n");
        owners.forEach((id, value) -> text.append("BSD[").append(id).append("] = \"").append(value).append("\";\n"));
        return text.toString();
    }

    private void readGrades(Map<Integer, Map<String, StringJoiner>> monsters) {
        jdbc.query("""
                SELECT monster_id, grade, level, life, action_points, movement_points, initiative, resist_neutral,
                       resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points
                FROM monster_grades WHERE monster_id IN\040""" + MET + " ORDER BY monster_id, grade", row -> {
            StringJoiner grade = list(monsters, row.getInt("monster_id"), "g" + row.getInt("grade"));
            for (int column = 3; column <= row.getMetaData().getColumnCount(); column++) {
                grade.add(Integer.toString(row.getInt(column)));
            }
        });
    }

    private void readSpells(Map<Integer, Map<String, StringJoiner>> monsters) {
        jdbc.query("""
                SELECT monster_id, grade, spell_id, spell_level
                FROM monster_grade_spells WHERE monster_id IN\040""" + MET + " ORDER BY monster_id, grade, position",
                row -> {
                    list(monsters, row.getInt("monster_id"), "s" + row.getInt("grade"))
                            .add(row.getInt("spell_id") + ":" + row.getInt("spell_level"));
                });
    }

    private void readDrops(Map<Integer, Map<String, StringJoiner>> monsters, Map<Integer, StringJoiner> owners) {
        jdbc.query("""
                SELECT monster_id, item_template_id, percent, threshold, max_per_fight
                FROM monster_drops WHERE monster_id IN\040""" + MET + " AND " + dropScope.condition()
                + " ORDER BY monster_id, percent DESC, item_template_id", row -> {
            BigDecimal percent = row.getBigDecimal("percent").stripTrailingZeros();
            list(monsters, row.getInt("monster_id"), "d").add(row.getInt("item_template_id") + ":"
                    + percent.toPlainString() + ":" + row.getInt("threshold") + ":" + row.getInt("max_per_fight"));
            owners.computeIfAbsent(row.getInt("item_template_id"), joiner()).add(row.getString("monster_id"));
        });
    }

    private void readPlaces(Map<Integer, Map<String, StringJoiner>> monsters) {
        jdbc.query("""
                SELECT DISTINCT c.monster_id, m.sub_area_id FROM map_monster_candidates c JOIN maps m ON m.id = c.map_id
                ORDER BY c.monster_id, m.sub_area_id""", row -> {
            list(monsters, row.getInt(1), "a").add(row.getString(2));
        });
        jdbc.query("""
                SELECT DISTINCT f.monster_id, g.map_id
                FROM fixed_monster_group_members f JOIN fixed_monster_groups g ON g.id = f.group_id
                ORDER BY f.monster_id, g.map_id""", row -> {
            list(monsters, row.getInt(1), "m").add(row.getString(2));
        });
    }

    private static StringJoiner list(Map<Integer, Map<String, StringJoiner>> monsters, int monsterId, String key) {
        return monsters.computeIfAbsent(monsterId, id -> new TreeMap<>()).computeIfAbsent(key, joiner());
    }

    private static <K> Function<K, StringJoiner> joiner() {
        return key -> new StringJoiner(LIST);
    }
}
