package fr.emu129.domain.item;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

/**
 * Les armes éthérées : leur résistance (« Résistance : reste / maximum ») baisse d'un point à chaque combat où elles
 * sont portées ; à zéro, elles se dématérialisent. Un forgeron ou un sculpteur leur en rend avec une potion.
 */
public final class EtherealWeapon {

    /** Effet qui porte la résistance : ce qu'il en reste, puis le maximum. */
    public static final int RESISTANCE_EFFECT = 812;

    private static final int BOW = 2;
    private static final int WAND = 3;
    private static final int STAFF = 4;
    private static final int DAGGER = 5;
    private static final int SWORD = 6;
    private static final int HAMMER = 7;
    private static final int SHOVEL = 8;
    private static final int AXE = 19;
    /** Type d'arme que répare chaque compétence. */
    private static final Map<Integer, Integer> REPAIR_SKILLS = Map.of(142, DAGGER, 143, AXE, 144, HAMMER, 145, SWORD,
            146, SHOVEL, 147, STAFF, 148, WAND, 149, BOW);

    private EtherealWeapon() {
    }

    /** Une potion de réparation : ce qu'elle rend, et si c'est à une lame ou à une arme sculptée. */
    private enum Potion {
        LIQUID_METAL(2529, true, 1, 3),
        HEAVY_LIQUID_METAL(2538, true, 4, 6),
        PRECIOUS_LIQUID_METAL(2541, true, 7, 12),
        WOOD_SHAVINGS(2539, false, 1, 3),
        SOLID_WOOD_SHAVINGS(2540, false, 4, 6),
        RARE_WOOD_SHAVINGS(2543, false, 7, 12);

        private final int templateId;
        private final boolean forBlades;
        private final int min;
        private final int max;

        Potion(int templateId, boolean forBlades, int min, int max) {
            this.templateId = templateId;
            this.forBlades = forBlades;
            this.min = min;
            this.max = max;
        }
    }

    /** Les potions de réparation, par modèle. */
    public static boolean isRepairPotion(int templateId) {
        return potion(templateId).isPresent();
    }

    /** Le type d'arme que répare cette compétence d'atelier ; vide si elle fait autre chose. */
    public static OptionalInt typeRepairedBy(int skillId) {
        Integer type = REPAIR_SKILLS.get(skillId);
        return type == null ? OptionalInt.empty() : OptionalInt.of(type);
    }

    /** L'arme portée s'use d'un combat ; elle disparaît au dernier. Vide si elle ne s'use pas. */
    public static Optional<InventoryChange> wearOut(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.WEAPON).flatMap(weapon -> resistance(weapon).map(resistance ->
                resistance.min() <= 1 ? new InventoryChange.Deleted(weapon.id())
                        : new InventoryChange.EffectsChanged(weapon.id(),
                        withResistance(weapon, resistance.min() - 1, resistance.max()))));
    }

    /** Cette potion peut-elle réparer cette arme ? Non si elle n'est pas de la bonne matière, ou si elle est comme neuve. */
    public static boolean canRepair(Item weapon, int potionTemplateId) {
        boolean blade = weapon.template().typeId() > STAFF;
        return potion(potionTemplateId).filter(potion -> potion.forBlades == blade).isPresent()
                && resistance(weapon).filter(resistance -> resistance.min() < resistance.max()).isPresent();
    }

    /** Les effets de l'arme une fois réparée, sans dépasser son maximum. */
    public static List<ItemEffect> repaired(Item weapon, int potionTemplateId, RandomGenerator random) {
        Potion potion = potion(potionTemplateId).orElseThrow();
        ItemEffect resistance = resistance(weapon).orElseThrow();
        int gained = random.nextInt(potion.min, potion.max + 1);
        return withResistance(weapon, Math.min(resistance.max(), resistance.min() + gained), resistance.max());
    }

    private static Optional<Potion> potion(int templateId) {
        return List.of(Potion.values()).stream().filter(potion -> potion.templateId == templateId).findFirst();
    }

    private static Optional<ItemEffect> resistance(Item weapon) {
        return weapon.effects().stream().filter(effect -> effect.effectId() == RESISTANCE_EFFECT).findFirst();
    }

    private static List<ItemEffect> withResistance(Item weapon, int left, int max) {
        return weapon.effects().stream().map(effect -> effect.effectId() == RESISTANCE_EFFECT
                ? new ItemEffect(RESISTANCE_EFFECT, left, max) : effect).toList();
    }
}
