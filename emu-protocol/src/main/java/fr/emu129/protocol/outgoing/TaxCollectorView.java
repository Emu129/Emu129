package fr.emu129.protocol.outgoing;

import java.util.Objects;
import java.util.Optional;

/**
 * Un percepteur posé sur une carte, dans GM.
 *
 * @param name prénom et nom : deux numéros en base 36 séparés par une virgule
 */
public record TaxCollectorView(int cellId, int orientation, long id, String name, int gfxId, int scale, int level,
                               GuildBadge guild) implements ActorView {

    static final int TAX_COLLECTOR_TYPE = -6;

    public TaxCollectorView {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(guild, "guild");
    }

    /** cellule;orientation;0;id;nom;-6;apparence^taille;niveau;guilde;blason. */
    @Override
    public void appendTo(StringBuilder entry) {
        entry.append(cellId).append(';').append(orientation).append(";0;").append(id)
                .append(';').append(name)
                .append(';').append(TAX_COLLECTOR_TYPE)
                .append(';').append(gfxId).append('^').append(scale)
                .append(';').append(level)
                .append(';').append(GuildBadge.encode(Optional.of(guild)));
    }
}
