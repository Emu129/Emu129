package fr.emu129.protocol.outgoing;

import java.util.Objects;

/**
 * Un monstre dans GM pendant un combat :
 * cellule;orientation;0;id;monstre;-2;apparence^taille;grade;c1;c2;c3;accessoires;vie;PA;PM;équipe.
 *
 * @param colors trois couleurs hexadécimales séparées par des virgules, -1 pour celle du dessin
 */
public record MonsterFighterView(int cellId, int orientation, long id, int monsterId, int gfxId, int scale,
                                 int grade, String colors, FighterStats stats) implements ActorView {

    private static final int MONSTER_TYPE = -2;
    private static final String NO_ACCESSORIES = "0,0,0,0";

    public MonsterFighterView {
        Objects.requireNonNull(colors, "colors");
        Objects.requireNonNull(stats, "stats");
    }

    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(";0;").append(id)
                .append(';').append(monsterId)
                .append(';').append(MONSTER_TYPE)
                .append(';').append(gfxId).append('^').append(scale)
                .append(';').append(grade)
                .append(';').append(colors.replace(',', ';'))
                .append(';').append(NO_ACCESSORIES)
                .append(';').append(stats.life())
                .append(';').append(stats.actionPoints())
                .append(';').append(stats.movementPoints())
                .append(';').append(stats.team());
    }
}
