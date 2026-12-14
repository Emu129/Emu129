package fr.emu129.domain.party;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;

class PartyTest {

    private static final CharacterId A = new CharacterId(1);
    private static final CharacterId B = new CharacterId(2);
    private static final CharacterId C = new CharacterId(3);

    @Test
    void theOneWhoInvitesLeadsAndNewcomersComeLast() {
        Party party = Party.formedBy(A, B).with(C);

        assertThat(party.leader()).isEqualTo(A);
        assertThat(party.members()).containsExactly(A, B, C);
        assertThat(party.with(B)).isEqualTo(party);
    }

    @Test
    void whenTheLeaderLeavesTheOldestMemberLeads() {
        Party party = Party.formedBy(A, B).with(C);

        assertThat(party.without(A).orElseThrow()).isEqualTo(new Party(B, List.of(B, C)));
        assertThat(party.without(C).orElseThrow().leader()).isEqualTo(A);
    }

    @Test
    void aPartyOfOneIsNoParty() {
        assertThat(Party.formedBy(A, B).without(B)).isEmpty();
    }

    @Test
    void eightMembersAtMost() {
        Party party = Party.formedBy(A, B);
        for (long id = 3; id <= Party.MAX_MEMBERS; id++) {
            party = party.with(new CharacterId(id));
        }
        assertThat(party.isFull()).isTrue();
        Party full = party;
        assertThatThrownBy(() -> full.with(new CharacterId(99))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Party(C, LongStream.of(1, 2).mapToObj(CharacterId::new).toList()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
