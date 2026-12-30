package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.temporis.common.MonsterText;
import fr.emu129.temporis.common.SeasonTable;

/** Les créatures qu'appellent les sorts de la saison : un grade par rang du sort. */
final class SeasonSummons {

    private static final MonsterGradeStats.MonsterCharacteristics NO_CHARACTERISTICS =
            new MonsterGradeStats.MonsterCharacteristics(0, 0, 0, 0, 0);

    private final Map<MonsterTemplate, List<MonsterGradeStats>> monsters = new LinkedHashMap<>();

    private SeasonSummons(List<Integer> rankLevels) {
        for (Map<String, String> row : SeasonTable.read(SeasonSummons.class, "summons.csv")) {
            List<Integer> levels = row.get("level").isEmpty() ? rankLevels
                    : Collections.nCopies(rankLevels.size(), number(row, "level"));
            monsters.put(new MonsterTemplate(number(row, "id"), row.get("name"), number(row, "gfx"),
                    MonsterTemplate.DEFAULT_COLORS, levels), IntStream.rangeClosed(1, levels.size())
                    .mapToObj(rank -> grade(row, rank, levels.get(rank - 1))).toList());
        }
    }

    static SeasonSummons read() {
        return new SeasonSummons(SeasonTable.read(SeasonSummons.class, "spell_ranks.csv").stream()
                .map(row -> number(row, "class_spell_level")).toList());
    }

    Map<MonsterTemplate, List<MonsterGradeStats>> monsters() {
        return Map.copyOf(monsters);
    }

    /** Leurs textes, au format de ceux du jeu. */
    String texts() {
        return monsters.entrySet().stream().map(entry -> MonsterText.of(entry.getKey(), entry.getValue()))
                .collect(Collectors.joining());
    }

    private static MonsterGradeStats grade(Map<String, String> row, int rank, int level) {
        List<MonsterGradeStats.MonsterSpell> spells = Arrays.stream(row.get("spells").split(","))
                .map(id -> new MonsterGradeStats.MonsterSpell(Integer.parseInt(id), rank)).toList();
        return new MonsterGradeStats(number(row, "id"), rank, level,
                Integer.parseInt(row.get("life").split("/")[rank - 1]), number(row, "ap"), number(row, "mp"), 0, 0,
                NO_CHARACTERISTICS, Resistances.NONE, spells);
    }

    private static int number(Map<String, String> row, String column) {
        return Integer.parseInt(row.get(column));
    }
}
