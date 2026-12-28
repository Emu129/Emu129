package fr.emu129.domain.item;

import java.util.Arrays;
import java.util.Optional;

/** Emplacements d'équipement, avec le numéro de position que le client 1.29.1 leur donne. */
public enum EquipmentSlot {
    AMULET(0),
    WEAPON(1),
    LEFT_RING(2),
    BELT(3),
    RIGHT_RING(4),
    BOOTS(5),
    HAT(6),
    CAPE(7),
    PET(8),
    DOFUS_1(9),
    DOFUS_2(10),
    DOFUS_3(11),
    DOFUS_4(12),
    DOFUS_5(13),
    DOFUS_6(14),
    SHIELD(15),
    /** Transformation que donne un monstre maudit : elle ne se met ni ne s'enlève à la main. */
    TRANSFORMATION(20),
    /** Don de la Source en cours : comme une friandise, il ne se met ni ne s'enlève à la main. */
    SOURCE_GIFT(22),
    /** Friandise en cours : montrée à part par le client, elle ne se met ni ne s'enlève à la main. */
    BOOST(25);

    private final int position;

    EquipmentSlot(int position) {
        this.position = position;
    }

    public int position() {
        return position;
    }

    public static Optional<EquipmentSlot> fromPosition(int position) {
        return Arrays.stream(values()).filter(slot -> slot.position == position).findFirst();
    }
}
