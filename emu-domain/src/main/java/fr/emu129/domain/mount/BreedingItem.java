package fr.emu129.domain.mount;

import java.util.Objects;

/**
 * Un objet d'élevage à poser dans un enclos.
 *
 * @param durability nombre d'usages qu'il supporte neuf
 * @param gain       points qu'un usage donne à une dragodinde reposée
 */
public record BreedingItem(int templateId, BreedingItemKind kind, int durability, int gain) {

    /** Effet d'objet qui porte sa résistance (« Résistance : … » dans le client). */
    public static final int DURABILITY_EFFECT = 812;
    /** Effet d'objet qui porte son gain, pour ceux du Retro 1.50 (« Efficacité : … »). */
    public static final int EFFICIENCY_EFFECT = 448;

    /** Un objet de la 1.29 : plus il est solide, plus chaque usage apporte. */
    public BreedingItem(int templateId, BreedingItemKind kind, int durability) {
        this(templateId, kind, durability, kind.gainOf(durability));
    }

    public BreedingItem {
        Objects.requireNonNull(kind, "kind");
        if (templateId <= 0 || durability <= 0 || gain <= 0) {
            throw new IllegalArgumentException("Invalid breeding item " + templateId + ", durability " + durability);
        }
    }
}
