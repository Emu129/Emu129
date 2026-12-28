package fr.emu129.domain.monster;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;

/**
 * Groupe toujours présent sur la carte et qui apparaît au même endroit (gardiens de donjon, boss…).
 *
 * @param motionless vrai s'il ne se promène pas non plus autour de cette place (épouvantail)
 * @param returnDelay temps qu'il met à revenir une fois vaincu ; vide pour celui de tous les groupes
 */
public record FixedMonsterGroup(MapPosition position, List<Member> members, boolean motionless,
                                Optional<Duration> returnDelay) {

    public FixedMonsterGroup {
        Objects.requireNonNull(position, "position");
        members = List.copyOf(members);
        Objects.requireNonNull(returnDelay, "returnDelay");
    }

    /** Groupe qui revient aussi vite que les autres. */
    public FixedMonsterGroup(MapPosition position, List<Member> members, boolean motionless) {
        this(position, members, motionless, Optional.empty());
    }

    /** Groupe qui se promène autour de sa place. */
    public FixedMonsterGroup(MapPosition position, List<Member> members) {
        this(position, members, false);
    }

    /** Ce groupe est composé des mêmes monstres : c'est lui, où que sa promenade l'ait mené. */
    public boolean isComposedLike(MonsterGroup group) {
        return members.stream().map(Member::monsterId).sorted().toList()
                .equals(group.members().stream().map(member -> member.monster().id()).sorted().toList());
    }

    /** Un monstre du groupe ; son niveau est tiré parmi ses grades compris entre les deux bornes. */
    public record Member(int monsterId, int minLevel, int maxLevel) {
    }
}
