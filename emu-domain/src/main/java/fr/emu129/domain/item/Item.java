package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Un objet possédé : un ou plusieurs exemplaires identiques, dans le sac ou porté.
 *
 * @param slot emplacement où il est porté ; vide s'il est dans le sac
 */
public record Item(ItemId id, ItemTemplate template, int quantity, Optional<EquipmentSlot> slot,
                   List<ItemEffect> effects) {

    public Item {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(slot, "slot");
        effects = List.copyOf(effects);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
        if (slot.isPresent() && quantity != 1) {
            throw new IllegalArgumentException("An equipped item is unique: " + quantity);
        }
    }

    /**
     * Effet du client 1.29.1 qui donne à un objet l'apparence d'un autre modèle (troisième paramètre) : celle
     * de l'objet d'apparat qu'on lui a appliqué.
     */
    public static final int APPEARANCE_EFFECT = LivingItem.TEMPLATE_EFFECT;
    /** Humeur d'un objet associé, comme un obvijevant (1 : satisfait). */
    public static final int MOOD_EFFECT = LivingItem.MOOD_EFFECT;
    /**
     * Apparence choisie d'un objet associé. Avec elle, le client le traite comme un obvijevant associé : il montre
     * sous l'inventaire le panneau qui propose de le dissocier.
     */
    public static final int SKIN_EFFECT = LivingItem.SKIN_EFFECT;
    /**
     * Marque d'un objet favori, comme dans Dofus Retro : le client la lit dans les effets de l'objet. Un favori ne peut
     * ni être détruit ni quitter l'inventaire.
     */
    public static final int FAVORITE_EFFECT = 2155;
    /** « Résistance d'apparat : reste / maximum » d'un objet d'apparat qui s'use au combat. */
    public static final int COSMETIC_RESISTANCE_EFFECT = 2149;
    private static final int HIT_REMOVES_ACTION_POINTS = 101;
    private static final int HIT_REMOVES_MOVEMENT_POINTS = 127;
    private static final Set<Integer> ASSOCIATION_EFFECTS = Set.of(APPEARANCE_EFFECT,
            MOOD_EFFECT, SKIN_EFFECT, COSMETIC_RESISTANCE_EFFECT, ItemEffect.ACCOUNT_BOUND);

    /** Modèle de l'objet d'apparat appliqué, dont l'objet prend l'apparence. */
    public OptionalInt appearance() {
        if (LivingItem.isAssociated(this)) {
            return OptionalInt.empty();
        }
        return effects.stream().filter(effect -> effect.effectId() == APPEARANCE_EFFECT)
                .mapToInt(ItemEffect::min).findFirst();
    }

    /**
     * Les effets de l'objet associé à l'objet d'apparat de ce modèle (apparence, humeur satisfaite, première
     * apparence), ou sans objet d'apparat.
     */
    public List<ItemEffect> effectsWithAppearance(OptionalInt templateId) {
        List<ItemEffect> result = new ArrayList<>(effects.stream()
                .filter(effect -> !ASSOCIATION_EFFECTS.contains(effect.effectId())).toList());
        templateId.ifPresent(id -> {
            result.add(ItemEffect.fixed(APPEARANCE_EFFECT, id));
            result.add(ItemEffect.fixed(MOOD_EFFECT, 1));
            result.add(ItemEffect.fixed(SKIN_EFFECT, 1));
        });
        return result;
    }

    /**
     * Les effets qui comptent tant que l'objet est porté. Quelques objets (la Cape de Bou, les Bottes de Poursuite)
     * écrivent leur malus de PA ou de PM avec l'effet d'une frappe : sur une arme c'est bien la cible qui les perd,
     * mais sur tout autre objet c'est le porteur.
     */
    public List<ItemEffect> wornEffects() {
        if (template.superType() == ItemSuperType.WEAPON) {
            return effects;
        }
        return effects.stream().map(effect -> switch (effect.effectId()) {
            case HIT_REMOVES_ACTION_POINTS ->
                    ItemEffect.fixed(StatEffect.REMOVE_ACTION_POINTS.effectId(), effect.min());
            case HIT_REMOVES_MOVEMENT_POINTS ->
                    ItemEffect.fixed(StatEffect.REMOVE_MOVEMENT_POINTS.effectId(), effect.min());
            default -> effect;
        }).toList();
    }

    public boolean isEquipped() {
        return slot.isPresent();
    }

    public boolean isFavorite() {
        return effects.stream().anyMatch(effect -> effect.effectId() == FAVORITE_EFFECT);
    }

    /** Malédiction (la fatigue devant un boss) : elle pèse sur son porteur depuis le sac, qui ne peut s'en défaire. */
    public boolean isCurse() {
        return template.superType() == ItemSuperType.CURSE;
    }

    /** Dans le sac, et libre d'en sortir : ni porté, ni favori, ni malédiction, ni chargé d'âmes, ni lié. */
    public boolean canLeaveBag() {
        return canJoinAccountBank() && !isAccountBound();
    }

    /** Comme {@link #canLeaveBag()}, ou lié au compte : la banque est au même compte. */
    public boolean canJoinAccountBank() {
        return !isEquipped() && !isFavorite() && !isCurse() && !hasEffect(ItemEffect.BOUND)
                && !SoulVessel.isVessel(this);
    }

    /** Lié au personnage ou à son compte : il peut l'utiliser ou le détruire, pas le donner. */
    public boolean isBound() {
        return hasEffect(ItemEffect.BOUND) || isAccountBound();
    }

    /** Lié au compte, ou objet qui a pris l'apparence d'un objet lié au compte. */
    public boolean isAccountBound() {
        return hasEffect(ItemEffect.ACCOUNT_BOUND);
    }

    private boolean hasEffect(int effectId) {
        return effects.stream().anyMatch(effect -> effect.effectId() == effectId);
    }

    /** Ce qui suit un objet d'apparat, sur lui-même ou sur l'objet auquel il est appliqué : son usure et son lien. */
    List<ItemEffect> cosmeticEffects() {
        return effects.stream().filter(effect -> effect.effectId() == COSMETIC_RESISTANCE_EFFECT
                || effect.effectId() == ItemEffect.ACCOUNT_BOUND).toList();
    }

    /** Les effets de l'objet une fois marqué favori, ou une fois la marque retirée. */
    public List<ItemEffect> effectsAsFavorite(boolean favorite) {
        List<ItemEffect> result = new ArrayList<>(effects.stream()
                .filter(effect -> effect.effectId() != FAVORITE_EFFECT).toList());
        if (favorite) {
            result.add(ItemEffect.fixed(FAVORITE_EFFECT, 1));
        }
        return result;
    }

    /** Friandise mangée, don de la Source ou transformation : ni mis ni enlevé à la main, il ne compte qu'un temps. */
    public boolean isBoost() {
        return isTransformation()
                || slot.filter(worn -> worn == EquipmentSlot.BOOST || worn == EquipmentSlot.SOURCE_GIFT).isPresent();
    }

    /** La malédiction d'un monstre, qui donne son allure à celui qui l'a vaincu. */
    public boolean isTransformation() {
        return slot.filter(worn -> worn == EquipmentSlot.TRANSFORMATION).isPresent();
    }

    /** L'usure d'un objet d'apparat, sur lui-même ou sur l'objet auquel il est appliqué ; vide s'il ne s'use pas. */
    public Optional<ItemEffect> cosmeticResistance() {
        return effects.stream().filter(effect -> effect.effectId() == COSMETIC_RESISTANCE_EFFECT).findFirst();
    }

    /** Même modèle, mêmes effets : des exemplaires rangés dans le sac s'empilent. */
    public boolean stacksWith(ItemTemplate otherTemplate, List<ItemEffect> otherEffects) {
        return !isEquipped() && template.id() == otherTemplate.id() && effects.equals(otherEffects);
    }

    public int totalWeight() {
        return template.weight() * quantity;
    }
}
