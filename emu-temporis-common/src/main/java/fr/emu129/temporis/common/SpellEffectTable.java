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
 * {@code spell;effect;min;max;param3;duration;chance;area;targets}. Une valeur est donnée pour tous les rangs, ou une par rang
 * ({@code 7/13/20}).
 */
public final class SpellEffectTable {

    private static final String RANKS = "/";
    /** Un coup critique fait un cinquième de dommages en plus, comme la plupart des sorts du jeu. */
    private static final int CRITICAL_BONUS_DIVISOR = 5;
    private static final Map<String, EffectTargets> TARGETS = Map.of(
            "anyone", EffectTargets.ANYONE,
            "enemies", new EffectTargets(EffectTargets.NOT_ALLIES),
            "allies", new EffectTargets(EffectTargets.NOT_ENEMIES),
            "caster", new EffectTargets(EffectTargets.ONLY_CASTER),
            "others", new EffectTargets(EffectTargets.NOT_CASTER),
            "friends", new EffectTargets(EffectTargets.NOT_ENEMIES + EffectTargets.NOT_CASTER),
            "aimed_self", new EffectTargets(EffectTargets.AIMED_AT_SELF),
            "aimed_elsewhere", new EffectTargets(EffectTargets.AIMED_ELSEWHERE + EffectTargets.NOT_CASTER));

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
        return rows.getOrDefault(spellId, List.of()).stream().map(row -> effect(row, rank)).toList();
    }

    /** Ce que fait un coup critique : les mêmes effets, avec plus de dommages ; vide si le sort n'en fait pas. */
    public List<SpellEffect> criticalEffects(int spellId, int rank) {
        List<SpellEffect> effects = effects(spellId, rank);
        if (effects.stream().noneMatch(SpellEffectTable::hurts)) {
            return List.of();
        }
        return effects.stream().map(effect -> hurts(effect) ? critical(effect) : effect).toList();
    }

    private static boolean hurts(SpellEffect effect) {
        return EffectKind.of(effect.effectId()).filter(EffectKind::hurts).isPresent();
    }

    private static SpellEffect critical(SpellEffect effect) {
        return rolled(effect.effectId(), raised(effect.param1()), raised(effect.param2()), effect.param3(),
                effect.duration(), effect.chance(), effect.area(), effect.targets());
    }

    private static int raised(int value) {
        return value + Math.ceilDiv(value, CRITICAL_BONUS_DIVISOR);
    }

    private static SpellEffect effect(Map<String, String> row, int rank) {
        EffectTargets targets = TARGETS.get(row.get("targets"));
        if (targets == null) {
            throw new IllegalArgumentException("Unknown targets " + row.get("targets") + " for spell "
                    + row.get("spell"));
        }
        return rolled(Integer.parseInt(row.get("effect")), atRank(row.get("min"), rank), atRank(row.get("max"), rank),
                atRank(row.get("param3"), rank), Integer.parseInt(row.get("duration")),
                atRank(row.get("chance"), rank), area(row.get("area")), targets);
    }

    private static SpellEffect rolled(int effectId, int min, int max, int param3, int duration, int chance,
                                      AreaOfEffect area, EffectTargets targets) {
        String dice = max > min ? "1d" + (max - min + 1) + "+" + (min - 1) : "0d0+" + min;
        return new SpellEffect(effectId, min, max, param3, duration, chance, dice, area, targets);
    }

    private static int atRank(String values, int rank) {
        if (values.isEmpty()) {
            return 0;
        }
        String[] byRank = values.split(RANKS);
        return Integer.parseInt(byRank.length == 1 ? byRank[0] : byRank[rank - 1]);
    }

    private static AreaOfEffect area(String text) {
        return text.isEmpty() ? AreaOfEffect.SINGLE_CELL
                : new AreaOfEffect(text.charAt(0), Integer.parseInt(text.substring(1)));
    }
}
