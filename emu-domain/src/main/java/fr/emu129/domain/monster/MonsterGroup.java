package fr.emu129.domain.monster;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.world.Orientation;

/**
 * Groupe de monstres posé sur une carte.
 *
 * @param actorId   identifiant négatif, propre à la carte
 * @param temporary posé par un maître du jeu : il ne vit que jusqu'au prochain rechargement de la carte (ou
 *                  redémarrage) et ne doit jamais réapparaître une fois vaincu
 */
public record MonsterGroup(int actorId, int cellId, Orientation orientation, List<Member> members,
                           boolean temporary) {

    public MonsterGroup {
        Objects.requireNonNull(orientation, "orientation");
        members = List.copyOf(members);
        if (members.isEmpty()) {
            throw new IllegalArgumentException("A group has at least one monster");
        }
        if (actorId >= 0) {
            throw new IllegalArgumentException("Non-player actors have negative ids");
        }
    }

    /** Groupe ordinaire, issu des règles de la carte. */
    public MonsterGroup(int actorId, int cellId, Orientation orientation, List<Member> members) {
        this(actorId, cellId, orientation, members, false);
    }

    /** Le même groupe, ailleurs sur la carte. */
    public MonsterGroup movedTo(int newCellId, Orientation newOrientation) {
        return new MonsterGroup(actorId, newCellId, newOrientation, members, temporary);
    }

    public record Member(MonsterTemplate monster, int level) {

        public Member {
            Objects.requireNonNull(monster, "monster");
        }
    }
}
