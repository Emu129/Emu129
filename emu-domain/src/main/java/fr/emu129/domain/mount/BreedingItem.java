package fr.emu129.domain.mount;

import java.util.Objects;

/**
 * Un objet d'élevage à poser dans un enclos.
 *
 * @param durability nombre d'usages qu'il supporte neuf ; plus il est solide, plus chaque usage apporte
 */
public record BreedingItem(int templateId, BreedingItemKind kind, int durability) {

    /** Effet d'objet qui porte sa résistance (« Résistance : … » dans le client). */
    public static final int DURABILITY_EFFECT = 812;

    public BreedingItem {
        Objects.requireNonNull(kind, "kind");
        if (templateId <= 0 || durability <= 0) {
            throw new IllegalArgumentException("Invalid breeding item " + templateId + ", durability " + durability);
        }
    }

    /** Points qu'un usage donne à une dragodinde reposée. */
    public int gain() {
        return kind.gainOf(durability);
    }
}
