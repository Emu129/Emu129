package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Pierre d'âme : tenue en main pendant le combat, elle peut retenir les âmes de tout le groupe vaincu. Pleine, elle le
 * relâche dans une arène, ou se rapporte à qui demande ces âmes.
 *
 * @param chance chances de capturer, en pour cent, avant celles du sort
 * @param power  niveau du plus fort monstre qu'elle peut retenir
 */
public record SoulStone(int chance, int power) {

    static final int EMPTY_TYPE = 83;
    static final int FULL_TYPE = 85;
    /** « #1% capture d'âme de puissance #3 » : les chances en minimum, et la puissance en plus dans le maximum. */
    public static final int CAPTURE_EFFECT = 705;
    /** « Invoque : #3 » : l'espèce en minimum, et le niveau du monstre en plus dans le maximum. */
    public static final int SOUL_EFFECT = 623;

    private static final int FULL_STONE = 7010;
    private static final int KRALAMOURE = 423;
    /** L'âme du Kralamoure n'est pas une pierre : seul Otomaï en a l'usage. */
    private static final int KRALAMOURE_SOUL = 9720;
    private static final Set<Integer> ARENA_MAPS = Set.of(10131, 10132, 10133, 10134, 10135, 10136, 10137, 10138);

    /** Une âme retenue : son espèce et son niveau. */
    public record Soul(int monsterId, int level) {
    }

    /** Ce que peut retenir cet objet ; vide si ce n'est pas une pierre vide. */
    public static Optional<SoulStone> of(ItemTemplate template) {
        if (template.typeId() != EMPTY_TYPE) {
            return Optional.empty();
        }
        return template.effects().stream().filter(effect -> effect.effectId() == CAPTURE_EFFECT).findFirst()
                .map(effect -> new SoulStone(chanceOf(effect), powerOf(effect)));
    }

    /** Vrai si elle peut retenir toutes ces âmes. */
    public boolean holds(List<Soul> souls) {
        return !souls.isEmpty() && souls.stream().allMatch(soul -> soul.level() <= power);
    }

    public static int chanceOf(ItemEffect capture) {
        return capture.min();
    }

    public static int powerOf(ItemEffect capture) {
        return capture.max() - capture.min();
    }

    /** L'objet que l'on gagne en capturant ces âmes. */
    public static int filledWith(List<Soul> souls) {
        return souls.stream().anyMatch(soul -> soul.monsterId() == KRALAMOURE) ? KRALAMOURE_SOUL : FULL_STONE;
    }

    /** Les effets d'une pierre qui retient ces âmes. */
    public static List<ItemEffect> effectsOf(List<Soul> souls) {
        return souls.stream()
                .map(soul -> new ItemEffect(SOUL_EFFECT, soul.monsterId(), soul.monsterId() + soul.level()))
                .toList();
    }

    /** Les âmes que décrivent ces effets. */
    public static List<Soul> soulsIn(List<ItemEffect> effects) {
        return effects.stream().filter(effect -> effect.effectId() == SOUL_EFFECT)
                .map(effect -> new Soul(effect.min(), effect.max() - effect.min()))
                .toList();
    }

    /** Vrai là où une pierre pleine relâche ses monstres, et où aucune âme ne se capture. */
    public static boolean isArena(int mapId) {
        return ARENA_MAPS.contains(mapId);
    }

    /** Nombre d'âmes de chaque espèce dans les pierres du sac. */
    static Map<Integer, Integer> soulsCarried(List<Item> items) {
        Map<Integer, Integer> souls = new HashMap<>();
        fullStones(items).forEach(stone -> soulsIn(stone.effects())
                .forEach(soul -> souls.merge(soul.monsterId(), stone.quantity(), Integer::sum)));
        return souls;
    }

    /**
     * Les pierres à donner pour fournir ces âmes, en commençant par celles qui en apportent le plus.
     *
     * @param wanted nombre d'âmes demandées de chaque espèce
     * @return nombre d'exemplaires à donner de chaque pierre ; il peut manquer des âmes
     */
    static Map<ItemId, Integer> toHandOver(List<Item> items, Map<Integer, Integer> wanted) {
        Map<Integer, Integer> missing = new HashMap<>(wanted);
        Map<ItemId, Integer> given = new HashMap<>();
        List<Item> stones = new ArrayList<>(fullStones(items));
        while (true) {
            Optional<Item> best = stones.stream()
                    .filter(stone -> given.getOrDefault(stone.id(), 0) < stone.quantity() && useful(stone, missing) > 0)
                    .max(Comparator.comparingInt(stone -> useful(stone, missing)));
            if (best.isEmpty()) {
                return given;
            }
            given.merge(best.get().id(), 1, Integer::sum);
            soulsIn(best.get().effects()).forEach(soul -> missing.computeIfPresent(soul.monsterId(),
                    (monster, count) -> count > 1 ? count - 1 : null));
        }
    }

    private static int useful(Item stone, Map<Integer, Integer> missing) {
        Map<Integer, Integer> held = soulsIn(stone.effects()).stream()
                .collect(Collectors.toMap(Soul::monsterId, soul -> 1, Integer::sum));
        return held.entrySet().stream()
                .mapToInt(entry -> Math.min(entry.getValue(), missing.getOrDefault(entry.getKey(), 0))).sum();
    }

    private static List<Item> fullStones(List<Item> items) {
        return items.stream().filter(item -> item.template().typeId() == FULL_TYPE).toList();
    }
}
