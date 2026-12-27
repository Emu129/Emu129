package fr.emu129.domain.monster;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.MapPosition;

/**
 * Groupe toujours présent sur la carte et qui apparaît au même endroit (gardiens de donjon, boss…).
 *
 * @param motionless vrai s'il ne se promène pas non plus autour de cette place (épouvantail)
 */
public record FixedMonsterGroup(MapPosition position, List<Member> members, boolean motionless) {

    public FixedMonsterGroup {
        Objects.requireNonNull(position, "position");
        members = List.copyOf(members);
    }

    /** Groupe qui se promène autour de sa place. */
    public FixedMonsterGroup(MapPosition position, List<Member> members) {
        this(position, members, false);
    }

    /** Un monstre du groupe ; son niveau est tiré parmi ses grades compris entre les deux bornes. */
    public record Member(int monsterId, int minLevel, int maxLevel) {
    }
}
