package fr.emu129.protocol.outgoing;

import java.util.Objects;

/**
 * Un percepteur dans GM pendant un combat :
 * cellule;orientation;0;id;nom;-6;apparence^taille;niveau;vie;PA;PM;cinq résistances;esquives;équipe.
 */
public record TaxCollectorFighterView(int cellId, int orientation, long id, String name, int gfxId, int scale,
                                      int level, FighterStats stats) implements ActorView {

    public TaxCollectorFighterView {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(stats, "stats");
    }

    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(";0;").append(id)
                .append(';').append(name)
                .append(';').append(TaxCollectorView.TAX_COLLECTOR_TYPE)
                .append(';').append(gfxId).append('^').append(scale)
                .append(';').append(level)
                .append(';').append(stats.life())
                .append(';').append(stats.actionPoints())
                .append(';').append(stats.movementPoints())
                .append(';').append(stats.neutral())
                .append(';').append(stats.earth())
                .append(';').append(stats.fire())
                .append(';').append(stats.water())
                .append(';').append(stats.air())
                .append(';').append(stats.dodgeActionPoints())
                .append(';').append(stats.dodgeMovementPoints())
                .append(';').append(stats.team());
    }
}
