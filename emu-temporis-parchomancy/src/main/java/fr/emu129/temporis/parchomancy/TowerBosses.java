package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.temporis.common.MonsterText;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.temporis.common.SeasonTable;

/** Les chefs de la Tour des défis, qu'on ne croise nulle part ailleurs : un seul grade chacun. */
final class TowerBosses {

    private static final int ONLY_GRADE = 1;
    private static final double ALWAYS = 100;
    private static final int AS_IN_THE_VIDEOS = 100;
    private static final int PERCENT = 100;

    private TowerBosses() {
    }

    static Map<MonsterTemplate, List<MonsterGradeStats>> read() {
        return read(AS_IN_THE_VIDEOS);
    }

    /** La vie des chefs est celle des vidéos, où l'on vient à quatre ; un petit serveur peut la baisser. */
    static Map<MonsterTemplate, List<MonsterGradeStats>> read(PluginSettings settings) {
        return read(settings.integer("tower-life", AS_IN_THE_VIDEOS));
    }

    private static Map<MonsterTemplate, List<MonsterGradeStats>> read(int lifePercent) {
        Map<MonsterTemplate, List<MonsterGradeStats>> bosses = new LinkedHashMap<>();
        SeasonTable.read(TowerBosses.class, "tower_bosses.csv").forEach(row -> bosses.put(new MonsterTemplate(
                number(row, "id"), row.get("name"), number(row, "gfx"), colors(row.get("colors")),
                List.of(number(row, "level"))), List.of(grade(row, lifePercent))));
        return bosses;
    }

    /** Le Dofus de chaque étage, à chaque vainqueur qui n'en a pas sur lui ; tous sauf réglage du serveur. */
    static void drop(PluginMonsters monsters, PluginSettings settings) {
        double percent = settings.decimal("tower-dofus-drop", ALWAYS);
        SeasonTable.read(TowerBosses.class, "tower_bosses.csv").forEach(row -> Arrays.stream(row.get("drops").split(","))
                .filter(item -> !item.isEmpty()).forEach(item -> monsters.addDrop(number(row, "id"), new MonsterLoot.Drop(
                        Integer.parseInt(item), percent, 0, 0, new DropCondition.FirstCopy(), Set.of()))));
    }

    /** Leurs textes, au format de ceux du jeu. */
    static String texts() {
        return read().entrySet().stream().map(boss -> MonsterText.of(boss.getKey(), boss.getValue()))
                .collect(Collectors.joining());
    }

    private static MonsterGradeStats grade(Map<String, String> row, int lifePercent) {
        int points = number(row, "characteristic");
        List<MonsterGradeStats.MonsterSpell> spells = Arrays.stream(row.get("spells").split(","))
                .filter(spell -> !spell.isEmpty())
                .map(spell -> spell.split(":")).map(parts -> new MonsterGradeStats.MonsterSpell(
                        Integer.parseInt(parts[0]), Integer.parseInt(parts[1]))).toList();
        return new MonsterGradeStats(number(row, "id"), ONLY_GRADE, number(row, "level"),
                Math.max(1, number(row, "life") * lifePercent / PERCENT),
                number(row, "ap"), number(row, "mp"), number(row, "initiative"), number(row, "experience"),
                new MonsterGradeStats.MonsterCharacteristics(points, 0, points, points, points),
                resistances(row.get("resistances")), spells);
    }

    private static String colors(String written) {
        return written.isEmpty() ? MonsterTemplate.DEFAULT_COLORS : written;
    }

    private static Resistances resistances(String written) {
        if (written.isEmpty()) {
            return Resistances.NONE;
        }
        int[] found = Arrays.stream(written.split(":")).mapToInt(Integer::parseInt).toArray();
        return new Resistances(found[0], found[1], found[2], found[3], found[4], found[5], found[6]);
    }

    private static int number(Map<String, String> row, String column) {
        return Integer.parseInt(row.get(column));
    }
}
