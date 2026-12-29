package fr.emu129.domain.job;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Le concasseur de Munster : il détruit des équipements et rend des runes de leurs effets.
 *
 * <p>La formule du Retro n'est pas publique ; celle-ci rend environ la moitié de chaque effet, dans les plus grosses
 * runes possibles. Les effets les plus précieux (PA, PM, portée…) rendent bien moins, à proportion de leur poids.
 */
public final class Crushing {

    /** Compétence « Briser un objet », ouverte à tous. */
    public static final int SKILL = 181;
    /** Objets que le concasseur prend à la fois. */
    public static final int SLOTS = 50;

    private static final double RATE = 0.5;
    /** Au-delà de ce poids par point, un effet rend d'autant moins. */
    private static final double COMMON_WEIGHT = 10;
    private static final double LUCK_MIN = 0.8;
    private static final double LUCK_RANGE = 0.4;
    private static final int PRECISION = 10_000;

    private final Map<Integer, List<ForgeRune>> runes = new HashMap<>();
    private final double multiplier;

    /** @param multiplier multiplicateur des runes rendues (1 : celles d'un serveur classique) */
    public Crushing(List<ForgeRune> runes, double multiplier) {
        if (multiplier < 0) {
            throw new IllegalArgumentException("Negative crushing multiplier: " + multiplier);
        }
        this.multiplier = multiplier;
        runes.stream().map(ForgeRune::effectId).distinct().forEach(effectId -> this.runes.put(effectId,
                runes.stream().filter(rune -> rune.effectId() == effectId)
                        .sorted(Comparator.comparingInt(ForgeRune::amount).reversed()
                                .thenComparingInt(ForgeRune::templateId)).toList()));
    }

    /** Seul un équipement se brise ; ni un familier, ni un Dofus, ni une pierre d'âme. */
    public static boolean accepts(ItemTemplate template) {
        ItemSuperType type = template.superType();
        return type.isEquipment() && type != ItemSuperType.PET && type != ItemSuperType.DOFUS
                && type != ItemSuperType.CAPTURE;
    }

    /** Les runes tirées d'un objet portant ces effets : le nombre de chacune, par modèle. */
    public Map<Integer, Integer> crush(List<ItemEffect> effects, RandomGenerator random) {
        Map<Integer, Integer> obtained = new HashMap<>();
        for (ItemEffect effect : effects) {
            List<ForgeRune> sizes = runes.getOrDefault(effect.effectId(), List.of());
            if (sizes.isEmpty() || effect.min() <= 0) {
                continue;
            }
            ForgeRune smallest = sizes.getLast();
            double left = effect.min() * RATE * multiplier * Math.min(1, COMMON_WEIGHT / smallest.unitWeight())
                    * (LUCK_MIN + LUCK_RANGE * random.nextInt(PRECISION) / PRECISION);
            for (ForgeRune rune : sizes) {
                int count = (int) (left / rune.amount());
                add(obtained, rune, count);
                left -= (double) count * rune.amount();
            }
            // Ce qui reste est une chance d'avoir une petite rune de plus.
            if (random.nextInt(PRECISION) < left / smallest.amount() * PRECISION) {
                add(obtained, smallest, 1);
            }
        }
        return obtained;
    }

    private static void add(Map<Integer, Integer> obtained, ForgeRune rune, int count) {
        if (count > 0) {
            obtained.merge(rune.templateId(), count, Integer::sum);
        }
    }
}
