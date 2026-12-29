package fr.emu129.temporis.parchomancy;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.temporis.common.SeasonTable;
import fr.emu129.temporis.common.SpellEffectTable;
import fr.emu129.temporis.common.SpellText;

/**
 * Les sorts de classe de la saison : un passif et quatre actifs, qui montent seuls. Une classe dont les effets ne sont
 * pas tous dans {@code spell_effects.csv} garde ses sorts du jeu.
 */
final class ClassSpells {

    private static final String PASSIVE_SLOT = "0";
    private static final int CRITICAL_HIT_RATE = 50;
    private static final int CRITICAL_FAILURE_RATE = 100;
    /** États qui empêchent de lancer presque tous les sorts du jeu (porteur, porté, affaibli…). */
    private static final Set<Integer> FORBIDDEN_STATES = Set.of(1, 3, 18, 19, 41);

    private final Map<Breed, List<Spell>> spells = new EnumMap<>(Breed.class);
    private final Map<Integer, String> descriptions = new LinkedHashMap<>();

    private ClassSpells() {
    }

    static ClassSpells read() {
        SpellEffectTable effects = SpellEffectTable.read(ClassSpells.class, "spell_effects.csv");
        Map<Integer, Map<String, String>> looks = SeasonTable.read(ClassSpells.class, "spell_looks.csv").stream()
                .collect(Collectors.toMap(row -> number(row, "spell"), Function.identity()));
        List<Integer> rankLevels = SeasonTable.read(ClassSpells.class, "spell_ranks.csv").stream()
                .map(row -> number(row, "class_spell_level")).toList();
        ClassSpells result = new ClassSpells();
        SeasonTable.read(ClassSpells.class, "class_spells.csv").stream()
                .collect(Collectors.groupingBy(row -> number(row, "breed"))).forEach((breed, rows) -> {
                    if (rows.stream().allMatch(row -> effects.spells().contains(number(row, "id")))) {
                        result.spells.put(Breed.fromId(breed).orElseThrow(), rows.stream()
                                .map(row -> spell(row, looks.get(number(row, "id")), effects, rankLevels)).toList());
                        rows.forEach(row -> result.descriptions.put(number(row, "id"),
                                looks.get(number(row, "id")).get("description")));
                    }
                });
        return result;
    }

    /** Les classes qui ont leurs sorts de la saison. */
    Map<Breed, List<Spell>> byBreed() {
        return Map.copyOf(spells);
    }

    /** Leurs textes, au format des sorts du jeu. */
    String texts() {
        return spells.values().stream().flatMap(List::stream)
                .map(spell -> SpellText.of(spell, descriptions.get(spell.id()))).collect(Collectors.joining());
    }

    private static Spell spell(Map<String, String> row, Map<String, String> look, SpellEffectTable effects,
                               List<Integer> rankLevels) {
        int id = number(row, "id");
        boolean passive = row.get("slot").equals(PASSIVE_SLOT);
        List<SpellLevel> levels = IntStream.rangeClosed(1, rankLevels.size())
                .mapToObj(rank -> level(row, rank, rankLevels.get(rank - 1), passive, effects)).toList();
        return new Spell(id, row.get("name"), levels,
                new SpellAnimation(number(look, "sprite"), look.get("sprite_infos")), passive);
    }

    private static SpellLevel level(Map<String, String> row, int rank, int requiredLevel, boolean passive,
                                    SpellEffectTable table) {
        int id = number(row, "id");
        int maxRange = number(row, "max_range");
        List<SpellEffect> critical = table.criticalEffects(id, rank);
        return new SpellLevel(id, rank, requiredLevel, number(row, "ap"),
                new SpellLevel.CastRange(number(row, "min_range"), maxRange, maxRange > 1, false, maxRange > 0, false),
                critical.isEmpty() ? 0 : CRITICAL_HIT_RATE, passive ? 0 : CRITICAL_FAILURE_RATE, false,
                new SpellLevel.CastLimits(number(row, "per_turn"), 0, number(row, "cooldown")),
                table.effects(id, rank), critical, Set.of(), passive ? Set.of() : FORBIDDEN_STATES);
    }

    /** @return 0 si la case est vide */
    private static int number(Map<String, String> row, String column) {
        String value = row.get(column);
        return value.isEmpty() ? 0 : Integer.parseInt(value);
    }
}
