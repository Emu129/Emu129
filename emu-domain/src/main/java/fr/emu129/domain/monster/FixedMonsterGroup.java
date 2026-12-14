package fr.emu129.domain.monster;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.MapPosition;

/** Groupe toujours présent au même endroit (gardiens de donjon, boss…). */
public record FixedMonsterGroup(MapPosition position, List<Member> members) {

    public FixedMonsterGroup {
        Objects.requireNonNull(position, "position");
        members = List.copyOf(members);
    }

    /** Un monstre du groupe ; son niveau est tiré parmi ses grades compris entre les deux bornes. */
    public record Member(int monsterId, int minLevel, int maxLevel) {
    }
}
