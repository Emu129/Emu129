package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.temporis.common.MonsterText;
import fr.emu129.temporis.common.SeasonTable;

/** Les chefs de la Tour des défis, qu'on ne croise nulle part ailleurs : un seul grade chacun. */
final class TowerBosses {

    private static final int ONLY_GRADE = 1;

    private TowerBosses() {
    }

    static Map<MonsterTemplate, List<MonsterGradeStats>> read() {
        Map<MonsterTemplate, List<MonsterGradeStats>> bosses = new LinkedHashMap<>();
        SeasonTable.read(TowerBosses.class, "tower_bosses.csv").forEach(row -> bosses.put(new MonsterTemplate(
                number(row, "id"), row.get("name"), number(row, "gfx"), MonsterTemplate.DEFAULT_COLORS,
                List.of(number(row, "level"))), List.of(grade(row))));
        return bosses;
    }

    /** Leurs textes, au format de ceux du jeu. */
    static String texts() {
        return read().entrySet().stream().map(boss -> MonsterText.of(boss.getKey(), boss.getValue()))
                .collect(Collectors.joining());
    }

    private static MonsterGradeStats grade(Map<String, String> row) {
        int points = number(row, "characteristic");
        List<MonsterGradeStats.MonsterSpell> spells = Arrays.stream(row.get("spells").split(","))
                .map(spell -> spell.split(":")).map(parts -> new MonsterGradeStats.MonsterSpell(
                        Integer.parseInt(parts[0]), Integer.parseInt(parts[1]))).toList();
        return new MonsterGradeStats(number(row, "id"), ONLY_GRADE, number(row, "level"), number(row, "life"),
                number(row, "ap"), number(row, "mp"), 0, number(row, "experience"),
                new MonsterGradeStats.MonsterCharacteristics(points, 0, points, points, points), Resistances.NONE, spells);
    }

    private static int number(Map<String, String> row, String column) {
        return Integer.parseInt(row.get(column));
    }
}
