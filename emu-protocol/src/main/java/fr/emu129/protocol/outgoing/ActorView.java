package fr.emu129.protocol.outgoing;

import java.util.Objects;

/**
 * Un personnage tel qu'il apparaît dans GM. Couleurs en RGB, -1 pour la couleur par défaut.
 *
 * @param alignment 0 neutre, 1 Bonta, 2 Brâkmar
 */
public record ActorView(int cellId, int orientation, long id, String name, int breedId, int skin, int scale,
                        int genderId, int alignment, int level, int primaryColor, int secondaryColor,
                        int tertiaryColor) {

    public ActorView {
        Objects.requireNonNull(name, "name");
    }

    /** Aura des personnages de haut niveau : 1 dès le niveau 100, 2 au niveau 200. */
    int aura() {
        if (level >= 200) {
            return 2;
        }
        return level >= 100 ? 1 : 0;
    }
}
