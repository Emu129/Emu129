package fr.emu129.domain.item;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Grandes familles d'objets du client 1.29.1 (chaque type d'objet appartient à l'une d'elles).
 * Elles décident où un objet peut être porté ; les autres ne s'équipent pas.
 */
public enum ItemSuperType {
    AMULET(1, EnumSet.of(EquipmentSlot.AMULET)),
    WEAPON(2, EnumSet.of(EquipmentSlot.WEAPON)),
    RING(3, EnumSet.of(EquipmentSlot.LEFT_RING, EquipmentSlot.RIGHT_RING)),
    BELT(4, EnumSet.of(EquipmentSlot.BELT)),
    BOOTS(5, EnumSet.of(EquipmentSlot.BOOTS)),
    CONSUMABLE(6, EnumSet.noneOf(EquipmentSlot.class)),
    SHIELD(7, EnumSet.of(EquipmentSlot.SHIELD)),
    CAPTURE(8, EnumSet.of(EquipmentSlot.WEAPON)),
    RESOURCE(9, EnumSet.noneOf(EquipmentSlot.class)),
    HAT(10, EnumSet.of(EquipmentSlot.HAT)),
    CAPE(11, EnumSet.of(EquipmentSlot.CAPE)),
    PET(12, EnumSet.of(EquipmentSlot.PET)),
    DOFUS(13, EnumSet.of(EquipmentSlot.DOFUS_1, EquipmentSlot.DOFUS_2, EquipmentSlot.DOFUS_3,
            EquipmentSlot.DOFUS_4, EquipmentSlot.DOFUS_5, EquipmentSlot.DOFUS_6)),
    QUEST(14, EnumSet.noneOf(EquipmentSlot.class)),
    MUTATION(15, EnumSet.noneOf(EquipmentSlot.class)),
    FOOD(16, EnumSet.noneOf(EquipmentSlot.class)),
    BLESSING(17, EnumSet.noneOf(EquipmentSlot.class)),
    CURSE(18, EnumSet.noneOf(EquipmentSlot.class)),
    ROLEPLAY_BUFF(19, EnumSet.noneOf(EquipmentSlot.class)),
    FOLLOWER(20, EnumSet.noneOf(EquipmentSlot.class)),
    MOUNT(21, EnumSet.noneOf(EquipmentSlot.class)),
    LIVING_ITEM(22, EnumSet.noneOf(EquipmentSlot.class)),
    SOURCE_GIFT(28, EnumSet.noneOf(EquipmentSlot.class)),
    /** Toute famille que le serveur ne sait pas encore traiter. */
    OTHER(0, EnumSet.noneOf(EquipmentSlot.class));

    private final int id;
    private final Set<EquipmentSlot> slots;

    ItemSuperType(int id, Set<EquipmentSlot> slots) {
        this.id = id;
        this.slots = slots;
    }

    public int id() {
        return id;
    }

    /** Emplacements où se portent les objets de cette famille. */
    public Set<EquipmentSlot> slots() {
        return Set.copyOf(slots);
    }

    public boolean fits(EquipmentSlot slot) {
        return slots.contains(slot);
    }

    /** Équipement : ce qui se porte, et qu'on peut donc marquer comme favori. */
    public boolean isEquipment() {
        return !slots.isEmpty();
    }

    public static Optional<ItemSuperType> fromId(int id) {
        return Arrays.stream(values()).filter(type -> type.id == id).findFirst();
    }
}
