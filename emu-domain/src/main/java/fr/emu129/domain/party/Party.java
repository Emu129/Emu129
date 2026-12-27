package fr.emu129.domain.party;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;

/**
 * Un groupe de joueurs : huit au plus, dont un chef. Les membres sont dans l'ordre où ils sont arrivés ; quand le chef
 * part, le plus ancien des autres prend sa place.
 *
 * @param leader  le chef, toujours parmi les membres
 * @param members les membres, chef compris
 */
public record Party(CharacterId leader, List<CharacterId> members) {

    public static final int MAX_MEMBERS = 8;

    public Party {
        Objects.requireNonNull(leader, "leader");
        members = List.copyOf(members);
        if (!members.contains(leader)) {
            throw new IllegalArgumentException("the leader must be a member");
        }
        if (members.size() > MAX_MEMBERS || members.stream().distinct().count() != members.size()) {
            throw new IllegalArgumentException("at most " + MAX_MEMBERS + " distinct members");
        }
    }

    /** Le groupe que forment celui qui invite (le chef) et celui qui accepte. */
    public static Party formedBy(CharacterId leader, CharacterId newcomer) {
        return new Party(leader, List.of(leader, newcomer));
    }

    public boolean isFull() {
        return members.size() >= MAX_MEMBERS;
    }

    public boolean contains(CharacterId id) {
        return members.contains(id);
    }

    public Party with(CharacterId newcomer) {
        if (contains(newcomer)) {
            return this;
        }
        List<CharacterId> grown = new ArrayList<>(members);
        grown.add(newcomer);
        return new Party(leader, grown);
    }

    /** Le groupe mené par un autre de ses membres. */
    public Party ledBy(CharacterId member) {
        return new Party(member, members);
    }

    /**
     * Le groupe sans ce membre ; vide s'il ne resterait qu'un joueur, car on ne fait pas groupe tout seul.
     */
    public Optional<Party> without(CharacterId leaving) {
        List<CharacterId> remaining = new ArrayList<>(members);
        remaining.remove(leaving);
        if (remaining.size() < 2) {
            return Optional.empty();
        }
        CharacterId newLeader = remaining.contains(leader) ? leader : remaining.getFirst();
        return Optional.of(new Party(newLeader, remaining));
    }
}
