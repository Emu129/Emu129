package fr.emu129.protocol.outgoing;

import java.util.Objects;

/**
 * Un PNJ dans GM : cellule;orientation;0;id;modèle;-4;apparence^taille;genre;c1;c2;c3;accessoires;
 * animation;illustration. Couleurs en RGB, -1 pour celle du dessin ; taille « XxY » si elle n'est pas carrée.
 */
public record NpcView(int cellId, int orientation, int id, int templateId, int gfxId, int scaleX, int scaleY,
                      int gender, int primaryColor, int secondaryColor, int tertiaryColor, String accessories,
                      int extraClip, int customArtwork) implements ActorView {

    private static final int NPC_TYPE = -4;
    private static final int NO_EXTRA_CLIP = -1;

    public NpcView {
        Objects.requireNonNull(accessories, "accessories");
    }

    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(";0;").append(id)
                .append(';').append(templateId)
                .append(';').append(NPC_TYPE)
                .append(';').append(gfxId).append('^')
                .append(scaleX == scaleY ? String.valueOf(scaleX) : scaleX + "x" + scaleY)
                .append(';').append(gender)
                .append(';').append(CharacterSummary.color(primaryColor))
                .append(';').append(CharacterSummary.color(secondaryColor))
                .append(';').append(CharacterSummary.color(tertiaryColor))
                .append(';').append(accessories)
                .append(';').append(extraClip == NO_EXTRA_CLIP ? "" : String.valueOf(extraClip))
                .append(';').append(customArtwork);
    }
}
