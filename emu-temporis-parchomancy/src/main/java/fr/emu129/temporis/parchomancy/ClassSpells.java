package fr.emu129.temporis.parchomancy;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.spell.Spell;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Les sorts de classe de la saison : un passif et quatre actifs, qui montent seuls. Une classe dont les effets ne sont
 * pas tous dans {@code spell_effects.csv} garde ses sorts du jeu.
 */
final class ClassSpells {

    private final SpellSheets sheets = new SpellSheets();
    /** Sa catégorie dans la fenêtre de collection du client. */
    private static final int CLASS_CATEGORY = 10;

    private final Map<Breed, List<Spell>> byBreed = new EnumMap<>(Breed.class);
    private final List<Spell> triggered;

    private ClassSpells() {
        List<Integer> rankLevels = read("spell_ranks.csv")
                .map(row -> Integer.parseInt(row.get("class_spell_level"))).toList();
        read("class_spells.csv").collect(Collectors.groupingBy(row -> row.get("breed"))).forEach((breed, rows) -> {
            if (rows.stream().allMatch(row -> sheets.hasEffects(Integer.parseInt(row.get("id"))))) {
                byBreed.put(Breed.fromId(Integer.parseInt(breed)).orElseThrow(),
                        rows.stream().map(row -> sheets.spell(row, rankLevels)).toList());
            }
        });
        triggered = Stream.concat(read("triggered_spells.csv"), read("summon_spells.csv"))
                .map(row -> sheets.spell(row, rankLevels)).toList();
    }

    static ClassSpells read() {
        return new ClassSpells();
    }

    private static Stream<Map<String, String>> read(String file) {
        return SeasonTable.read(ClassSpells.class, file).stream();
    }

    /** Les classes qui ont leurs sorts de la saison. */
    Map<Breed, List<Spell>> byBreed() {
        return Map.copyOf(byBreed);
    }

    /** Les sorts que personne ne lance : ceux de leurs pièges, glyphes et invocations. */
    List<Spell> triggered() {
        return triggered;
    }

    /** Les textes de tous ces sorts, au format de ceux du jeu. */
    String texts() {
        return Stream.concat(byBreed.entrySet().stream().flatMap(breed -> breed.getValue().stream()
                        .map(spell -> sheets.text(spell, Map.of("c", CLASS_CATEGORY, "b", breed.getKey().id(),
                                "p", spell.passive())))),
                triggered.stream().map(sheets::text))
                .collect(Collectors.joining());
    }
}
