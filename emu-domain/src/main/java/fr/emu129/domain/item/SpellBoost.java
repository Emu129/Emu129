package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Le bonus total qu'apportent les objets portés à un sort pour un effet de {@link SpellModifierEffect} (281 à 292),
 * tel que le client l'attend (paquet SB) pour afficher la portée, le coût et le reste du sort.
 *
 * @param value somme des valeurs ; 1 pour un effet sans valeur (portée modifiable, lancer en ligne, ligne de vue)
 */
public record SpellBoost(int effectId, int spellId, int value) {

    private static final int BOOSTABLE_RANGE = 282;
    private static final int NO_LINE = 288;
    private static final int NO_LINE_OF_SIGHT = 289;

    /** Les bonus de sort de ces effets d'objets, additionnés par effet et par sort. */
    public static List<SpellBoost> of(List<ItemEffect> effects) {
        Map<List<Integer>, Integer> totals = new LinkedHashMap<>();
        for (ItemEffect effect : effects) {
            if (SpellModifierEffect.is(effect.effectId())) {
                int value = flag(effect.effectId()) ? 1 : SpellModifierEffect.value(effect);
                totals.merge(List.of(effect.effectId(), SpellModifierEffect.spellId(effect)), value,
                        flag(effect.effectId()) ? (a, b) -> 1 : Integer::sum);
            }
        }
        List<SpellBoost> boosts = new ArrayList<>();
        totals.forEach((key, value) -> boosts.add(new SpellBoost(key.get(0), key.get(1), value)));
        return boosts;
    }

    private static boolean flag(int effectId) {
        return effectId == BOOSTABLE_RANGE || effectId == NO_LINE || effectId == NO_LINE_OF_SIGHT;
    }
}
