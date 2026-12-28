package fr.emu129.protocol.outgoing;

/**
 * Un prisme posé sur une carte, dans GM.
 *
 * @param monsterId monstre dont le client lui donne le nom
 */
public record PrismView(int cellId, long id, int monsterId, int gfxId, int scale, int level, int grade,
                        int alignment) implements ActorView {

    static final int PRISM_TYPE = -10;

    /** cellule;orientation;0;id;monstre;-10;apparence^taille;niveau;grade;camp. */
    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(";1;0;").append(id)
                .append(';').append(monsterId)
                .append(';').append(PRISM_TYPE)
                .append(';').append(gfxId).append('^').append(scale)
                .append(';').append(level)
                .append(';').append(grade)
                .append(';').append(alignment);
    }
}
