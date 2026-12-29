package fr.emu129.temporis.common;

import java.util.List;
import java.util.stream.Collectors;

import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;

/** Écrit un monstre comme le client le lit dans {@code monsters_fr.txt} : son nom, son dessin et ses grades. */
public final class MonsterText {

    private MonsterText() {
    }

    public static String of(MonsterTemplate monster, List<MonsterGradeStats> grades) {
        return "M[" + monster.id() + "] = {" + grades.stream().map(MonsterText::grade).collect(Collectors.joining(", "))
                + ", k: false, a: -1, b: 0, g: " + monster.gfxId() + ", n: \"" + monster.name() + "\"};\n";
    }

    private static String grade(MonsterGradeStats stats) {
        Resistances found = stats.resistances();
        return "g" + stats.grade() + ": {r: [" + found.neutral() + ", " + found.earth() + ", " + found.fire() + ", "
                + found.water() + ", " + found.air() + ", " + found.dodgeActionPoints() + ", "
                + found.dodgeMovementPoints() + "], l: " + stats.level() + "}";
    }
}
