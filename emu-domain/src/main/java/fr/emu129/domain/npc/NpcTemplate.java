package fr.emu129.domain.npc;

import java.util.Objects;

/**
 * Apparence d'un personnage non joueur, telle que la décrit la base monde. Couleurs en RGB, -1 pour celle
 * d'origine du dessin.
 *
 * @param accessories   objets portés, identifiants hexadécimaux séparés par des virgules (« 0,1a6c,2e8,0,0 »)
 * @param extraClip     animation ajoutée au-dessus du personnage (point d'exclamation…), -1 sans
 * @param customArtwork illustration affichée dans le dialogue, 0 pour celle par défaut
 */
public record NpcTemplate(int id, int gfxId, int scaleX, int scaleY, int gender, int primaryColor,
                          int secondaryColor, int tertiaryColor, String accessories, int extraClip,
                          int customArtwork) {

    public static final int NO_EXTRA_CLIP = -1;
    public static final int DEFAULT_COLOR = -1;

    public NpcTemplate {
        Objects.requireNonNull(accessories, "accessories");
    }
}
