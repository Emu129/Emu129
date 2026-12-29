package fr.emu129.temporis.common;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Un sort d'une saison, écrit comme ceux du jeu dans lang/text/spells : ce que le client montre et vérifie. */
public final class SpellText {

    private SpellText() {
    }

    public static String of(Spell spell, String description) {
        return of(spell, description, Map.of());
    }

    /** @param traits ce que le client Retro range avec le sort (« c » : sa catégorie…), écrit tel quel */
    public static String of(Spell spell, String description, Map<String, Object> traits) {
        String levels = spell.levels().stream().map(level -> "l" + level.grade() + ": " + level(level))
                .collect(Collectors.joining(", "));
        return "S[" + spell.id() + "] = {" + levels + ", d: " + quoted(description) + ", n: " + quoted(spell.name())
                + new TreeMap<>(traits).entrySet().stream()
                .map(trait -> ", " + trait.getKey() + ": " + trait.getValue()).collect(Collectors.joining()) + "};\n";
    }

    private static String level(SpellLevel level) {
        SpellLevel.CastRange range = level.range();
        SpellLevel.CastLimits limits = level.limits();
        String areas = Stream.concat(level.effects().stream(), level.criticalEffects().stream())
                .map(effect -> area(effect.area())).collect(Collectors.joining());
        return Stream.of(effects(level.effects()), effects(level.criticalEffects()), level.actionPoints(), range.min(),
                range.max(), level.criticalHitRate(), level.criticalFailureRate(), range.lineOnly(),
                range.lineOfSight(), range.freeCell(), range.boostable(), 0, limits.perTurn(), limits.perTarget(),
                limits.cooldown(), quoted(areas), states(level.requiredStates()), states(level.forbiddenStates()),
                level.requiredLevel(), level.criticalFailureEndsTurn())
                .map(String::valueOf).collect(Collectors.joining(", ", "[", "]"));
    }

    private static String states(Collection<Integer> states) {
        return states.stream().sorted().map(String::valueOf).collect(Collectors.joining(", ", "[", "]"));
    }

    private static String effects(List<SpellEffect> effects) {
        return effects.isEmpty() ? "null" : effects.stream().map(SpellText::effect)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private static String effect(SpellEffect effect) {
        return "[" + effect.effectId() + ", " + effect.param1() + ", " + optional(effect.param2()) + ", "
                + optional(effect.param3()) + ", " + effect.duration() + ", " + effect.chance() + ", "
                + quoted(effect.dice()) + "]";
    }

    private static String optional(int parameter) {
        return parameter == 0 ? "null" : String.valueOf(parameter);
    }

    /** La forme, puis la taille écrite « a » pour 0, « b » pour 1… */
    private static String area(AreaOfEffect area) {
        return String.valueOf(area.shape()) + (char) ('a' + area.size());
    }

    private static String quoted(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
