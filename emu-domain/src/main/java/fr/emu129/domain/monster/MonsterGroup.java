package fr.emu129.domain.monster;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.world.Orientation;

/**
 * Groupe de monstres posé sur une carte.
 *
 * @param actorId identifiant négatif, propre à la carte
 */
public record MonsterGroup(int actorId, int cellId, Orientation orientation, List<Member> members) {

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

    public record Member(MonsterTemplate monster, int level) {

        public Member {
            Objects.requireNonNull(monster, "monster");
        }
    }
}
