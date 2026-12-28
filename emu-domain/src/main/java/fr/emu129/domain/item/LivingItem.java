package fr.emu129.domain.item;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Un objet vivant (Obvijevan) et son état, tels que le client 1.29.1 les lit dans les effets d'un objet :
 * seul dans le sac, ou associé à un objet porté dont il prend l'apparence.
 *
 * <ul>
 *   <li>970 : modèle de l'Obvijevan, sur l'objet associé (le client en tire le dessin) ;</li>
 *   <li>971 : humeur (0 maigre, 1 satisfait, 2 obèse) ;</li>
 *   <li>972 : apparence choisie, de 1 au niveau atteint ;</li>
 *   <li>973 : type d'objet qu'il affectionne et dont il se nourrit (16 chapeau, 17 cape, 1 amulette, 9 anneau) ;</li>
 *   <li>974 : expérience ;</li>
 *   <li>808 : date du dernier repas (« A mangé le »), en minutes depuis 1970.</li>
 * </ul>
 *
 * @param templateId modèle de l'Obvijevan (9233 cape, 9234 chapeau, 9255 amulette, 9256 anneau)
 * @param itemType   type d'objet auquel il s'associe et qu'il mange
 * @param skin       apparence choisie (1 à 20)
 * @param lastMeal   dernier repas ; vide s'il n'a jamais mangé
 */
public record LivingItem(int templateId, int itemType, int skin, int experience, Mood mood,
                         Optional<Instant> lastMeal) {

    /** Type d'objet « Objet vivant » du client. */
    public static final int LIVING_ITEM_TYPE = 113;

    public static final int TEMPLATE_EFFECT = 970;
    public static final int MOOD_EFFECT = 971;
    public static final int SKIN_EFFECT = 972;
    public static final int ITEM_TYPE_EFFECT = 973;
    public static final int EXPERIENCE_EFFECT = 974;
    public static final int LAST_MEAL_EFFECT = 808;
    /** « Échangeable dès le » : le client refuse d'en faire la nourriture d'un objet vivant. */
    public static final int NOT_EXCHANGEABLE_EFFECT = 983;

    private static final Set<Integer> LIVING_EFFECTS = Set.of(TEMPLATE_EFFECT, MOOD_EFFECT, SKIN_EFFECT,
            ITEM_TYPE_EFFECT, EXPERIENCE_EFFECT, LAST_MEAL_EFFECT);

    /** Expérience à atteindre pour chaque niveau (le niveau 1 commence à 0), comme Item.LEVEL_STEP du client. */
    private static final int[] LEVEL_STEPS = {0, 10, 21, 33, 46, 60, 75, 91, 108, 126, 145, 165, 186, 208, 231, 255,
            280, 306, 333, 361};

    public static final int MAX_LEVEL = LEVEL_STEPS.length;
    /** Au-delà, l'Obvijevan est au niveau 20 : l'expérience ne monte plus. */
    public static final int MAX_EXPERIENCE = LEVEL_STEPS[LEVEL_STEPS.length - 1];

    /** « Vous pouvez lui donner un nouveau repas toutes les douze heures. » Plus tôt, il devient obèse. */
    public static final Duration MEAL_INTERVAL = Duration.ofHours(12);
    /** Sans repas pendant trois jours, il devient maigre (il ne meurt jamais de faim). */
    public static final Duration STARVATION_DELAY = Duration.ofDays(3);

    /**
     * Type d'objet de chaque Obvijevan. La base d'iCore donne dans l'effet 973 du chapeau et de la cape leur
     * famille (10 et 11, ceinture et botte pour le client) au lieu de leur type (16 et 17).
     */
    private static final Map<Integer, Integer> ITEM_TYPE_BY_TEMPLATE = Map.of(9233, 17, 9234, 16, 9255, 1, 9256, 9);

    /** La Dofusteuse Éclatante montre d'emblée ses six apparences : elle ne mange pas et ne grandit pas. */
    static final int RADIANT_DOFUSTEUSE = 13095;

    public LivingItem {
        Objects.requireNonNull(mood, "mood");
        Objects.requireNonNull(lastMeal, "lastMeal");
        if (templateId <= 0 || skin < 1 || experience < 0) {
            throw new IllegalArgumentException("Invalid living item " + templateId + ": skin " + skin
                    + ", experience " + experience);
        }
    }

    /** Humeur, dans l'effet 971. */
    public enum Mood {
        LEAN(0),
        SATISFIED(1),
        FAT(2);

        private final int value;

        Mood(int value) {
            this.value = value;
        }

        public int value() {
            return value;
        }

        static Mood fromValue(int value) {
            for (Mood mood : values()) {
                if (mood.value == value) {
                    return mood;
                }
            }
            return SATISFIED;
        }
    }

    /** Le modèle est-il celui d'un Obvijevan (à associer, pas à porter) ? */
    public static boolean isLivingTemplate(ItemTemplate template) {
        return template.typeId() == LIVING_ITEM_TYPE;
    }

    /** L'objet est-il un Obvijevan seul, dans le sac ? */
    public static boolean isLivingItem(Item item) {
        return isLivingTemplate(item.template());
    }

    /** L'objet porte-t-il un Obvijevan associé ? */
    public static boolean isAssociated(Item item) {
        return !isLivingItem(item) && valueOf(item.effects(), TEMPLATE_EFFECT).isPresent()
                && valueOf(item.effects(), ITEM_TYPE_EFFECT).isPresent();
    }

    /** L'objet est-il vivant : un Obvijevan seul, ou un objet qui en porte un. */
    public static boolean isAlive(Item item) {
        return valueOf(item.effects(), SKIN_EFFECT).isPresent() || isLivingItem(item);
    }

    /** Type d'objet que l'Obvijevan de ce modèle affectionne (effet 973 corrigé pour le chapeau et la cape). */
    public static OptionalInt itemTypeOf(ItemTemplate template, List<ItemEffect> effects) {
        Integer known = ITEM_TYPE_BY_TEMPLATE.get(template.id());
        if (known != null) {
            return OptionalInt.of(known);
        }
        return valueOf(effects, ITEM_TYPE_EFFECT).map(OptionalInt::of).orElseGet(OptionalInt::empty);
    }

    /** Effets d'un modèle d'Obvijevan, l'effet 973 donnant le type d'objet attendu par le client. */
    static List<ItemEffect> fixTemplateEffects(int templateId, List<ItemEffect> effects) {
        Integer itemType = ITEM_TYPE_BY_TEMPLATE.get(templateId);
        if (itemType == null) {
            return effects;
        }
        return effects.stream()
                .map(effect -> effect.effectId() == ITEM_TYPE_EFFECT ? ItemEffect.fixed(ITEM_TYPE_EFFECT, itemType)
                        : effect)
                .toList();
    }

    /** L'Obvijevan d'un objet : seul dans le sac, ou associé à un objet. */
    public static Optional<LivingItem> of(Item item) {
        List<ItemEffect> effects = item.effects();
        int templateId;
        if (isLivingItem(item)) {
            templateId = item.template().id();
        } else {
            Optional<Integer> associated = valueOf(effects, TEMPLATE_EFFECT);
            // Un objet d'apparat associé n'a que l'apparence (970), sans le type d'objet (973) d'un Obvijevan.
            if (associated.isEmpty() || valueOf(effects, ITEM_TYPE_EFFECT).isEmpty()) {
                return Optional.empty();
            }
            templateId = associated.get();
        }
        Integer knownType = ITEM_TYPE_BY_TEMPLATE.get(templateId);
        int itemType = knownType != null ? knownType
                : valueOf(effects, ITEM_TYPE_EFFECT).orElse(item.template().typeId());
        return Optional.of(new LivingItem(templateId, itemType,
                Math.max(1, valueOf(effects, SKIN_EFFECT).orElse(1)),
                Math.max(0, valueOf(effects, EXPERIENCE_EFFECT).orElse(0)),
                Mood.fromValue(valueOf(effects, MOOD_EFFECT).orElse(Mood.SATISFIED.value())),
                valueOf(effects, LAST_MEAL_EFFECT).map(minutes -> Instant.ofEpochSecond(minutes * 60L))));
    }

    /** Les effets d'un objet sans ceux de son Obvijevan. */
    public static List<ItemEffect> withoutLivingEffects(List<ItemEffect> effects) {
        return effects.stream().filter(effect -> !LIVING_EFFECTS.contains(effect.effectId())).toList();
    }

    private static Optional<Integer> valueOf(List<ItemEffect> effects, int effectId) {
        return effects.stream().filter(effect -> effect.effectId() == effectId).map(ItemEffect::min).findFirst();
    }

    /** Niveau atteint (1 à 20) : c'est aussi le nombre d'apparences disponibles. */
    public int level() {
        int level = 1;
        while (level < LEVEL_STEPS.length && experience >= LEVEL_STEPS[level]) {
            level++;
        }
        return level;
    }

    /**
     * Humeur à cet instant : obèse, il redevient satisfait une fois l'intervalle entre deux repas écoulé ; sans
     * repas depuis trois jours, il est maigre.
     */
    public Mood moodAt(Instant now) {
        if (lastMeal.isEmpty()) {
            return mood;
        }
        Duration fasting = Duration.between(lastMeal.get(), now);
        if (fasting.compareTo(STARVATION_DELAY) >= 0) {
            return Mood.LEAN;
        }
        if (mood == Mood.FAT && fasting.compareTo(MEAL_INTERVAL) >= 0) {
            return Mood.SATISFIED;
        }
        return mood;
    }

    /** Le même, avec son humeur à cet instant. */
    public LivingItem at(Instant now) {
        return new LivingItem(templateId, itemType, skin, experience, moodAt(now), lastMeal);
    }

    /** Peut-il manger maintenant ? Obèse et nourri il y a moins de douze heures, il refuse ; la Dofusteuse, toujours. */
    public boolean acceptsMealAt(Instant now) {
        return templateId != RADIANT_DOFUSTEUSE && !(moodAt(now) == Mood.FAT && ateRecently(now));
    }

    private boolean ateRecently(Instant now) {
        return lastMeal.isPresent() && Duration.between(lastMeal.get(), now).compareTo(MEAL_INTERVAL) < 0;
    }

    /**
     * Après avoir mangé un objet de ce niveau : il gagne la moitié du niveau de l'objet en expérience (au moins 1),
     * et devient obèse s'il avait déjà mangé dans les douze dernières heures, satisfait sinon.
     */
    public LivingItem fedAt(Instant now, int foodLevel) {
        Mood after = ateRecently(now) ? Mood.FAT : Mood.SATISFIED;
        int gained = Math.max(1, foodLevel / 2);
        return new LivingItem(templateId, itemType, skin, Math.min(MAX_EXPERIENCE, experience + gained), after,
                Optional.of(truncatedToMinute(now)));
    }

    /** Le même, avec une autre apparence, déjà débloquée par son niveau. */
    public Optional<LivingItem> withSkin(int chosen) {
        if (chosen < 1 || chosen > level()) {
            return Optional.empty();
        }
        return Optional.of(new LivingItem(templateId, itemType, chosen, experience, mood, lastMeal));
    }

    /** Effets de l'Obvijevan seul, dans le sac. */
    public List<ItemEffect> effects() {
        List<ItemEffect> effects = new ArrayList<>(List.of(
                ItemEffect.fixed(MOOD_EFFECT, mood.value()),
                ItemEffect.fixed(SKIN_EFFECT, skin),
                ItemEffect.fixed(ITEM_TYPE_EFFECT, itemType),
                ItemEffect.fixed(EXPERIENCE_EFFECT, Math.max(experience, 0))));
        lastMeal.ifPresent(meal -> effects.add(ItemEffect.fixed(LAST_MEAL_EFFECT,
                Math.toIntExact(meal.getEpochSecond() / 60))));
        return effects;
    }

    /** Effets de l'objet auquel il est associé : les siens, puis l'Obvijevan. */
    public List<ItemEffect> associatedTo(List<ItemEffect> hostEffects) {
        List<ItemEffect> effects = new ArrayList<>(withoutLivingEffects(hostEffects));
        effects.add(ItemEffect.fixed(TEMPLATE_EFFECT, templateId));
        effects.addAll(effects());
        return effects;
    }

    private static Instant truncatedToMinute(Instant instant) {
        return Instant.ofEpochSecond(instant.getEpochSecond() / 60 * 60);
    }
}
