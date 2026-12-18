package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import fr.emu129.domain.character.Characteristic;

/**
 * Ce que fait un objet à usage unique, et l'attitude que prend celui qui l'utilise.
 *
 * @param actions ce que fait l'objet, dans l'ordre
 * @param emote   attitude jouée en l'utilisant : manger un pain, boire une bière
 */
public record ItemUse(List<UseAction> actions, OptionalInt emote) {

    /** Attitude « manger » des sprites du client (emote17), jouée pour les pains. */
    public static final int EAT_EMOTE = 17;
    /** Attitude « boire » des sprites du client (emote18), jouée pour les bières. */
    public static final int DRINK_EMOTE = 18;

    static final int BREAD_TYPE = 33;
    static final int BEER_TYPE = 37;
    /** Friandises : leurs bonus de caractéristiques ne durent que quelques combats (pas encore gérés). */
    static final int CANDY_TYPE = 42;
    /** Certificats de monture : leurs effets décrivent la monture, ils ne se consomment pas. */
    static final int MOUNT_CERTIFICATE_TYPE = 97;
    /** Fragments d'âme de Shushu : leurs effets s'ajoutent à l'arme, ils ne se consomment pas. */
    static final int SHUSHU_FRAGMENT_TYPE = 115;

    static final int RESTORE_LIFE = 110;
    static final int RESTORE_ENERGY = 139;
    static final int GAIN_KAMAS = 194;
    static final int RETURN_TO_SAVE_POINT = 600;
    static final int GAIN_EXPERIENCE = 605;
    static final int GAIN_CHARACTERISTIC_POINTS = 612;
    static final int GAIN_SPELL_POINTS = 613;

    /** Effets d'un parchemin de caractéristique (607 à 611) ou bonus d'un consommable (118 à 126) : définitifs. */
    static final Map<Integer, Characteristic> CHARACTERISTICS = Map.ofEntries(
            Map.entry(607, Characteristic.STRENGTH),
            Map.entry(608, Characteristic.CHANCE),
            Map.entry(609, Characteristic.AGILITY),
            Map.entry(610, Characteristic.VITALITY),
            Map.entry(611, Characteristic.INTELLIGENCE),
            Map.entry(118, Characteristic.STRENGTH),
            Map.entry(119, Characteristic.AGILITY),
            Map.entry(123, Characteristic.CHANCE),
            Map.entry(124, Characteristic.WISDOM),
            Map.entry(125, Characteristic.VITALITY),
            Map.entry(126, Characteristic.INTELLIGENCE));

    private static final Set<Integer> WITHOUT_LASTING_BONUS = Set.of(CANDY_TYPE, MOUNT_CERTIFICATE_TYPE,
            SHUSHU_FRAGMENT_TYPE);

    public ItemUse {
        actions = List.copyOf(actions);
        Objects.requireNonNull(emote, "emote");
    }

    /**
     * Ce que fait un exemplaire : ses effets que le serveur sait appliquer, puis les actions que ses effets ne
     * décrivent pas (destination d'une potion de cité, sort d'un parchemin…).
     *
     * @param effects effets de l'exemplaire (déjà tirés pour la vie, en fourchette pour le reste)
     * @param extra   actions enregistrées pour le modèle
     */
    public static ItemUse of(ItemTemplate template, List<ItemEffect> effects, List<UseAction> extra) {
        if (template.superType() != ItemSuperType.CONSUMABLE) {
            return new ItemUse(List.of(), OptionalInt.empty());
        }
        List<UseAction> actions = new ArrayList<>();
        boolean lastingBonus = !WITHOUT_LASTING_BONUS.contains(template.typeId());
        effects.forEach(effect -> actionOf(effect, lastingBonus).ifPresent(actions::add));
        actions.addAll(extra);
        return new ItemUse(actions, emoteOf(template.typeId()));
    }

    /** Rien à faire : l'objet ne s'utilise pas (ou pas encore). */
    public boolean isEmpty() {
        return actions.isEmpty();
    }

    private static Optional<UseAction> actionOf(ItemEffect effect, boolean lastingBonus) {
        int min = Math.max(0, effect.min());
        int max = Math.max(min, effect.max());
        return switch (effect.effectId()) {
            case RESTORE_LIFE -> Optional.of(new UseAction.RestoreLife(min, max));
            case RESTORE_ENERGY -> Optional.of(new UseAction.RestoreEnergy(min, max));
            case GAIN_EXPERIENCE -> Optional.of(new UseAction.GainExperience(min, max));
            case GAIN_CHARACTERISTIC_POINTS -> Optional.of(new UseAction.GainCharacteristicPoints(min, max));
            case GAIN_SPELL_POINTS -> Optional.of(new UseAction.GainSpellPoints(min, max));
            case GAIN_KAMAS -> Optional.of(new UseAction.GainKamas(min, max));
            case RETURN_TO_SAVE_POINT -> Optional.of(new UseAction.ReturnToSavePoint());
            default -> Optional.ofNullable(CHARACTERISTICS.get(effect.effectId()))
                    .filter(characteristic -> lastingBonus)
                    .map(characteristic -> new UseAction.GainCharacteristic(characteristic, min, max));
        };
    }

    private static OptionalInt emoteOf(int typeId) {
        return switch (typeId) {
            case BREAD_TYPE -> OptionalInt.of(EAT_EMOTE);
            case BEER_TYPE -> OptionalInt.of(DRINK_EMOTE);
            default -> OptionalInt.empty();
        };
    }
}
