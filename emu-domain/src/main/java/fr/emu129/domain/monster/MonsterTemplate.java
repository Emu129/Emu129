package fr.emu129.domain.monster;

import java.util.List;
import java.util.Objects;

/**
 * Espèce de monstre.
 *
 * @param colors trois couleurs hexadécimales séparées par des virgules, -1 pour celle du dessin
 * @param levels niveau de chaque grade, du plus faible au plus fort
 */
public record MonsterTemplate(int id, String name, int gfxId, String colors, List<Integer> levels) {

    public static final String DEFAULT_COLORS = "-1,-1,-1";

    public MonsterTemplate {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(colors, "colors");
        levels = List.copyOf(levels);
    }

    public boolean hasLevel(int level) {
        return levels.contains(level);
    }

    public List<Integer> levelsBetween(int minimum, int maximum) {
        return levels.stream().filter(level -> level >= minimum && level <= maximum).toList();
    }
}
