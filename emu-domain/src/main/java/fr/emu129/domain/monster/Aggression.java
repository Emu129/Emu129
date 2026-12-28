package fr.emu129.domain.monster;

import java.util.Objects;

import fr.emu129.domain.alignment.Alignment;

/**
 * Un monstre qui attaque de lui-même les joueurs qui passent près de lui.
 *
 * @param distance nombre de cases auquel il attaque (somme des écarts, comme la portée des sorts)
 * @param camp     son camp ; neutre, il attaque tout le monde
 */
public record Aggression(int distance, Alignment camp) {

    public Aggression {
        Objects.requireNonNull(camp, "camp");
        if (distance < 1) {
            throw new IllegalArgumentException("An aggression reaches at least the next cell: " + distance);
        }
    }

    /** Un monstre d'un camp laisse passer les siens et les neutres. */
    public boolean targets(Alignment player) {
        return camp == Alignment.NEUTRAL || player != Alignment.NEUTRAL && player != camp;
    }
}
