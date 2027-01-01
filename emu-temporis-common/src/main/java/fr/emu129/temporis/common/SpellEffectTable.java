package fr.emu129.temporis.common;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.SpellEffect;

/**
 * Les effets des sorts d'une saison, lus dans un fichier dont chaque ligne est un effet :
 * {@code spell;effect;min;max;critical_min;critical_max;param3;duration;chance;area;targets}. Une valeur est donnée pour tous
 * les rangs, ou une par rang ({@code 7/13/20}). Sans valeurs de coup critique, celui-ci ne change que les dommages ; un
 * effet marqué {@code -} n'y a pas lieu. {@code -} dans {@code min} : l'effet n'a lieu que sur un coup critique.
 */
public final class SpellEffectTable {

    private static final String RANKS = "/";
    private static final String CRITICAL_MIN = "critical_min";
    private static final String MIN = "min";
    private static final String NOT_HERE = "-";
    /** Sans valeurs données, un coup critique fait un cinquième de dommages en plus, comme la plupart des sorts du jeu. */
    private static final int CRITICAL_BONUS_DIVISOR = 5;
    private static final Map<String, EffectTargets> TARGETS = Map.ofEntries(
            Map.entry("anyone", EffectTargets.ANYONE),
            Map.entry("enemies", new EffectTargets(EffectTargets.NOT_ALLIES)),
            Map.entry("allies", new EffectTargets(EffectTargets.NOT_ENEMIES)),
            Map.entry("caster", new EffectTargets(EffectTargets.ONLY_CASTER)),
            Map.entry("others", new EffectTargets(EffectTargets.NOT_CASTER)),
            Map.entry("friends", new EffectTargets(EffectTargets.NOT_ENEMIES + EffectTargets.NOT_CASTER)),
            Map.entry("aimed_self", new EffectTargets(EffectTargets.AIMED_AT_SELF)),
            Map.entry("aimed_elsewhere", new EffectTargets(EffectTargets.AIMED_ELSEWHERE + EffectTargets.NOT_CASTER)),
            Map.entry("odd_rounds", new EffectTargets(EffectTargets.ODD_ROUNDS)),
            Map.entry("even_rounds", new EffectTargets(EffectTargets.EVEN_ROUNDS)),
            Map.entry("bontarian", new EffectTargets(EffectTargets.BONTARIAN)),
            Map.entry("brakmarian", new EffectTargets(EffectTargets.BRAKMARIAN)),
            Map.entry("no_city", new EffectTargets(EffectTargets.OF_NO_CITY)),
            Map.entry("pair", new EffectTargets(EffectTargets.PAIR)),
            Map.entry("two_pairs", new EffectTargets(EffectTargets.TWO_PAIRS)),
            Map.entry("three_of_a_kind", new EffectTargets(EffectTargets.THREE_OF_A_KIND)),
            Map.entry("four_of_a_kind", new EffectTargets(EffectTargets.FOUR_OF_A_KIND)),
            Map.entry("unhurt", new EffectTargets(EffectTargets.UNHURT)),
            Map.entry("hurt", new EffectTargets(EffectTargets.HURT)),
            Map.entry("wounded", new EffectTargets(EffectTargets.WOUNDED)),
            Map.entry("dying", new EffectTargets(EffectTargets.DYING)),
            Map.entry("same_roll", new EffectTargets(EffectTargets.SAME_ROLL)));

    private final Map<Integer, List<Map<String, String>>> rows;

    private SpellEffectTable(Map<Integer, List<Map<String, String>>> rows) {
        this.rows = rows;
    }

    public static SpellEffectTable read(Class<?> season, String file) {
        return new SpellEffectTable(SeasonTable.read(season, file).stream()
                .collect(Collectors.groupingBy(row -> Integer.parseInt(row.get("spell")))));
    }

    /** Les sorts qui ont des effets. */
    public Set<Integer> spells() {
        return rows.keySet();
    }

    /** Ce que fait ce sort à ce rang (1 pour le premier), dans l'ordre du fichier. */
    public List<SpellEffect> effects(int spellId, int rank) {
        return rows.getOrDefault(spellId, List.of()).stream().filter(SpellEffectTable::always)
                .map(row -> effect(row, rank)).toList();
    }

    /** Ce que fait un coup critique ; vide si le sort n'en fait pas. */
    public List<SpellEffect> criticalEffects(int spellId, int rank) {
        List<Map<String, String>> effects = rows.getOrDefault(spellId, List.of());
        if (effects.stream().noneMatch(row -> !row.get(CRITICAL_MIN).isEmpty()
                || always(row) && hurts(effect(row, rank)))) {
            return List.of();
        }
        return effects.stream().filter(row -> !row.get(CRITICAL_MIN).equals(NOT_HERE))
                .map(row -> criticalEffect(row, rank)).toList();
    }

    private static boolean always(Map<String, String> row) {
        return !row.get(MIN).equals(NOT_HERE);
    }

    private static SpellEffect criticalEffect(Map<String, String> row, int rank) {
        if (!row.get(CRITICAL_MIN).isEmpty()) {
            return effect(row, rank, CRITICAL_MIN, "critical_max");
        }
        SpellEffect normal = effect(row, rank);
        return hurts(normal) ? raised(normal) : normal;
    }

    private static boolean hurts(SpellEffect effect) {
        return EffectKind.of(effect.effectId()).filter(EffectKind::hurts).isPresent();
    }

    private static SpellEffect raised(SpellEffect effect) {
        return rolled(effect.effectId(), raised(effect.param1()), raised(effect.param2()), effect.param3(),
                effect.duration(), effect.chance(), effect.area(), effect.targets());
    }

    private static int raised(int value) {
        return value + Math.ceilDiv(value, CRITICAL_BONUS_DIVISOR);
    }

    private static SpellEffect effect(Map<String, String> row, int rank) {
        return effect(row, rank, MIN, "max");
    }

    private static SpellEffect effect(Map<String, String> row, int rank, String min, String max) {
        return rolled(Integer.parseInt(row.get("effect")), atRank(row.get(min), rank), atRank(row.get(max), rank),
                atRank(row.get("param3"), rank), atRank(row.get("duration"), rank),
                atRank(row.get("chance"), rank), area(ofRank(row.get("area"), rank)), targets(row));
    }

    /** Une cible, et les conditions de l'effet s'il en a : « enemies+odd_rounds ». */
    private static EffectTargets targets(Map<String, String> row) {
        EffectTargets targets = EffectTargets.ANYONE;
        for (String name : row.get("targets").split("\\+")) {
            EffectTargets known = TARGETS.get(name);
            if (known == null) {
                throw new IllegalArgumentException("Unknown targets " + name + " for spell " + row.get("spell"));
            }
            targets = targets.and(known);
        }
        return targets;
    }

    private static SpellEffect rolled(int effectId, int min, int max, int param3, int duration, int chance,
                                      AreaOfEffect area, EffectTargets targets) {
        String dice = max > min ? "1d" + (max - min + 1) + "+" + (min - 1) : "0d0+" + min;
        return new SpellEffect(effectId, min, max, param3, duration, chance, dice, area, targets);
    }

    /** La valeur de ce rang dans « 7/13/20 », ou celle de tous ; 0 pour une case vide. */
    public static int atRank(String values, int rank) {
        return values.isEmpty() ? 0 : Integer.parseInt(ofRank(values, rank));
    }

    /** Ce que dit cette case pour ce rang : « line » pour tous, ou « line/line/any ». */
    public static String ofRank(String values, int rank) {
        String[] byRank = values.split(RANKS);
        return byRank.length == 1 ? byRank[0] : byRank[rank - 1];
    }

    private static AreaOfEffect area(String text) {
        return text.isEmpty() ? AreaOfEffect.SINGLE_CELL
                : new AreaOfEffect(text.charAt(0), Integer.parseInt(text.substring(1)));
    }
}
