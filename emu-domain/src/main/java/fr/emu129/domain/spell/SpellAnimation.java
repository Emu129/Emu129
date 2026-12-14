package fr.emu129.domain.spell;

import java.util.Objects;

/**
 * Ce que le client joue quand le sort part : le dessin à lancer et ses paramètres.
 *
 * @param spriteId    dessin du sort dans le client, -1 pour aucun
 * @param spriteInfos paramètres du dessin, « vitesse,hauteur,taille » comme le client les attend
 */
public record SpellAnimation(int spriteId, String spriteInfos) {

    public static final SpellAnimation NONE = new SpellAnimation(-1, "0,0,0");

    public SpellAnimation {
        Objects.requireNonNull(spriteInfos, "spriteInfos");
    }
}
