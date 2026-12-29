package fr.emu129.temporis.parchomancy;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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

    /** Pose d'un piège ou d'un glyphe : sur une case libre, sans ligne de vue. */
    private static final Set<Integer> PLACED_EFFECTS = Set.of(400, 401);

    private final SpellEffectTable effects = SpellEffectTable.read(ClassSpells.class, "spell_effects.csv");
    private final Map<Integer, Map<String, String>> looks = read("spell_looks.csv")
            .collect(Collectors.toMap(row -> number(row, "spell"), Function.identity()));
    private final List<Integer> rankLevels = read("spell_ranks.csv").map(row -> number(row, "class_spell_level"))
            .toList();
    private final Map<Breed, List<Spell>> byBreed = new EnumMap<>(Breed.class);
    private final List<Spell> triggered;

    private ClassSpells() {
        read("class_spells.csv").collect(Collectors.groupingBy(row -> number(row, "breed"))).forEach((breed, rows) -> {
            if (rows.stream().allMatch(row -> effects.spells().contains(number(row, "id")))) {
                byBreed.put(Breed.fromId(breed).orElseThrow(), rows.stream().map(this::spell).toList());
            }
        });
        triggered = Stream.concat(read("triggered_spells.csv"), read("summon_spells.csv")).map(this::spell).toList();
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
        return Stream.concat(byBreed.values().stream().flatMap(List::stream), triggered.stream())
                .map(spell -> SpellText.of(spell, looks.get(spell.id()).get("description")))
                .collect(Collectors.joining());
    }

    private Spell spell(Map<String, String> row) {
        Map<String, String> look = looks.get(number(row, "id"));
        List<SpellLevel> levels = IntStream.rangeClosed(1, rankLevels.size()).mapToObj(rank -> level(row, rank))
                .toList();
        return new Spell(number(row, "id"), row.get("name"), levels,
                new SpellAnimation(number(look, "sprite"), look.get("sprite_infos")), passive(row));
    }

    private static boolean passive(Map<String, String> row) {
        return PASSIVE_SLOT.equals(row.get("slot"));
    }

    private SpellLevel level(Map<String, String> row, int rank) {
        int id = number(row, "id");
        int maxRange = number(row, "max_range");
        List<SpellEffect> normal = effects.effects(id, rank);
        List<SpellEffect> critical = effects.criticalEffects(id, rank);
        String cell = row.getOrDefault("cell", "");
        boolean placed = normal.stream().anyMatch(effect -> PLACED_EFFECTS.contains(effect.effectId()));
        return new SpellLevel(id, rank, rankLevels.get(rank - 1), number(row, "ap"),
                new SpellLevel.CastRange(number(row, "min_range"), maxRange, maxRange > 1, cell.contains("line"),
                        maxRange > 0 && !placed, placed || cell.contains("free")),
                critical.isEmpty() ? 0 : CRITICAL_HIT_RATE, passive(row) ? 0 : CRITICAL_FAILURE_RATE, false,
                new SpellLevel.CastLimits(number(row, "per_turn"), 0, number(row, "cooldown")),
                normal, critical, requiredStates(row), passive(row) ? Set.of() : FORBIDDEN_STATES);
    }

    private static Set<Integer> requiredStates(Map<String, String> row) {
        int state = number(row, "state");
        return state == 0 ? Set.of() : Set.of(state);
    }

    /** @return 0 si la case est vide, ou si la table n'a pas cette colonne */
    private static int number(Map<String, String> row, String column) {
        String value = row.getOrDefault(column, "");
        return value.isEmpty() ? 0 : Integer.parseInt(value);
    }
}
