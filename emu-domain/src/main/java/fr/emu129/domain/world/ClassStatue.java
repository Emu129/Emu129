package fr.emu129.domain.world;

import java.util.Objects;

/**
 * Les deux statues d'une classe, chacune par la cellule où l'on arrive à son pied.
 *
 * @param incarnam là où commencent les personnages de cette classe
 * @param astrub   à Astrub, sauf pour le Pandawa, dont la statue est à Pandala
 */
public record ClassStatue(MapPosition incarnam, MapPosition astrub) {

    public ClassStatue {
        Objects.requireNonNull(incarnam, "incarnam");
        Objects.requireNonNull(astrub, "astrub");
    }
}
